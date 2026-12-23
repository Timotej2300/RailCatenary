package sk.x4yl0n.railcatenary.client;

import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.tileentity.TileEntity;

import sk.x4yl0n.railcatenary.arm.TileArm;
import sk.x4yl0n.railcatenary.net.PacketArm;
import sk.x4yl0n.railcatenary.net.RcNetwork;

public class GuiArm extends GuiScreen {

    private final int x, y, z;
    private int length = 3, height = 3, stagger = 2;
    private boolean holder = true, loaded;

    GuiArm(int x, int y, int z) {
        this.x = x;
        this.y = y;
        this.z = z;
    }

    @Override
    @SuppressWarnings("unchecked")
    public void initGui() {
        TileEntity tile = mc.theWorld.getTileEntity(x, y, z);
        if (!loaded && tile instanceof TileArm) {
            TileArm arm = (TileArm) tile;
            length = arm.length;
            height = arm.height;
            stagger = arm.stagger;
            holder = arm.holder;
            loaded = true;
        }
        for (int i = 0; i < 3; i++) {
            buttonList.add(new GuiButton(i * 2, width / 2 - 100, 50 + i * 24, 20, 20, "-"));
            buttonList.add(new GuiButton(i * 2 + 1, width / 2 + 80, 50 + i * 24, 20, 20, "+"));
        }
        buttonList.add(new GuiButton(6, width / 2 - 100, 126, 200, 20, holderLabel()));
    }

    private String holderLabel() {
        return holder ? "Držiak: bočné rameno" : "Držiak: záves zhora";
    }

    @Override
    protected void actionPerformed(GuiButton button) {
        int step = button.id % 2 == 0 ? -1 : 1;
        if (button.id < 2) length = Math.max(1, Math.min(6, length + step));
        else if (button.id < 4) height = Math.max(1, Math.min(6, height + step));
        else if (button.id < 6) stagger = Math.max(-5, Math.min(5, stagger + step));
        else {
            holder = !holder;
            button.displayString = holderLabel();
        }
        RcNetwork.channel.sendToServer(new PacketArm(x, y, z, length, height, stagger, holder));
    }

    @Override
    public void drawScreen(int mx, int my, float partial) {
        drawCenteredString(fontRendererObj, "Nastavenie konzoly", width / 2, 30, 0xFFFFFF);
        drawCenteredString(fontRendererObj, "Dĺžka ramena: " + length + " bl.", width / 2, 56, 0xFFFFFF);
        drawCenteredString(fontRendererObj, "Výška závesu: " + height / 2.0 + " bl.", width / 2, 80, 0xFFFFFF);
        drawCenteredString(fontRendererObj, "Vychýlenie drôtu: " + stagger / 10.0, width / 2, 104, 0xFFFFFF);
        super.drawScreen(mx, my, partial);
    }

    @Override
    public boolean doesGuiPauseGame() {
        return false;
    }
}
