package sk.x4yl0n.railcatenary.power;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.ChatComponentText;
import net.minecraft.world.World;

import sk.x4yl0n.railcatenary.RailCatenary;
import sk.x4yl0n.railcatenary.core.Faults;
import sk.x4yl0n.railcatenary.core.Wire;
import sk.x4yl0n.railcatenary.net.RcNetwork;
import sk.x4yl0n.railcatenary.world.WireSavedData;

/** Pretrhnutia live vedenia a vypinanie elektroskrin (meta 0 = zapnute, 1 = vypnute). */
public final class LineFaults {

    /** Raz za sekundu. */
    public static void randomBreak(World world) {
        if (RailCatenary.breakMinutes <= 0 || world.playerEntities.isEmpty()) return;
        for (Wire w : candidates(world)) {
            if (world.rand.nextInt(RailCatenary.breakMinutes * 60) == 0) {
                breakWire(world, w);
                return;
            }
        }
    }

    public static boolean breakOne(World world) {
        List<Wire> live = candidates(world);
        if (live.isEmpty()) return false;
        breakWire(world, live.get(world.rand.nextInt(live.size())));
        return true;
    }

    private static List<Wire> candidates(World world) {
        List<Wire> out = new ArrayList<Wire>();
        for (Wire w : WireSavedData.get(world).network.all()) {
            if (w.live && w.broken == 0) out.add(w);
        }
        return out;
    }

    private static void breakWire(World world, Wire w) {
        WireSavedData data = WireSavedData.get(world);
        Set<String> cabinets = Faults.cabinetsFor(data.network.all(), w, cabinetsIn(world));
        w.broken = Faults.BROKEN;
        data.markDirty();
        RcNetwork.syncDimension(world);
        broadcast(world, "§cTrakčné vedenie sa pretrhlo na súradniciach: " + (w.x1 + w.x2) / 2 + " "
            + (w.y1 + w.y2) / 2 + " " + (w.z1 + w.z2) / 2);
        for (String pos : cabinets) {
            String[] p = pos.split(",");
            int x = Integer.parseInt(p[0]), y = Integer.parseInt(p[1]), z = Integer.parseInt(p[2]);
            world.setBlockMetadataWithNotify(x, y, z, 1, 3);
            broadcast(world, "§eVypadli poistky v skrini: " + x + " " + y + " " + z);
        }
    }

    static Faults.Cabinets cabinetsIn(final World world) {
        return new Faults.Cabinets() {

            @Override
            public boolean at(int x, int y, int z) {
                return world.getBlock(x, y, z) == RailCatenary.cabinet;
            }
        };
    }

    /** Je v useku skrine este pretrhnuty vodic? */
    static boolean stillBroken(World world, int x, int y, int z) {
        List<Wire> wires = WireSavedData.get(world).network.all();
        for (Wire w : wires) {
            if (w.broken != 0 && Faults.cabinetsFor(wires, w, cabinetsIn(world)).contains(x + "," + y + "," + z)) {
                return true;
            }
        }
        return false;
    }

    private static void broadcast(World world, String text) {
        for (Object o : world.playerEntities) ((EntityPlayer) o).addChatMessage(new ChatComponentText(text));
    }
}
