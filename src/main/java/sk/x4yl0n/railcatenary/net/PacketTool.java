package sk.x4yl0n.railcatenary.net;

import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import io.netty.buffer.ByteBuf;
import sk.x4yl0n.railcatenary.rccs.ServerActions;

/** Vyber typu kabla a ramena vo Wire Tool. */
public class PacketTool implements IMessage {

    public int type, arm;
    public boolean live;

    public PacketTool() {}

    public PacketTool(int type, int arm) {
        this.type = type;
        this.arm = arm;
    }

    @Override
    public void toBytes(ByteBuf b) {
        b.writeByte(type).writeByte(arm);
        b.writeBoolean(live);
    }

    @Override
    public void fromBytes(ByteBuf b) {
        type = b.readByte();
        arm = b.readByte();
        live = b.readBoolean();
    }

    public static class Handler implements IMessageHandler<PacketTool, IMessage> {

        @Override
        public IMessage onMessage(PacketTool m, MessageContext ctx) {
            ServerActions.enqueue(ctx.getServerHandler().playerEntity, m);
            return null;
        }
    }
}
