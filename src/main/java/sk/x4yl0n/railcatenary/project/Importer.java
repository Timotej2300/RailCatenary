package sk.x4yl0n.railcatenary.project;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

import net.minecraft.world.World;

import sk.x4yl0n.railcatenary.RailCatenary;
import sk.x4yl0n.railcatenary.board.BoardData;
import sk.x4yl0n.railcatenary.computer.ComputerData;
import sk.x4yl0n.railcatenary.core.Blueprint;
import sk.x4yl0n.railcatenary.core.ComputerFiles;
import sk.x4yl0n.railcatenary.core.Project;
import sk.x4yl0n.railcatenary.core.Wire;
import sk.x4yl0n.railcatenary.core.WireType;
import sk.x4yl0n.railcatenary.item.ItemBlueprint;
import sk.x4yl0n.railcatenary.net.RcNetwork;
import sk.x4yl0n.railcatenary.rccs.DeviceData;
import sk.x4yl0n.railcatenary.world.WireSavedData;

/** Postavi projekt relativne k bodu (ox, oy, oz), kde oy je prvy volny blok nad zemou. */
public final class Importer {

    private static final Pattern NAME = Pattern.compile("[A-Za-z0-9_-]{1,32}\\.rcproj");

    public static String run(World world, String name, int ox, int oy, int oz, ComputerFiles disk) {
        if (!NAME.matcher(name).matches()) return "Neplatny nazov projektu.";
        File file = new File(RailCatenary.projects, name);
        if (!file.isFile()) return "Projekt sa nenasiel: " + name;
        try {
            Project p = Project.load(file);
            List<int[]> masts = new ArrayList<int[]>();
            for (String[] r : p.table("masts")) {
                int x = ox + bounded(r[0]), z = oz + bounded(r[1]), dir = Integer.parseInt(r[2]) & 3;
                masts.add(new int[] { x, z, dir });
                if (masts.size() > 100) return "Prilis vela stoziarov.";
            }
            // najprv overit miesto, potom stavat
            if (oy < 1 || oy > 248) return "Nevhodna vyska.";
            for (int[] m : masts) {
                for (Blueprint.Piece piece : Blueprint.layout(Blueprint.Type.CANTILEVER, m[2])) {
                    int x = m[0] + piece.x, y = oy + piece.y, z = m[1] + piece.z;
                    if (!world.blockExists(x, y, z)) return "Oblast nie je nacitana.";
                    if (!world.getBlock(x, y, z).isReplaceable(world, x, y, z)) {
                        return "Miesto je obsadene: " + x + " " + y + " " + z;
                    }
                }
            }
            List<int[]> connectors = new ArrayList<int[]>();
            for (int[] m : masts) {
                for (Blueprint.Piece piece : Blueprint.layout(Blueprint.Type.CANTILEVER, m[2])) {
                    int x = m[0] + piece.x, y = oy + piece.y, z = m[1] + piece.z;
                    world.setBlock(x, y, z, ItemBlueprint.block(piece.part), piece.meta, 3);
                    if (piece.part == Blueprint.Part.CONNECTOR) connectors.add(new int[] { x, y, z });
                }
            }
            int skipped = 0;
            WireSavedData wires = WireSavedData.get(world);
            for (String[] r : p.table("wires")) {
                int[] a = connectors.get(Integer.parseInt(r[0])), b = connectors.get(Integer.parseInt(r[1]));
                Wire w = new Wire(a[0], a[1], a[2], b[0], b[1], b[2], WireType.byIndex(Integer.parseInt(r[2])));
                if (wires.network.add(w) != sk.x4yl0n.railcatenary.core.WireNetwork.Result.OK) skipped++;
            }
            wires.markDirty();
            RcNetwork.syncDimension(world);

            BoardData boards = BoardData.get(world);
            for (String[] r : p.table("timetable")) {
                if (r.length == 7 && boards.timetable.set(r[0], r[1], r[2], r[3], r[4], r[5], r[6]) == null) {
                    boards.changed(world, r[0]);
                } else skipped++;
            }
            for (String[] r : p.table("design")) {
                if (r.length == 4 && boards.timetable.design(r[0], r[1], r[2], r[3]) == null) {
                    boards.changed(world, r[0]);
                } else skipped++;
            }
            DeviceData devices = DeviceData.get(world);
            for (String[] r : p.table("devices")) {
                if (devices.registry.execute(r) != null) skipped++;
            }
            devices.markDirty();
            for (Map.Entry<String, byte[]> s : p.folder("sounds/").entrySet()) {
                File target = new File(RailCatenary.sounds, s.getKey());
                if (target.exists()) {
                    skipped++; // existujuce nahravky sa neprepisuju
                    continue;
                }
                FileOutputStream out = new FileOutputStream(target);
                try {
                    out.write(s.getValue());
                } finally {
                    out.close();
                }
            }
            if (disk != null) {
                for (Map.Entry<String, byte[]> l : p.folder("lua/").entrySet()) {
                    if (disk.save(l.getKey(), new String(l.getValue(), "UTF-8")) != null) skipped++;
                }
                ComputerData.get(world).markDirty();
            }
            return "Import hotovy: stoziarov " + masts.size() + ", preskocenych poloziek " + skipped;
        } catch (IOException e) {
            return "Import zlyhal: " + e.getMessage();
        } catch (RuntimeException e) {
            return "Chybne udaje v projekte.";
        }
    }

    private static int bounded(String s) {
        int v = Integer.parseInt(s);
        if (v < -256 || v > 256) throw new IllegalArgumentException();
        return v;
    }
}
