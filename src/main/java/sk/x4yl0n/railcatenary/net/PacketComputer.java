package sk.x4yl0n.railcatenary.net;

import cpw.mods.fml.common.network.ByteBufUtils;
import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import io.netty.buffer.ByteBuf;
import sk.x4yl0n.railcatenary.RailCatenary;
import sk.x4yl0n.railcatenary.rccs.ServerActions;

public class PacketComputer implements IMessage {

    public static final byte OPEN = 0, SAVE = 1, RUN = 2, DELETE = 3, REPLY = 4;

    public byte action;
    public int x, y, z;
    public String path = "", content = "", info = "";

    public PacketComputer() {}

    public PacketComputer(byte action, int x, int y, int z, String path, String content, String info) {
        this.action = action;
        this.x = x;
        this.y = y;
        this.z = z;
        this.path = path;
        this.content = content;
        this.info = info;
    }

    @Override
    public void toBytes(ByteBuf b) {
        b.writeByte(action);
        b.writeInt(x).writeInt(y).writeInt(z);
        ByteBufUtils.writeUTF8String(b, path);
        ByteBufUtils.writeUTF8String(b, content);
        ByteBufUtils.writeUTF8String(b, info);
    }

    @Override
    public void fromBytes(ByteBuf b) {
        action = b.readByte();
        x = b.readInt();
        y = b.readInt();
        z = b.readInt();
        path = ByteBufUtils.readUTF8String(b);
        content = ByteBufUtils.readUTF8String(b);
        info = ByteBufUtils.readUTF8String(b);
    }

    public static class ToServer implements IMessageHandler<PacketComputer, IMessage> {

        @Override
        public IMessage onMessage(PacketComputer m, MessageContext ctx) {
            ServerActions.enqueue(ctx.getServerHandler().playerEntity, m);
            return null;
        }
    }

    public static class ToClient implements IMessageHandler<PacketComputer, IMessage> {

        @Override
        public IMessage onMessage(PacketComputer m, MessageContext ctx) {
            RailCatenary.proxy.computerReply(m.path, m.content, m.info);
            return null;
        }
    }
}
