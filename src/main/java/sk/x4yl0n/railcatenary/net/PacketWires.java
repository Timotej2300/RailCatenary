package sk.x4yl0n.railcatenary.net;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import io.netty.buffer.ByteBuf;
import sk.x4yl0n.railcatenary.RailCatenary;
import sk.x4yl0n.railcatenary.core.Wire;
import sk.x4yl0n.railcatenary.core.WireNetwork;
import sk.x4yl0n.railcatenary.core.WireType;

/** Zoznam vodicov dimenzie, smer iba server -> klient. */
public class PacketWires implements IMessage {

    private List<Wire> wires = new ArrayList<Wire>();

    public PacketWires() {}

    public PacketWires(List<Wire> source) {
        wires = new ArrayList<Wire>(source);
    }

    @Override
    public void toBytes(ByteBuf b) {
        b.writeInt(wires.size());
        for (Wire w : wires) {
            b.writeInt(w.x1).writeInt(w.y1).writeInt(w.z1);
            b.writeInt(w.x2).writeInt(w.y2).writeInt(w.z2);
            b.writeByte(w.type.ordinal());
            b.writeByte(w.arm1).writeByte(w.arm2);
            b.writeByte(w.broken);
            b.writeDouble(w.sag).writeInt(w.color).writeFloat(w.width);
        }
    }

    @Override
    public void fromBytes(ByteBuf b) {
        int n = Math.min(b.readInt(), WireNetwork.MAX_WIRES);
        for (int i = 0; i < n; i++) {
            int x1 = b.readInt(), y1 = b.readInt(), z1 = b.readInt();
            int x2 = b.readInt(), y2 = b.readInt(), z2 = b.readInt();
            WireType type = WireType.byIndex(b.readByte());
            int arm1 = b.readByte(), arm2 = b.readByte(), broken = b.readByte();
            Wire w = new Wire(x1, y1, z1, x2, y2, z2, type, b.readDouble(), b.readInt(), b.readFloat())
                .arms(arm1, arm2);
            w.broken = broken;
            wires.add(w);
        }
    }

    public static class Handler implements IMessageHandler<PacketWires, IMessage> {

        @Override
        public IMessage onMessage(PacketWires message, MessageContext ctx) {
            RailCatenary.proxy.setWires(Collections.unmodifiableList(message.wires));
            return null;
        }
    }
}
