package sk.x4yl0n.railcatenary.rccs;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.nbt.NBTTagString;
import net.minecraft.world.World;
import net.minecraft.world.WorldSavedData;

import sk.x4yl0n.railcatenary.core.DeviceRegistry;

public class DeviceData extends WorldSavedData {

    private static final String KEY = "railcatenary_rccs";

    public DeviceRegistry registry = new DeviceRegistry();

    public DeviceData(String key) {
        super(key);
    }

    public static DeviceData get(World world) {
        DeviceData data = (DeviceData) world.perWorldStorage.loadData(DeviceData.class, KEY);
        if (data == null) {
            data = new DeviceData(KEY);
            world.perWorldStorage.setData(KEY, data);
        }
        return data;
    }

    @Override
    public void readFromNBT(NBTTagCompound nbt) {
        registry = new DeviceRegistry();
        NBTTagList commands = nbt.getTagList("commands", 8);
        for (int i = 0; i < commands.tagCount(); i++) {
            registry.execute(commands.getStringTagAt(i).split("\n"));
        }
        NBTTagList history = nbt.getTagList("history", 8);
        for (int i = history.tagCount() - 1; i >= 0; i--) registry.log(history.getStringTagAt(i));
    }

    @Override
    public void writeToNBT(NBTTagCompound nbt) {
        NBTTagList commands = new NBTTagList();
        for (String[] c : registry.snapshot()) {
            StringBuilder b = new StringBuilder(c[0]);
            for (int i = 1; i < c.length; i++) b.append('\n').append(c[i]);
            commands.appendTag(new NBTTagString(b.toString()));
        }
        nbt.setTag("commands", commands);
        NBTTagList history = new NBTTagList();
        for (String h : registry.history()) history.appendTag(new NBTTagString(h));
        nbt.setTag("history", history);
    }
}
