package sk.x4yl0n.railcatenary.client;

import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;

import sk.x4yl0n.railcatenary.arm.ItemBlockArm;
import sk.x4yl0n.railcatenary.arm.TileArm;
import sk.x4yl0n.railcatenary.core.ArmSettings;
import sk.x4yl0n.railcatenary.net.PacketArm;
import sk.x4yl0n.railcatenary.net.RcNetwork;

/** y < 0 znamena nastavenie predmetu v ruke (pred polozenim). */
public class GuiArm extends GuiScreen {

    private static final String[] NAMES = { "Vzdialenosť drôtu od stožiara", "Výška uchytenia",
        "Drôt od osi koľaje", "Orientácia ramena", "Dĺžka ramena", "Typ ramena", "Izolátor", "Hrúbka lanka" };

    private final int x, y, z;
    private int[] settings;

    GuiArm(int x, int y, int z) {
        this.x = x;
        this.y = y;
        this.z = z;
    }

    @Override
    @SuppressWarnings("unchecked")
    public void initGui() {
        if (settings == null) {
            if (y < 0) {
                ItemStack held = mc.thePlayer.getHeldItem();
                settings = ItemBlockArm.read(held);
            } else {
                TileEntity tile = mc.theWorld.getTileEntity(x, y, z);
                settings = tile instanceof TileArm ? ((TileArm) tile).settings.clone() : ArmSettings.defaults();
            }
        }
        for (int i = 0; i < ArmSettings.COUNT; i++) {
            buttonList.add(new GuiButton(i * 2, width / 2 - 125, 30 + i * 22, 20, 20, "-"));
            buttonList.add(new GuiButton(i * 2 + 1, width / 2 + 105, 30 + i * 22, 20, 20, "+"));
        }
    }

    @Override
    protected void actionPerformed(GuiButton button) {
        int i = button.id / 2;
        settings[i] += button.id % 2 == 0 ? -1 : 1;
        settings = ArmSettings.clean(settings);
        RcNetwork.channel.sendToServer(new PacketArm(x, y, z, settings));
    }

    private String value(int i) {
        int v = settings[i];
        if (i == ArmSettings.LENGTH) return v + " bl.";
        if (i == ArmSettings.HEIGHT) return v / 2.0 + " bl.";
        if (i == ArmSettings.STAGGER || i == ArmSettings.ARM_LENGTH) return v / 10.0 + " bl.";
        if (i == ArmSettings.SIDE) return v == 0 ? "LEFT" : "RIGHT";
        if (i == ArmSettings.ARM_TYPE) return new String[] { "rovné", "lomené", "záves" }[v];
        if (i == ArmSettings.INSULATOR) return new String[] { "porcelán", "sklo", "kompozit" }[v];
        return String.valueOf(v);
    }

    @Override
    public void drawScreen(int mx, int my, float partial) {
        drawDefaultBackground();
        drawCenteredString(fontRendererObj, y < 0 ? "Konzola v ruke" : "Nastavenie konzoly", width / 2, 12, 0xFFFFFF);
        for (int i = 0; i < ArmSettings.COUNT; i++) {
            drawCenteredString(fontRendererObj, NAMES[i] + ": " + value(i), width / 2, 36 + i * 22, 0xFFFFFF);
        }
        super.drawScreen(mx, my, partial);
    }

    @Override
    public boolean doesGuiPauseGame() {
        return false;
    }
}
