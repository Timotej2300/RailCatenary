package sk.x4yl0n.railcatenary.client;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiTextField;

import org.lwjgl.input.Keyboard;

import sk.x4yl0n.railcatenary.net.PacketAction;
import sk.x4yl0n.railcatenary.net.RcNetwork;

/**
 * Nakres: zbernica, pod nou vypinace v stlpcoch a ich odpinace. Zelena = VYP, cervena = ZAP, zlta = porucha,
 * modra = vyluka. Stlpce, ktore sa nezmestia, sa posuvaju sipkami.
 */
public class GuiDiagram extends GuiScreen {

    /** Riadky: id, typ, straz, zapnute, porucha, technik, vyluky, miesto. */
    static volatile String data = "";

    private static final String[] LABELS = { "ZAP", "VYP", "Porucha", "Opravené", "Technik", "Výluka", "Koniec výl." };
    private static final String[] COMMANDS = { "on", "off", "fault", "repair", "tech", "outage", "endoutage" };

    private final int x, y, z;
    private final List<int[]> hitboxes = new ArrayList<int[]>();
    private final List<String[]> shown = new ArrayList<String[]>();
    private String selected = "";
    private GuiTextField argument;
    private int scroll;

    GuiDiagram(int x, int y, int z) {
        this.x = x;
        this.y = y;
        this.z = z;
    }

    @Override
    @SuppressWarnings("unchecked")
    public void initGui() {
        Keyboard.enableRepeatEvents(true);
        argument = new GuiTextField(fontRendererObj, 10, height - 48, 180, 18);
        argument.setMaxStringLength(48);
        int w = (width - 20) / LABELS.length;
        for (int i = 0; i < LABELS.length; i++) {
            buttonList.add(new GuiButton(i, 10 + i * w, height - 25, w - 2, 20, LABELS[i]));
        }
        send("");
    }

    private void send(String command) {
        RcNetwork.channel.sendToServer(new PacketAction(PacketAction.DEVICE, x, y, z, command, 0));
    }

    @Override
    protected void actionPerformed(GuiButton button) {
        if (selected.length() == 0) return;
        String command = COMMANDS[button.id] + "\t" + selected;
        if (argument.getText().length() > 0) command += "\t" + argument.getText();
        send(command);
    }

    @Override
    protected void keyTyped(char c, int key) {
        if (key == Keyboard.KEY_ESCAPE) super.keyTyped(c, key);
        else if (argument.isFocused()) argument.textboxKeyTyped(c, key);
        else if (key == Keyboard.KEY_LEFT) scroll = Math.max(0, scroll - 1);
        else if (key == Keyboard.KEY_RIGHT) scroll++;
    }

    @Override
    protected void mouseClicked(int mx, int my, int button) {
        super.mouseClicked(mx, my, button);
        argument.mouseClicked(mx, my, button);
        for (int i = 0; i < hitboxes.size(); i++) {
            int[] h = hitboxes.get(i);
            if (mx >= h[0] && mx < h[0] + 16 && my >= h[1] && my < h[1] + 16) selected = shown.get(i)[0];
        }
    }

    @Override
    public void drawScreen(int mx, int my, float partial) {
        drawDefaultBackground();
        List<String[]> rows = new ArrayList<String[]>();
        for (String line : data.split("\n")) {
            String[] r = line.split("\t", -1);
            if (r.length == 8) rows.add(r);
        }
        hitboxes.clear();
        shown.clear();
        drawRect(10, 30, width - 10, 33, 0xFFCCCCCC);
        drawString(fontRendererObj, "Nákres RCCS (šípky = posun)", 10, 10, 0xFFFFFF);
        int column = 0;
        for (String[] breaker : rows) {
            if (!breaker[1].equals("BREAKER")) continue;
            int cx = 30 + (column++ - scroll) * 60;
            if (cx < 30 || cx > width - 30) continue;
            drawRect(cx, 33, cx + 1, 48, 0xFFCCCCCC);
            symbol(breaker, cx, 48);
            int sy = 90;
            for (String[] d : rows) {
                if (!d[2].equals(breaker[0]) || sy > height - 100) continue;
                drawRect(cx, sy - 20, cx + 1, sy, 0xFFCCCCCC);
                symbol(d, cx, sy);
                sy += 42;
            }
        }
        for (String[] r : rows) {
            if (!r[0].equals(selected)) continue;
            String info = r[0] + "  " + r[7] + (r[4].length() > 0 ? "  porucha: " + r[4] : "")
                + (r[5].length() > 0 ? "  technik: " + r[5] : "") + (r[6].length() > 0 ? "  výluka: " + r[6] : "");
            fontRendererObj.drawSplitString(info, 200, height - 60, width - 210, 0xFFDD55);
        }
        argument.drawTextBox();
        super.drawScreen(mx, my, partial);
    }

    private void symbol(String[] r, int cx, int top) {
        int color = r[4].length() > 0 ? 0xFFEEC900
            : r[6].length() > 0 ? 0xFF3377FF : r[3].equals("1") ? 0xFFCC3333 : 0xFF33AA55;
        if (r[0].equals(selected)) drawRect(cx - 10, top - 2, cx + 11, top + 18, 0xFFFFFFFF);
        drawRect(cx - 8, top, cx + 9, top + 16, color);
        if (r[1].equals("DISCONNECTOR")) drawRect(cx - 1, top + 2, cx + 2, top + 14, 0xFF000000);
        drawCenteredString(fontRendererObj, r[0], cx, top + 19, 0xFFFFFF);
        hitboxes.add(new int[] { cx - 8, top });
        shown.add(r);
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
