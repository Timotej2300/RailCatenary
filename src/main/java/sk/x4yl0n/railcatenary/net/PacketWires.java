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
            b.writeDouble(w.sag).writeInt(w.color).writeFloat(w.width);
        }
    }

    @Override
    public void fromBytes(ByteBuf b) {
        int n = Math.min(b.readInt(), WireNetwork.MAX_WIRES);
        for (int i = 0; i < n; i++) {
            wires.add(new Wire(b.readInt(), b.readInt(), b.readInt(), b.readInt(), b.readInt(), b.readInt(),
                WireType.byIndex(b.readByte()), b.readDouble(), b.readInt(), b.readFloat()));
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
