package sk.x4yl0n.railcatenary.rccs;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.world.World;
import net.minecraft.world.WorldSavedData;

import sk.x4yl0n.railcatenary.RailCatenary;

/** Reproduktory stanic: {x, y, z} a ID stanice. */
public class SpeakerData extends WorldSavedData {

    private static final String KEY = "railcatenary_speakers";
    private static final int MAX = 500;
    private NBTTagList list = new NBTTagList();

    public SpeakerData(String key) {
        super(key);
    }

    public static SpeakerData get(World world) {
        SpeakerData data = (SpeakerData) world.perWorldStorage.loadData(SpeakerData.class, KEY);
        if (data == null) {
            data = new SpeakerData(KEY);
            world.perWorldStorage.setData(KEY, data);
        }
        return data;
    }

    public boolean add(int x, int y, int z, String station) {
        if (list.tagCount() >= MAX) return false;
        NBTTagList next = new NBTTagList();
        for (int i = 0; i < list.tagCount(); i++) {
            int[] p = list.getCompoundTagAt(i).getIntArray("p");
            if (p[0] != x || p[1] != y || p[2] != z) next.appendTag(list.getCompoundTagAt(i));
        }
        NBTTagCompound t = new NBTTagCompound();
        t.setIntArray("p", new int[] { x, y, z });
        t.setString("s", station);
        next.appendTag(t);
        list = next;
        markDirty();
        return true;
    }

    /** Existujuce reproduktory stanice; znicene v nacitanych chunkoch sa preskocia. */
    public List<int[]> of(World world, String station) {
        List<int[]> out = new ArrayList<int[]>();
        for (int i = 0; i < list.tagCount(); i++) {
            NBTTagCompound t = list.getCompoundTagAt(i);
            int[] p = t.getIntArray("p");
            if (!t.getString("s").equals(station)) continue;
            if (world.blockExists(p[0], p[1], p[2]) && world.getBlock(p[0], p[1], p[2]) != RailCatenary.speaker) {
                continue;
            }
            out.add(p);
        }
        return out;
    }

    @Override
    public void readFromNBT(NBTTagCompound nbt) {
        list = nbt.getTagList("speakers", 10);
    }

    @Override
    public void writeToNBT(NBTTagCompound nbt) {
        nbt.setTag("speakers", list);
    }
}
