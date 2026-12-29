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

    /** Tlacidla vzdialenosti v desatinach bloku, v poradi zlava doprava. */
    private static final int[] STEPS = { -1, -5, -10, 1, 5, 10 };
    private static final String[] NAMES = { "Od stožiara", "Výška uchytenia",
        "Drôt od osi koľaje", "Orientácia ramena", "Dĺžka ramena", "Typ ramena", "Izolátor", "Hrúbka lanka" };

    private final int x, y, z;
    private int[] settings;
    private int index;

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
                settings = tile instanceof TileArm ? ((TileArm) tile).get(index).clone() : ArmSettings.defaults();
            }
        }
        TileEntity at = y < 0 ? null : mc.theWorld.getTileEntity(x, y, z);
        if (at instanceof TileArm && ((TileArm) at).second != null) {
            buttonList.add(new GuiButton(100, 6, 6, 80, 20, "Rameno " + (index + 1)));
        }
        for (int i = 0; i < STEPS.length; i++) {
            int left = i < 3 ? width / 2 - 185 + i * 32 : width / 2 + 92 + (i - 3) * 32;
            String label = (STEPS[i] > 0 ? "+" : "-") + (Math.abs(STEPS[i]) == 10 ? "1" : "0." + Math.abs(STEPS[i]));
            buttonList.add(new GuiButton(200 + i, left, 30, 30, 20, label));
        }
        // prvy riadok (vzdialenost) ma vlastne tlacidla
        for (int i = 1; i < ArmSettings.COUNT; i++) {
            buttonList.add(new GuiButton(i * 2, width / 2 - 125, 30 + i * 22, 20, 20, "-"));
            buttonList.add(new GuiButton(i * 2 + 1, width / 2 + 105, 30 + i * 22, 20, 20, "+"));
        }
    }

    @Override
    protected void actionPerformed(GuiButton button) {
        if (button.id == 100) {
            index = 1 - index;
            settings = null;
            buttonList.clear();
            initGui();
            return;
        }
        if (button.id >= 200) settings[ArmSettings.LENGTH] += STEPS[button.id - 200];
        else settings[button.id / 2] += button.id % 2 == 0 ? -1 : 1;
        settings = ArmSettings.clean(settings);
        PacketArm packet = new PacketArm(x, y, z, settings);
        packet.index = index;
        RcNetwork.channel.sendToServer(packet);
    }

    private String value(int i) {
        int v = settings[i];
        if (i == ArmSettings.LENGTH) return v / 10.0 + " bl.";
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
