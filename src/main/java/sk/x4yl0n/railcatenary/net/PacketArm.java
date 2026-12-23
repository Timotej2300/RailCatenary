package sk.x4yl0n.railcatenary.net;

import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import io.netty.buffer.ByteBuf;
import sk.x4yl0n.railcatenary.rccs.ServerActions;

public class PacketArm implements IMessage {

    public int x, y, z, length, height, stagger;
    public boolean holder;

    public PacketArm() {}

    public PacketArm(int x, int y, int z, int length, int height, int stagger, boolean holder) {
        this.x = x;
        this.y = y;
        this.z = z;
        this.length = length;
        this.height = height;
        this.stagger = stagger;
        this.holder = holder;
    }

    @Override
    public void toBytes(ByteBuf b) {
        b.writeInt(x).writeInt(y).writeInt(z).writeInt(length).writeInt(height).writeInt(stagger);
        b.writeBoolean(holder);
    }

    @Override
    public void fromBytes(ByteBuf b) {
        x = b.readInt();
        y = b.readInt();
        z = b.readInt();
        length = b.readInt();
        height = b.readInt();
        stagger = b.readInt();
        holder = b.readBoolean();
    }

    public static class Handler implements IMessageHandler<PacketArm, IMessage> {

        @Override
        public IMessage onMessage(PacketArm m, MessageContext ctx) {
            ServerActions.enqueue(ctx.getServerHandler().playerEntity, m);
            return null;
        }
    }
}
