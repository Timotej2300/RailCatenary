package sk.x4yl0n.railcatenary.client;

import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiTextField;

import org.lwjgl.input.Keyboard;

import sk.x4yl0n.railcatenary.net.PacketAction;
import sk.x4yl0n.railcatenary.net.RcNetwork;

public class GuiConsole extends GuiScreen {

    static volatile String status = "";

    private final int x, y, z;
    private int radius = 48;
    private int volume = 100;
    private GuiTextField train, station;

    GuiConsole(int x, int y, int z) {
        this.x = x;
        this.y = y;
        this.z = z;
    }

    @Override
    @SuppressWarnings("unchecked")
    public void initGui() {
        Keyboard.enableRepeatEvents(true);
        train = new GuiTextField(fontRendererObj, width / 2 - 100, 40, 200, 20);
        train.setMaxStringLength(6);
        train.setFocused(true);
        station = new GuiTextField(fontRendererObj, width / 2 + 106, 40, 80, 20);
        station.setMaxStringLength(24);
        buttonList.add(new GuiButton(3, width / 2 + 106, 66, 80, 20, "Nákres"));
        buttonList.add(new GuiButton(4, width / 2 + 106, 90, 80, 20, "Hlasitosť: " + volume));
        buttonList.add(new GuiButton(0, width / 2 - 100, 66, 200, 20, "VYHLÁSIŤ VLAK"));
        buttonList.add(new GuiButton(1, width / 2 - 100, 90, 98, 20, "Zastaviť"));
        buttonList.add(new GuiButton(2, width / 2 + 2, 90, 98, 20, "Dosah: " + radius));
        status = "";
        send(PacketAction.REFRESH);
    }

    @Override
    protected void actionPerformed(GuiButton button) {
        if (button.id == 0) send(PacketAction.PLAY);
        if (button.id == 1) send(PacketAction.STOP);
        if (button.id == 3) mc.displayGuiScreen(new GuiDiagram(x, y, z));
        if (button.id == 4) {
            volume = volume >= 100 ? 25 : volume + 25;
            button.displayString = "Hlasitosť: " + volume;
        }
        if (button.id == 2) {
            radius = radius >= 128 ? 16 : radius + 16;
            button.displayString = "Dosah: " + radius;
        }
    }

    private void send(byte type) {
        PacketAction action = new PacketAction(type, x, y, z, train.getText(), radius);
        action.station = station.getText();
        action.volume = volume;
        RcNetwork.channel.sendToServer(action);
    }

    @Override
    protected void keyTyped(char c, int key) {
        if (key == Keyboard.KEY_RETURN) send(PacketAction.PLAY);
        else if (!train.textboxKeyTyped(c, key) && !station.textboxKeyTyped(c, key)) super.keyTyped(c, key);
    }

    @Override
    protected void mouseClicked(int mx, int my, int button) {
        super.mouseClicked(mx, my, button);
        train.mouseClicked(mx, my, button);
        station.mouseClicked(mx, my, button);
    }

    @Override
    public void drawScreen(int mx, int my, float partial) {
        drawDefaultBackground();
        drawCenteredString(fontRendererObj, "RCCS - číslo vlaku", width / 2, 24, 0xFFFFFF);
        train.drawTextBox();
        station.drawTextBox();
        drawString(fontRendererObj, "Stanica:", width / 2 + 106, 30, 0xAAAAAA);
        int line = 118;
        for (String s : status.split("\n")) {
            drawCenteredString(fontRendererObj, s, width / 2, line, 0xFFDD55);
            line += 11;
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
