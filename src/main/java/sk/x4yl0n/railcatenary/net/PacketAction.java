package sk.x4yl0n.railcatenary.net;

import cpw.mods.fml.common.network.ByteBufUtils;
import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import io.netty.buffer.ByteBuf;
import sk.x4yl0n.railcatenary.rccs.ServerActions;

public class PacketAction implements IMessage {

    public static final byte PLAY = 0, STOP = 1, REFRESH = 2, DEVICE = 3;

    public byte type;
    public int x, y, z, radius;
    public String train = "", station = "";
    public int volume = 100;

    public PacketAction() {}

    public PacketAction(byte type, int x, int y, int z, String train, int radius) {
        this.type = type;
        this.x = x;
        this.y = y;
        this.z = z;
        this.train = train;
        this.radius = radius;
    }

    @Override
    public void toBytes(ByteBuf b) {
        b.writeByte(type);
        b.writeInt(x).writeInt(y).writeInt(z).writeInt(radius);
        ByteBufUtils.writeUTF8String(b, train);
        ByteBufUtils.writeUTF8String(b, station);
        b.writeInt(volume);
    }

    @Override
    public void fromBytes(ByteBuf b) {
        type = b.readByte();
        x = b.readInt();
        y = b.readInt();
        z = b.readInt();
        radius = b.readInt();
        train = ByteBufUtils.readUTF8String(b);
        station = ByteBufUtils.readUTF8String(b);
        volume = b.readInt();
    }

    public static class Handler implements IMessageHandler<PacketAction, IMessage> {

        @Override
        public IMessage onMessage(PacketAction m, MessageContext ctx) {
            ServerActions.enqueue(ctx.getServerHandler().playerEntity, m);
            return null;
        }
    }
}
