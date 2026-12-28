package sk.x4yl0n.railcatenary.net;

import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import io.netty.buffer.ByteBuf;
import sk.x4yl0n.railcatenary.core.ArmSettings;
import sk.x4yl0n.railcatenary.rccs.ServerActions;

public class PacketArm implements IMessage {

    public int x, y, z, index;
    public int[] settings = ArmSettings.defaults();

    public PacketArm() {}

    public PacketArm(int x, int y, int z, int[] settings) {
        this.x = x;
        this.y = y;
        this.z = z;
        this.settings = settings.clone();
    }

    @Override
    public void toBytes(ByteBuf b) {
        b.writeInt(x).writeInt(y).writeInt(z).writeInt(index);
        for (int v : settings) b.writeByte(v);
    }

    @Override
    public void fromBytes(ByteBuf b) {
        x = b.readInt();
        y = b.readInt();
        z = b.readInt();
        index = b.readInt();
        for (int i = 0; i < ArmSettings.COUNT; i++) settings[i] = b.readByte();
        settings = ArmSettings.clean(settings);
    }

    public static class Handler implements IMessageHandler<PacketArm, IMessage> {

        @Override
        public IMessage onMessage(PacketArm m, MessageContext ctx) {
            ServerActions.enqueue(ctx.getServerHandler().playerEntity, m);
            return null;
        }
    }
}
