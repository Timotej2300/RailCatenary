package sk.x4yl0n.railcatenary.net;

import com.google.common.base.Charsets;

import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import io.netty.buffer.ByteBuf;
import sk.x4yl0n.railcatenary.RailCatenary;

public class PacketStatus implements IMessage {

    private String text = "";

    public PacketStatus() {}

    public PacketStatus(String text) {
        this.text = text;
    }

    @Override
    public void toBytes(ByteBuf b) {
        byte[] bytes = text.getBytes(Charsets.UTF_8);
        b.writeInt(bytes.length);
        b.writeBytes(bytes);
    }

    @Override
    public void fromBytes(ByteBuf b) {
        byte[] bytes = new byte[Math.max(0, Math.min(b.readInt(), b.readableBytes()))];
        b.readBytes(bytes);
        text = new String(bytes, Charsets.UTF_8);
    }

    public static class Handler implements IMessageHandler<PacketStatus, IMessage> {

        @Override
        public IMessage onMessage(PacketStatus m, MessageContext ctx) {
            RailCatenary.proxy.consoleStatus(m.text);
            return null;
        }
    }
}
