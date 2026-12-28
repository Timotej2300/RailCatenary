package sk.x4yl0n.railcatenary;

import java.util.List;

import sk.x4yl0n.railcatenary.core.Wire;
import sk.x4yl0n.railcatenary.net.PacketStation;

public class CommonProxy {

    public void init() {}

    public void setWires(List<Wire> wires) {}

    public void openConsole(int x, int y, int z) {}

    public void audioChunk(int id, int index, int total, byte[] data, int volume) {}

    public void stopAudio() {}

    public void openComputer(int x, int y, int z) {}

    public void openArm(int x, int y, int z) {}

    public void openTool() {}

    public void station(PacketStation message) {}

    public void computerReply(String path, String content, String info) {}

    public void consoleStatus(String text) {}
}
