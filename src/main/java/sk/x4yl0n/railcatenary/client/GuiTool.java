package sk.x4yl0n.railcatenary.client;

import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.item.ItemStack;

import sk.x4yl0n.railcatenary.core.WireType;
import sk.x4yl0n.railcatenary.net.PacketTool;
import sk.x4yl0n.railcatenary.net.RcNetwork;

public class GuiTool extends GuiScreen {

    private static final WireType[] TYPES = { WireType.DOUBLE_CONTACT, WireType.CONTACT, WireType.FEEDER,
        WireType.JUMPER, WireType.SINGLE };
    private static final String[] NAMES = { "Trakčné vedenie (s nosným lanom)", "Trakčné vedenie single",
        "Napájací kábel trakcie", "Prepojovací kábel", "Elektrický vodič na stĺpy" };

    private int type, arm;
    private boolean live;

    @Override
    @SuppressWarnings("unchecked")
    public void initGui() {
        ItemStack held = mc.thePlayer.getHeldItem();
        if (held != null && held.hasTagCompound()) {
            type = held.getTagCompound().getInteger("type");
            arm = held.getTagCompound().getInteger("arm");
            live = held.getTagCompound().getBoolean("live");
        }
        for (int i = 0; i < TYPES.length; i++) {
            buttonList.add(new GuiButton(i, width / 2 - 110, 40 + i * 24, 220, 20, NAMES[i]));
        }
        buttonList.add(new GuiButton(TYPES.length, width / 2 - 110, 170, 220, 20, armLabel()));
        buttonList.add(new GuiButton(TYPES.length + 1, width / 2 - 110, 194, 220, 20, liveLabel()));
    }

    private String liveLabel() {
        return live ? "Live mód: ZAP (trakcia sa môže pretrhnúť)" : "Live mód: VYP";
    }

    private void send() {
        PacketTool packet = new PacketTool(type, arm);
        packet.live = live;
        RcNetwork.channel.sendToServer(packet);
    }

    private String armLabel() {
        return "Pri dvojitej konzole: rameno " + (arm + 1);
    }

    @Override
    protected void actionPerformed(GuiButton button) {
        if (button.id == TYPES.length) {
            arm = 1 - arm;
            button.displayString = armLabel();
            send();
        } else if (button.id == TYPES.length + 1) {
            live = !live;
            button.displayString = liveLabel();
            send();
        } else {
            type = TYPES[button.id].ordinal();
            send();
            mc.displayGuiScreen(null);
        }
    }

    @Override
    public void drawScreen(int mx, int my, float partial) {
        drawDefaultBackground();
        drawCenteredString(fontRendererObj, "Typ kábla", width / 2, 22, 0xFFFFFF);
        super.drawScreen(mx, my, partial);
    }

    @Override
    public boolean doesGuiPauseGame() {
        return false;
    }
}
