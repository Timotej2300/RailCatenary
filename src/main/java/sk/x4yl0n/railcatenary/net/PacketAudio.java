package sk.x4yl0n.railcatenary.net;

import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import io.netty.buffer.ByteBuf;
import sk.x4yl0n.railcatenary.RailCatenary;

/** Cast OGG suboru; total == 0 znamena zastavit. */
public class PacketAudio implements IMessage {

    private int id, index, total, volume = 100;
    private byte[] data = new byte[0];

    public PacketAudio() {}

    public PacketAudio(int id, int index, int total, byte[] data, int volume) {
        this.volume = volume;
        this.id = id;
        this.index = index;
        this.total = total;
        this.data = data;
    }

    public static PacketAudio stop() {
        return new PacketAudio(0, 0, 0, new byte[0], 0);
    }

    @Override
    public void toBytes(ByteBuf b) {
        b.writeInt(volume);
        b.writeInt(id).writeInt(index).writeInt(total).writeInt(data.length);
        b.writeBytes(data);
    }

    @Override
    public void fromBytes(ByteBuf b) {
        volume = b.readInt();
        id = b.readInt();
        index = b.readInt();
        total = b.readInt();
        data = new byte[Math.max(0, Math.min(b.readInt(), b.readableBytes()))];
        b.readBytes(data);
    }

    public static class Handler implements IMessageHandler<PacketAudio, IMessage> {

        @Override
        public IMessage onMessage(PacketAudio m, MessageContext ctx) {
            if (m.total == 0) RailCatenary.proxy.stopAudio();
            else RailCatenary.proxy.audioChunk(m.id, m.index, m.total, m.data, m.volume);
            return null;
        }
    }
}
