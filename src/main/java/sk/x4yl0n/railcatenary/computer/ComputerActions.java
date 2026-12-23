package sk.x4yl0n.railcatenary.computer;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.world.World;

import sk.x4yl0n.railcatenary.RailCatenary;
import sk.x4yl0n.railcatenary.board.BoardData;
import sk.x4yl0n.railcatenary.core.ComputerFiles;
import sk.x4yl0n.railcatenary.core.LuaRunner;
import sk.x4yl0n.railcatenary.net.PacketComputer;
import sk.x4yl0n.railcatenary.net.RcNetwork;
import sk.x4yl0n.railcatenary.project.Importer;
import sk.x4yl0n.railcatenary.rccs.DeviceData;
import sk.x4yl0n.railcatenary.rccs.ServerActions;

/** Bezi v hlavnom vlakne servera. */
public final class ComputerActions {

    public static void handle(EntityPlayerMP p, PacketComputer m) {
        final World w = p.worldObj;
        final int x = m.x, y = m.y, z = m.z;
        if (!w.blockExists(x, y, z) || w.getBlock(x, y, z) != RailCatenary.computer
            || p.getDistanceSq(x + 0.5, y + 0.5, z + 0.5) > 64 || !ServerActions.allowed(p)) return;
        ComputerData data = ComputerData.get(w);
        ComputerFiles disk = data.disk(x, y, z);
        String output = "", path = m.path, content = m.content;
        if (m.action == PacketComputer.SAVE || m.action == PacketComputer.RUN) {
            String error = disk.save(path, content);
            data.markDirty();
            if (error != null) output = error;
            else if (m.action == PacketComputer.SAVE) output = "Ulozene.";
            else output = run(w, x, y, z, content, disk);
        } else if (m.action == PacketComputer.DELETE) {
            disk.delete(path);
            data.markDirty();
            content = "";
            output = "Zmazane.";
        } else {
            String stored = disk.read(path);
            content = stored == null ? "" : stored;
        }
        StringBuilder files = new StringBuilder();
        for (String f : disk.list()) files.append(f).append(' ');
        RcNetwork.channel.sendTo(
            new PacketComputer(PacketComputer.REPLY, x, y, z, path, content, files + "\n" + output), p);
    }

    /** ID displeja sparovaneho s pocitacom. */
    public static String screenId(int x, int y, int z) {
        return "pc" + Integer.toHexString(x & 0xFFFFF) + "-" + Integer.toHexString(y) + "-"
            + Integer.toHexString(z & 0xFFFFF);
    }

    private static String run(final World w, final int x, final int y, final int z, String source,
        final ComputerFiles disk) {
        return LuaRunner.run(source, host(w, x, y, z, disk));
    }

    public static LuaRunner.Host host(final World w, final int x, final int y, final int z,
        final ComputerFiles disk) {
        return new LuaRunner.Host() {

            @Override
            public String call(String function, String[] a) {
                if (function.equals("import") && a.length == 1) {
                    // stoziare sa stavaju od bloku vedla pocitaca
                    return Importer.run(w, a[0], x + 2, y, z + 2, disk);
                }
                if (function.equals("announce") && a.length >= 1) {
                    return ServerActions.announce(w, x, y, z, a[0], 48, opt(a, 1), 100);
                }
                if (function.equals("device") && a.length >= 2) {
                    DeviceData d = DeviceData.get(w);
                    String error = d.registry.execute(a);
                    d.markDirty();
                    return error == null ? "OK" : error;
                }
                if (function.equals("devices")) {
                    StringBuilder b = new StringBuilder();
                    for (String line : DeviceData.get(w).registry.describe()) b.append(line).append('\n');
                    return b.toString();
                }
                if (function.equals("setTrain") && a.length >= 4) {
                    BoardData b = BoardData.get(w);
                    String error = b.timetable.set(a[0], a[1], a[2], a[3], opt(a, 4), opt(a, 5), opt(a, 6));
                    if (error != null) return error;
                    b.changed(w, a[0]);
                    return "OK";
                }
                if (function.equals("train") && a.length >= 3) {
                    String[] full = new String[a.length + 1];
                    full[0] = screenId(x, y, z);
                    System.arraycopy(a, 0, full, 1, a.length);
                    return call("setTrain", full);
                }
                if (function.equals("untrain") && a.length == 1) {
                    return call("removeTrain", new String[] { screenId(x, y, z), a[0] });
                }
                if (function.equals("removeTrain") && a.length == 2) {
                    BoardData b = BoardData.get(w);
                    b.timetable.remove(a[0], a[1]);
                    b.changed(w, a[0]);
                    return "OK";
                }
                return "Nespravne argumenty: rc." + function;
            }
        };
    }

    private static String opt(String[] a, int i) {
        return i < a.length ? a[i] : "";
    }
}
