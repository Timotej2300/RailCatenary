package sk.x4yl0n.railcatenary.client;

import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;

import sk.x4yl0n.railcatenary.net.PacketStation;
import sk.x4yl0n.railcatenary.net.RcNetwork;

public class GuiPower extends GuiScreen {

    private final int x, y, z;
    boolean on;

    GuiPower(int x, int y, int z, boolean on) {
        this.x = x;
        this.y = y;
        this.z = z;
        this.on = on;
    }

    @Override
    @SuppressWarnings("unchecked")
    public void initGui() {
        buttonList.clear();
        buttonList.add(new GuiButton(0, width / 2 - 80, height / 2, 160, 20, on ? "Vypnúť" : "Zapnúť"));
    }

    @Override
    protected void actionPerformed(GuiButton button) {
        RcNetwork.channel.sendToServer(new PacketStation(x, y, z, "power", ""));
    }

    @Override
    public void drawScreen(int mx, int my, float partial) {
        drawDefaultBackground();
        drawCenteredString(fontRendererObj, on ? "Počítač je zapnutý" : "Počítač je vypnutý", width / 2,
            height / 2 - 20, on ? 0x55FF55 : 0xFF5555);
        super.drawScreen(mx, my, partial);
    }

    @Override
    public boolean doesGuiPauseGame() {
        return false;
    }
}
