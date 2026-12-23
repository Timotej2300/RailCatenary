package sk.x4yl0n.railcatenary.client;

import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiTextField;
import net.minecraft.util.ChatAllowedCharacters;

import org.lwjgl.input.Keyboard;

import sk.x4yl0n.railcatenary.core.ComputerFiles;
import sk.x4yl0n.railcatenary.net.PacketComputer;
import sk.x4yl0n.railcatenary.net.RcNetwork;

/** Jednoduchy editor: kurzor, Enter, Backspace, Tab, Ctrl+V. */
public class GuiComputer extends GuiScreen {

    private static volatile String[] reply;

    private final int x, y, z;
    private final StringBuilder code = new StringBuilder();
    private int cursor;
    private String info = "";
    private GuiTextField name;
    private boolean opened;

    GuiComputer(int x, int y, int z) {
        this.x = x;
        this.y = y;
        this.z = z;
        reply = null;
    }

    static void receive(String path, String content, String info) {
        reply = new String[] { path, content, info };
    }

    @Override
    @SuppressWarnings("unchecked")
    public void initGui() {
        Keyboard.enableRepeatEvents(true);
        String old = name == null ? "main.lua" : name.getText();
        name = new GuiTextField(fontRendererObj, 10, 10, 120, 18);
        name.setText(old);
        String[] labels = { "Otvoriť", "Uložiť", "Spustiť", "Zmazať" };
        for (int i = 0; i < labels.length; i++) {
            buttonList.add(new GuiButton(i, 136 + i * 56, 9, 54, 20, labels[i]));
        }
        // pri zmene velkosti okna sa nesmie prepisat neulozeny text
        if (!opened) send(PacketComputer.OPEN);
        opened = true;
    }

    private void send(byte action) {
        RcNetwork.channel
            .sendToServer(new PacketComputer(action, x, y, z, name.getText(), code.toString(), ""));
    }

    @Override
    protected void actionPerformed(GuiButton button) {
        send((byte) button.id);
    }

    @Override
    public void updateScreen() {
        String[] r = reply;
        if (r == null) return;
        reply = null;
        code.setLength(0);
        code.append(r[1]);
        cursor = Math.min(cursor, code.length());
        info = r[2];
    }

    @Override
    protected void keyTyped(char c, int key) {
        if (key == Keyboard.KEY_ESCAPE) super.keyTyped(c, key);
        else if (name.isFocused()) name.textboxKeyTyped(c, key);
        else if (key == Keyboard.KEY_LEFT) cursor = Math.max(0, cursor - 1);
        else if (key == Keyboard.KEY_RIGHT) cursor = Math.min(code.length(), cursor + 1);
        else if (key == Keyboard.KEY_UP) cursor = Math.max(0, code.lastIndexOf("\n", cursor - 1));
        else if (key == Keyboard.KEY_DOWN) {
            int next = code.indexOf("\n", cursor);
            cursor = next < 0 ? code.length() : next + 1;
        } else if (key == Keyboard.KEY_BACK) {
            if (cursor > 0) code.deleteCharAt(--cursor);
        } else if (key == Keyboard.KEY_RETURN) insert("\n");
        else if (key == Keyboard.KEY_TAB) insert("  ");
        else if (isCtrlKeyDown() && key == Keyboard.KEY_V) insert(getClipboardString().replace("\r", ""));
        else if (ChatAllowedCharacters.isAllowedCharacter(c)) insert(String.valueOf(c));
    }

    private void insert(String s) {
        if (code.length() + s.length() > ComputerFiles.MAX_CHARS) return;
        code.insert(cursor, s);
        cursor += s.length();
    }

    @Override
    protected void mouseClicked(int mx, int my, int button) {
        super.mouseClicked(mx, my, button);
        name.mouseClicked(mx, my, button);
    }

    @Override
    public void drawScreen(int mx, int my, float partial) {
        drawDefaultBackground();
        name.drawTextBox();
        int bottom = height - 70;
        drawRect(8, 34, width - 8, bottom, 0xFF101418);
        String[] lines = (code.substring(0, cursor) + "_" + code.substring(cursor)).split("\n", -1);
        int current = code.substring(0, cursor).split("\n", -1).length - 1;
        int visible = Math.max(1, (bottom - 40) / 10);
        int first = Math.max(0, current - visible + 1);
        for (int i = first; i < Math.min(lines.length, first + visible); i++) {
            String line = fontRendererObj.trimStringToWidth(lines[i], width - 24);
            fontRendererObj.drawString(line, 12, 38 + (i - first) * 10, 0xD0FFD0);
        }
        fontRendererObj.drawSplitString(info, 10, bottom + 4, width - 20, 0xFFDD55);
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
