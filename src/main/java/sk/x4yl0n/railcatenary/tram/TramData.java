package sk.x4yl0n.railcatenary.tram;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.nbt.NBTTagString;
import net.minecraft.world.World;
import net.minecraft.world.WorldSavedData;

import sk.x4yl0n.railcatenary.board.BoardData;
import sk.x4yl0n.railcatenary.core.TramSystem;

/** Elektrickove pocitace dimenzie. ID zacina "!". */
public class TramData extends WorldSavedData {

    private static final String KEY = "railcatenary_tram";

    private final Map<String, TramSystem> systems = new HashMap<String, TramSystem>();

    public TramData(String key) {
        super(key);
    }

    public static TramData get(World world) {
        TramData data = (TramData) world.perWorldStorage.loadData(TramData.class, KEY);
        if (data == null) {
            data = new TramData(KEY);
            world.perWorldStorage.setData(KEY, data);
        }
        return data;
    }

    public static String id(int x, int y, int z) {
        return "!" + Integer.toHexString(x & 0xFFFFF) + "-" + Integer.toHexString(y) + "-"
            + Integer.toHexString(z & 0xFFFFF);
    }

    public TramSystem system(String id) {
        TramSystem s = systems.get(id);
        if (s == null) {
            s = new TramSystem();
            systems.put(id, s);
        }
        return s;
    }

    /** Kody zastavok pouzite inymi pocitacmi. */
    public Set<String> codesExcept(String id) {
        Set<String> out = new HashSet<String>();
        for (Map.Entry<String, TramSystem> e : systems.entrySet()) {
            if (!e.getKey().equals(id)) out.addAll(e.getValue().codes());
        }
        return out;
    }

    public void tick(World world) {
        long now = System.currentTimeMillis();
        for (Map.Entry<String, TramSystem> e : systems.entrySet()) {
            if (e.getValue().tick(now)) {
                markDirty();
                BoardData.get(world).changed(world, e.getKey());
            }
        }
    }

    public String exit(World world, String code) {
        for (Map.Entry<String, TramSystem> e : systems.entrySet()) {
            if (!e.getValue().codes().contains(code.toUpperCase())) continue;
            String message = e.getValue().exit(System.currentTimeMillis(), code);
            markDirty();
            BoardData.get(world).changed(world, e.getKey());
            return message;
        }
        return "Chyba: zastavka " + code + " neexistuje.";
    }

    @Override
    public void readFromNBT(NBTTagCompound nbt) {
        systems.clear();
        NBTTagList list = nbt.getTagList("systems", 10);
        for (int i = 0; i < list.tagCount(); i++) {
            NBTTagCompound t = list.getCompoundTagAt(i);
            TramSystem s = system(t.getString("id"));
            NBTTagList records = t.getTagList("records", 8);
            for (int j = 0; j < records.tagCount(); j++) s.load(records.getStringTagAt(j).split("\t", -1));
        }
    }

    @Override
    public void writeToNBT(NBTTagCompound nbt) {
        NBTTagList list = new NBTTagList();
        for (Map.Entry<String, TramSystem> e : systems.entrySet()) {
            NBTTagCompound t = new NBTTagCompound();
            t.setString("id", e.getKey());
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
    }
}
