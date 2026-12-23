package sk.x4yl0n.railcatenary.computer;

import java.util.HashMap;
import java.util.Map;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.world.World;
import net.minecraft.world.WorldSavedData;

import sk.x4yl0n.railcatenary.core.ComputerFiles;

/** Disky vsetkych pocitacov dimenzie podla pozicie bloku. */
public class ComputerData extends WorldSavedData {

    private static final String KEY = "railcatenary_computers";
    private final Map<String, ComputerFiles> disks = new HashMap<String, ComputerFiles>();

    public ComputerData(String key) {
        super(key);
    }

    public static ComputerData get(World world) {
        ComputerData data = (ComputerData) world.perWorldStorage.loadData(ComputerData.class, KEY);
        if (data == null) {
            data = new ComputerData(KEY);
            world.perWorldStorage.setData(KEY, data);
        }
        return data;
    }

    public ComputerFiles disk(int x, int y, int z) {
        String key = x + "," + y + "," + z;
        ComputerFiles f = disks.get(key);
        if (f == null) {
            f = new ComputerFiles();
            disks.put(key, f);
        }
        return f;
    }

    @Override
    @SuppressWarnings("unchecked")
    public void readFromNBT(NBTTagCompound nbt) {
        disks.clear();
        for (String key : (Iterable<String>) nbt.func_150296_c()) {
            ComputerFiles f = new ComputerFiles();
            NBTTagList list = nbt.getTagList(key, 10);
            for (int i = 0; i < list.tagCount(); i++) {
                NBTTagCompound t = list.getCompoundTagAt(i);
                f.save(t.getString("n"), t.getString("c"));
            }
            disks.put(key, f);
        }
    }

    @Override
    public void writeToNBT(NBTTagCompound nbt) {
        for (Map.Entry<String, ComputerFiles> disk : disks.entrySet()) {
            NBTTagList list = new NBTTagList();
            for (Map.Entry<String, String> file : disk.getValue().all().entrySet()) {
                NBTTagCompound t = new NBTTagCompound();
                t.setString("n", file.getKey());
                t.setString("c", file.getValue());
                list.appendTag(t);
            }
            nbt.setTag(disk.getKey(), list);
        }
    }
}
