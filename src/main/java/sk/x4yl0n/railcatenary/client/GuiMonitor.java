package sk.x4yl0n.railcatenary.client;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiTextField;

import org.lwjgl.input.Keyboard;

import sk.x4yl0n.railcatenary.net.PacketStation;
import sk.x4yl0n.railcatenary.net.RcNetwork;

/** Domovska obrazovka a formulare dispecera. */
public class GuiMonitor extends GuiScreen {

    private static final String[] TRAIN_TITLES = { "Vytváranie vlakov", "Pripravenosť vlakov", "Odchod vlakov",
        "Ohlásenie vlakov", "Zrušenie vlakov", "Priradenie vlakov", "Meškanie vlakov", "Odchodové tabule",
        "Ďalšie stanice" };
    private static final String[] TRAIN_OPS = { "create", "ready", "depart", null, "cancel", "assign", "delay", "board",
        "station" };
    private static final String[][] TRAIN_FIELDS = {
        { "Číslo vlaku", "Dopravca", "Typ (EX, R, RR, RJ, SC...)", null, "Smer", "Cez stanice (ID: 1,2)",
            "Odchod HH:MM", "Radenie (Loko,1.1,2.2,Rest.3)" },
        { "Číslo vlaku" }, { "Číslo vlaku" }, {}, { "Číslo vlaku" },
        { "Číslo vlaku", "Nástupište (1-30)", "Koľaj (0-60, 3V)" }, { "Číslo vlaku", "Meškanie v min (0 = bez)" },
        { "Číslo vlaku" }, { "ID stanice", "Meno stanice" } };
    // "?" = prepinac ANO/NIE
    private static final String[] TRAM_TITLES = { "Vytváranie liniek", "Mazanie liniek", "Konečné zastávky",
        "Typy električiek", "CRMT rozostupy", "Mimoriadnosti", "Stanice" };
    private static final String[] TRAM_OPS = { "line", "delline", "terminal", "type", "crmt", "incident", "stop" };
    private static final String[] TRAM_DELETE = { null, null, "delterminal", "deltype", null, null, null };
    private static final String[][] TRAM_FIELDS = {
        { "Linka (1-100, N5, B3)", "Počet vozidiel", "Max. na trati", "Konečná 1 (ID)", "Konečná 2 (ID)",
            "Typ (ID, nepovinné)" },
        { "Linka" }, { "Meno", "ID" },
        { "ID typu", "?Bezbariérová", "?Klimatizovaná", "?Náhradná (B)", "?Nočná (N)" },
        { "Linka", "Rozostup MM:SS" }, { "Linka", "?Zastaviť prevádzku", "Na koľko minút (0=zruš)" },
        { "Kód zastávky", "Kód predchádzajúcej", "Čas od nej MM:SS", "Smer (ID konečnej)" } };
    private static final String[] COLORS = { "žltá", "zelená", "modrá", "červená" };

    private final int x, y, z;
    final boolean tram;
    private final String[] titles, ops;
    private final String[][] forms;
    private final boolean[] toggles = new boolean[8];
    private final List<GuiTextField> fields = new ArrayList<GuiTextField>();
    private int page = -1, color = 2, next = -2;
    String message = "", summary = "";

    GuiMonitor(int x, int y, int z, boolean tram) {
        this.tram = tram;
        titles = tram ? TRAM_TITLES : TRAIN_TITLES;
        ops = tram ? TRAM_OPS : TRAIN_OPS;
        forms = tram ? TRAM_FIELDS : TRAIN_FIELDS;
        this.x = x;
        this.y = y;
        this.z = z;
    }

    @Override
    public void initGui() {
        Keyboard.enableRepeatEvents(true);
        show(page);
    }

    @SuppressWarnings("unchecked")
    private void show(int next) {
        page = next;
        buttonList.clear();
        fields.clear();
        if (page < 0) {
            for (int i = 0; i < titles.length; i++) {
                buttonList.add(new GuiButton(i, width / 2 - 155 + i % 3 * 105, 30 + i / 3 * 24, 100, 20, titles[i]));
            }
            return;
        }
        int row = 0;
        for (String label : forms[page]) {
            if (label != null && label.startsWith("?")) {
                buttonList.add(new GuiButton(110 + row, 160, 30 + row * 20, 150, 18, toggles[row] ? "ANO" : "NIE"));
                row++;
                continue;
            }
            if (label == null) { // farba typu
                buttonList.add(new GuiButton(102, 160, 30 + row++ * 20, 150, 18, "Farba: " + COLORS[color]));
                continue;
            }
            GuiTextField f = new GuiTextField(fontRendererObj, 160, 30 + row++ * 20, 150, 16);
            f.setMaxStringLength(60);
            fields.add(f);
        }
        if (!fields.isEmpty()) fields.get(0).setFocused(true);
        buttonList.add(new GuiButton(100, 10, 4, 60, 20, "Späť"));
        if (ops[page] != null) buttonList.add(new GuiButton(101, 320, 30, 70, 20, "Odoslať"));
        if (tram && TRAM_DELETE[page] != null) buttonList.add(new GuiButton(103, 320, 54, 70, 20, "Zmazať"));
    }

    @Override
    protected void actionPerformed(GuiButton button) {
        if (button.id == 100) {
            message = "";
            next = -1;
        } else if (button.id == 101) send();
        else if (button.id == 102) {
            color = (color + 1) % COLORS.length;
            button.displayString = "Farba: " + COLORS[color];
        } else if (button.id == 103) { // mazanie podla ID
            String id = fields.get(page == 2 ? 1 : 0).getText();
            RcNetwork.channel.sendToServer(new PacketStation(x, y, z, "command", TRAM_DELETE[page] + "\t" + id));
        } else if (button.id >= 110) {
            toggles[button.id - 110] = !toggles[button.id - 110];
            button.displayString = toggles[button.id - 110] ? "ANO" : "NIE";
        } else next = button.id;
    }

    /** Stranka sa meni az tu, aby jeden klik nestlacil aj tlacidlo novej stranky. */
    @Override
    public void updateScreen() {
        if (next == -2) return;
        show(next);
        next = -2;
    }

    private void send() {
        if (ops[page] == null) return;
        StringBuilder b = new StringBuilder(ops[page]);
        int f = 0, row = 0;
        for (String label : forms[page]) {
            b.append('\t');
            if (label == null) b.append(color);
            else if (label.startsWith("?")) b.append(toggles[row] ? "ANO" : "NIE");
            else b.append(fields.get(f++).getText());
            row++;
        }
        RcNetwork.channel.sendToServer(new PacketStation(x, y, z, "command", b.toString()));
    }

    @Override
    protected void keyTyped(char c, int key) {
        if (key == Keyboard.KEY_ESCAPE) {
            super.keyTyped(c, key);
            return;
        }
        for (int i = 0; i < fields.size(); i++) {
            GuiTextField f = fields.get(i);
            if (!f.isFocused()) continue;
            if (key == Keyboard.KEY_TAB) {
                f.setFocused(false);
                fields.get((i + 1) % fields.size()).setFocused(true);
            } else if (key == Keyboard.KEY_RETURN) send();
            else f.textboxKeyTyped(c, key);
            return;
        }
    }

    @Override
    protected void mouseClicked(int mx, int my, int button) {
        super.mouseClicked(mx, my, button);
        for (GuiTextField f : new ArrayList<GuiTextField>(fields)) f.mouseClicked(mx, my, button);
    }

    @Override
    public void drawScreen(int mx, int my, float partial) {
        drawDefaultBackground();
        drawCenteredString(fontRendererObj, page < 0 ? (tram ? "Električkový dispečing" : "Dispečerský počítač") : titles[page], width / 2, 10, 0xFFFFFF);
        int top = 110;
        if (page >= 0) {
            int row = 0, f = 0;
            for (String label : forms[page]) {
                boolean toggle = label != null && label.startsWith("?");
                drawString(fontRendererObj, label == null ? "Farba typu" : toggle ? label.substring(1) : label, 10,
                    34 + row++ * 20, 0xCCCCCC);
                if (label != null && !toggle) fields.get(f++).drawTextBox();
            }
            if (ops[page] == null) drawString(fontRendererObj, "Zatiaľ nič.", 10, 34, 0xCCCCCC);
            top = 40 + Math.max(1, row) * 20;
        }
        drawString(fontRendererObj, message, 10, top, message.startsWith("Chyba") ? 0xFF5555 : 0x55FF55);
        int line = top + 14;
        for (String s : summary.split("\n")) {
            if (line > height - 10) break;
            drawString(fontRendererObj, fontRendererObj.trimStringToWidth(s, width - 20), 10, line, 0xFFDD88);
            line += 10;
        }
        super.drawScreen(mx, my, partial);
    }

    @Override
    public void onGuiClosed() {
        Keyboard.enableRepeatEvents(false);
    }

    @Override
    public boolean doesGuiPauseGame() {
        return false;
    }
}
