package sk.x4yl0n.railcatenary.net;

import com.google.common.base.Charsets;

import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import io.netty.buffer.ByteBuf;
import sk.x4yl0n.railcatenary.RailCatenary;
import sk.x4yl0n.railcatenary.rccs.ServerActions;

public class PacketStation implements IMessage {

    public int x, y, z;
    public String op = "", args = "";

    public PacketStation() {}

    public PacketStation(int x, int y, int z, String op, String args) {
        this.x = x;
        this.y = y;
        this.z = z;
        this.op = op;
        this.args = args;
    }

    @Override
    public void toBytes(ByteBuf b) {
        b.writeInt(x).writeInt(y).writeInt(z);
        write(b, op);
        write(b, args);
    }

    @Override
    public void fromBytes(ByteBuf b) {
        x = b.readInt();
        y = b.readInt();
        z = b.readInt();
        op = read(b);
        args = read(b);
    }

    private static void write(ByteBuf b, String s) {
        byte[] bytes = s.getBytes(Charsets.UTF_8);
        b.writeInt(bytes.length);
        b.writeBytes(bytes);
    }

    private static String read(ByteBuf b) {
        byte[] bytes = new byte[Math.max(0, Math.min(b.readInt(), b.readableBytes()))];
        b.readBytes(bytes);
        return new String(bytes, Charsets.UTF_8);
    }

    public static class ToServer implements IMessageHandler<PacketStation, IMessage> {

        @Override
        public IMessage onMessage(PacketStation m, MessageContext ctx) {
            ServerActions.enqueue(ctx.getServerHandler().playerEntity, m);
            return null;
        }
    }

    public static class ToClient implements IMessageHandler<PacketStation, IMessage> {

        @Override
        public IMessage onMessage(PacketStation m, MessageContext ctx) {
            RailCatenary.proxy.station(m);
            return null;
        }
    }
}
