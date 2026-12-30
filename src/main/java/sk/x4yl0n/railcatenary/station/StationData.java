package sk.x4yl0n.railcatenary.station;

import java.util.HashMap;
import java.util.Map;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.nbt.NBTTagString;
import net.minecraft.world.World;
import net.minecraft.world.WorldSavedData;

import sk.x4yl0n.railcatenary.board.BoardData;
import sk.x4yl0n.railcatenary.core.StationSystem;

/** Dispecerske pocitace dimenzie, zapnutie a prepojene monitory. */
public class StationData extends WorldSavedData {

    private static final String KEY = "railcatenary_station";

    public final Map<String, StationSystem> systems = new HashMap<String, StationSystem>();
    public final Map<String, Boolean> power = new HashMap<String, Boolean>();
    /** pozicia monitora -> ID pocitaca */
    public final Map<String, String> monitors = new HashMap<String, String>();

    /** ID pocitaca -> {kod pre web, tajny kluc} */
    public final Map<String, String[]> web = new HashMap<String, String[]>();

    public StationData(String key) {
        super(key);
    }

    public static StationData get(World world) {
        StationData data = (StationData) world.perWorldStorage.loadData(StationData.class, KEY);
        if (data == null) {
            data = new StationData(KEY);
            world.perWorldStorage.setData(KEY, data);
        }
        return data;
    }

    public static String id(int x, int y, int z) {
        return "~" + Integer.toHexString(x & 0xFFFFF) + "-" + Integer.toHexString(y) + "-"
            + Integer.toHexString(z & 0xFFFFF);
    }

    public StationSystem system(String id) {
        StationSystem s = systems.get(id);
        if (s == null) {
            s = new StationSystem();
            systems.put(id, s);
        }
        return s;
    }

    /** Volane raz za sekundu zo servera. */
    public void tick(World world) {
        long now = System.currentTimeMillis();
        for (Map.Entry<String, StationSystem> e : systems.entrySet()) {
            if (e.getValue().tick(now)) {
                markDirty();
                BoardData.get(world).changed(world, e.getKey());
            }
        }
    }

    @Override
    public void readFromNBT(NBTTagCompound nbt) {
        systems.clear();
        power.clear();
        monitors.clear();
        web.clear();
        NBTTagList links = nbt.getTagList("web", 10);
        for (int i = 0; i < links.tagCount(); i++) {
            NBTTagCompound t = links.getCompoundTagAt(i);
            web.put(t.getString("id"), new String[] { t.getString("code"), t.getString("secret") });
        }
        NBTTagList list = nbt.getTagList("systems", 10);
        for (int i = 0; i < list.tagCount(); i++) {
            NBTTagCompound t = list.getCompoundTagAt(i);
            StationSystem s = system(t.getString("id"));
            power.put(t.getString("id"), t.getBoolean("on"));
            NBTTagList records = t.getTagList("records", 8);
            for (int j = 0; j < records.tagCount(); j++) s.load(records.getStringTagAt(j).split("\t", -1));
        }
        NBTTagList m = nbt.getTagList("monitors", 10);
        for (int i = 0; i < m.tagCount(); i++) {
            monitors.put(m.getCompoundTagAt(i).getString("p"), m.getCompoundTagAt(i).getString("id"));
        }
    }

    @Override
    public void writeToNBT(NBTTagCompound nbt) {
        NBTTagList list = new NBTTagList();
        for (Map.Entry<String, StationSystem> e : systems.entrySet()) {
            NBTTagCompound t = new NBTTagCompound();
            t.setString("id", e.getKey());
            t.setBoolean("on", Boolean.TRUE.equals(power.get(e.getKey())));
            NBTTagList records = new NBTTagList();
            for (String[] r : e.getValue().save()) {
                StringBuilder b = new StringBuilder(r[0]);
                for (int i = 1; i < r.length; i++) b.append('\t').append(r[i]);
                records.appendTag(new NBTTagString(b.toString()));
            }
            t.setTag("records", records);
            list.appendTag(t);
        }
        nbt.setTag("systems", list);
        NBTTagList m = new NBTTagList();
        for (Map.Entry<String, String> e : monitors.entrySet()) {
            NBTTagCompound t = new NBTTagCompound();
            t.setString("p", e.getKey());
            t.setString("id", e.getValue());
            m.appendTag(t);
        }
        nbt.setTag("monitors", m);
        NBTTagList links = new NBTTagList();
        for (Map.Entry<String, String[]> e : web.entrySet()) {
            NBTTagCompound t = new NBTTagCompound();
            t.setString("id", e.getKey());
            t.setString("code", e.getValue()[0]);
            t.setString("secret", e.getValue()[1]);
            links.appendTag(t);
        }
        nbt.setTag("web", links);
    }
}
