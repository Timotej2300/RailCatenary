package sk.x4yl0n.railcatenary.client;

import java.util.List;

import cpw.mods.fml.client.registry.ClientRegistry;
import cpw.mods.fml.client.registry.RenderingRegistry;
import net.minecraft.client.Minecraft;
import net.minecraftforge.common.MinecraftForge;

import sk.x4yl0n.railcatenary.CommonProxy;
import sk.x4yl0n.railcatenary.arm.TileArm;
import sk.x4yl0n.railcatenary.block.BlockCatenary;
import sk.x4yl0n.railcatenary.board.TileBoard;
import sk.x4yl0n.railcatenary.core.Wire;

public class ClientProxy extends CommonProxy {

    private final WireRenderer renderer = new WireRenderer();

    @Override
    public void init() {
        BlockCatenary.renderId = RenderingRegistry.getNextAvailableRenderId();
        RenderingRegistry.registerBlockHandler(new CatenaryRenderer(BlockCatenary.renderId));
        MinecraftForge.EVENT_BUS.register(renderer);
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
