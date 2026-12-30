package sk.x4yl0n.railcatenary.client;

import java.util.List;

import cpw.mods.fml.client.registry.ClientRegistry;
import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import cpw.mods.fml.client.registry.RenderingRegistry;
import net.minecraft.client.Minecraft;
import net.minecraftforge.common.MinecraftForge;

import sk.x4yl0n.railcatenary.CommonProxy;
import sk.x4yl0n.railcatenary.arm.TileArm;
import sk.x4yl0n.railcatenary.block.BlockCatenary;
import sk.x4yl0n.railcatenary.board.TileBoard;
import sk.x4yl0n.railcatenary.net.PacketStation;
import sk.x4yl0n.railcatenary.core.Wire;

public class ClientProxy extends CommonProxy {

    private final WireRenderer renderer = new WireRenderer();

    @Override
    public void init() {
        BlockCatenary.renderId = RenderingRegistry.getNextAvailableRenderId();
        RenderingRegistry.registerBlockHandler(new CatenaryRenderer(BlockCatenary.renderId));
        MinecraftForge.EVENT_BUS.register(renderer);
        FMLCommonHandler.instance().bus().register(this);
        ClientRegistry.bindTileEntitySpecialRenderer(TileBoard.class, new BoardRenderer());
        ClientRegistry.bindTileEntitySpecialRenderer(TileArm.class, new ArmRenderer());
    }

    @Override
    public void setWires(List<Wire> wires) {
        renderer.wires = wires;
    }

    private final AudioPlayer audio = new AudioPlayer();

    @Override
    public void openConsole(int x, int y, int z) {
        Minecraft.getMinecraft().displayGuiScreen(new GuiConsole(x, y, z));
    }

    @Override
    public void audioChunk(int id, int index, int total, byte[] data, int volume) {
        audio.chunk(id, index, total, data, volume);
    }

    @Override
    public void stopAudio() {
        audio.stop();
    }

    @Override
    public void consoleStatus(String text) {
        if (text.startsWith("D\n")) GuiDiagram.data = text.substring(2);
        else GuiConsole.status = text;
    }

    @Override
    public void openTool() {
        Minecraft.getMinecraft().displayGuiScreen(new GuiTool());
    }

    private volatile PacketStation pending;

    /** Prichadza zo sietoveho vlakna; obrazovka sa otvori v hlavnom ticku. */
    @Override
    public void station(PacketStation message) {
        pending = message;
    }

    @SubscribeEvent
    public void clientTick(TickEvent.ClientTickEvent event) {
        PacketStation m = pending;
        if (m == null || event.phase != TickEvent.Phase.END) return;
        pending = null;
        Minecraft mc = Minecraft.getMinecraft();
        String[] data = m.args.split("\t", 2);
        if (m.op.equals("power")) {
            mc.displayGuiScreen(new GuiPower(m.x, m.y, m.z, data[0].equals("1"), data.length > 1 ? data[1] : "-"));
        } else {
            boolean tram = m.op.equals("tram");
            if (!(mc.currentScreen instanceof GuiMonitor) || ((GuiMonitor) mc.currentScreen).tram != tram) {
                mc.displayGuiScreen(new GuiMonitor(m.x, m.y, m.z, tram));
            }
            GuiMonitor gui = (GuiMonitor) mc.currentScreen;
            gui.message = data[0];
            gui.summary = data.length > 1 ? data[1] : "";
        }
    }

    @Override
    public void openArm(int x, int y, int z) {
        Minecraft.getMinecraft().displayGuiScreen(new GuiArm(x, y, z));
    }

    @Override
    public void openComputer(int x, int y, int z) {
        Minecraft.getMinecraft().displayGuiScreen(new GuiComputer(x, y, z));
    }

    @Override
    public void computerReply(String path, String content, String info) {
        GuiComputer.receive(path, content, info);
    }
}
