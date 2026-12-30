package sk.x4yl0n.railcatenary.client;

import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;

import sk.x4yl0n.railcatenary.net.PacketStation;
import sk.x4yl0n.railcatenary.net.RcNetwork;

public class GuiPower extends GuiScreen {

    private final int x, y, z;
    boolean on;
    /** "-" = bez webu, "" = neprepojene, inak kod. */
    private final String code;

    GuiPower(int x, int y, int z, boolean on, String code) {
        this.code = code;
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
        if (!code.equals("-")) {
            buttonList.add(new GuiButton(1, width / 2 - 80, height / 2 + 24, 160, 20,
                code.length() == 0 ? "Prepojiť s webom" : "Odpojiť od webu"));
        }
        if (code.startsWith("RC-")) {
            buttonList.add(new GuiButton(2, width / 2 - 80, height / 2 + 48, 160, 20, "Kopírovať kód"));
        }
    }

    @Override
    protected void actionPerformed(GuiButton button) {
        if (button.id == 2) setClipboardString(code);
        else RcNetwork.channel.sendToServer(new PacketStation(x, y, z, button.id == 1 ? "web" : "power", ""));
    }

    @Override
    public void drawScreen(int mx, int my, float partial) {
        drawDefaultBackground();
        drawCenteredString(fontRendererObj, on ? "Počítač je zapnutý" : "Počítač je vypnutý", width / 2,
            height / 2 - 20, on ? 0x55FF55 : 0xFF5555);
        if (code.startsWith("RC-")) {
            drawCenteredString(fontRendererObj, "Kód pre web: " + code, width / 2, height / 2 - 38, 0xFFDD55);
        }
        super.drawScreen(mx, my, partial);
    }

    @Override
    public boolean doesGuiPauseGame() {
        return false;
    }
}
