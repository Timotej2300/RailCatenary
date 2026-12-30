package sk.x4yl0n.railcatenary.station;

import net.minecraft.block.Block;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.util.ChatComponentText;
import net.minecraft.world.World;

import sk.x4yl0n.railcatenary.RailCatenary;
import sk.x4yl0n.railcatenary.board.BoardData;
import sk.x4yl0n.railcatenary.core.StationSystem;
import sk.x4yl0n.railcatenary.core.TramSystem;
import sk.x4yl0n.railcatenary.core.WebSync;
import sk.x4yl0n.railcatenary.tram.TramData;
import sk.x4yl0n.railcatenary.net.PacketStation;
import sk.x4yl0n.railcatenary.net.RcNetwork;
import sk.x4yl0n.railcatenary.rccs.ServerActions;

/** Bezi v hlavnom vlakne servera. */
public final class StationActions {

    public static void handle(EntityPlayerMP p, PacketStation m) {
        World w = p.worldObj;
        if (!w.blockExists(m.x, m.y, m.z) || p.getDistanceSq(m.x + 0.5, m.y + 0.5, m.z + 0.5) > 64) return;
        Block block = w.getBlock(m.x, m.y, m.z);
        if (!(block instanceof BlockStation)) return;
        if (!ServerActions.allowed(p)) {
            p.addChatMessage(new ChatComponentText("Nemáte oprávnenie dispečera."));
            return;
        }
        StationData data = StationData.get(w);
        if (block == RailCatenary.stationPc || block == RailCatenary.tramPc) {
            String id = block == RailCatenary.tramPc ? TramData.id(m.x, m.y, m.z) : StationData.id(m.x, m.y, m.z);
            if (m.op.equals("power")) {
                data.power.put(id, !Boolean.TRUE.equals(data.power.get(id)));
                data.markDirty();
            }
            if (m.op.equals("web") && block == RailCatenary.stationPc) {
                if (data.web.remove(id) == null) {
                    data.web.put(id, new String[] { WebSync.newCode(), WebSync.newSecret() });
                }
                data.markDirty();
            }
            boolean on = Boolean.TRUE.equals(data.power.get(id));
            String[] link = data.web.get(id);
            String code = block != RailCatenary.stationPc || !WebLink.enabled ? "-" : link == null ? "" : link[0];
            reply(p, m, "power", on ? "1" : "0", code);
            return;
        }
        String id = data.monitors.get(m.x + "," + m.y + "," + m.z);
        if (id == null) {
            p.addChatMessage(new ChatComponentText("Monitor nie je prepojený (bonder: počítač, potom monitor)."));
            return;
        }
        if (!Boolean.TRUE.equals(data.power.get(id))) {
            p.addChatMessage(new ChatComponentText("Počítač je vypnutý."));
            return;
        }
        if (id.startsWith("!")) {
            tram(p, m, id);
            return;
        }
        StationSystem system = data.system(id);
        String message = "";
        if (!m.op.equals("open") && m.args.length() <= 500) {
            message = system.execute(System.currentTimeMillis(), m.args.split("\t", -1));
            data.markDirty();
            BoardData.get(w).changed(w, id);
        }
        reply(p, m, "screen", message, system.summary());
    }

    private static void tram(EntityPlayerMP p, PacketStation m, String id) {
        World w = p.worldObj;
        TramData data = TramData.get(w);
        TramSystem system = data.system(id);
        String message = "";
        if (!m.op.equals("open") && m.args.length() <= 500) {
            message = system.execute(System.currentTimeMillis(), m.args.split("\t", -1));
            data.markDirty();
            BoardData.get(w).changed(w, id);
        }
        reply(p, m, "tram", message, system.summary());
    }

    private static void reply(EntityPlayerMP p, PacketStation m, String op, String message, String summary) {
        RcNetwork.channel.sendTo(new PacketStation(m.x, m.y, m.z, op, message + "\t" + summary), p);
    }
}
