package sk.x4yl0n.railcatenary.world;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.world.World;
import net.minecraft.world.WorldSavedData;

import sk.x4yl0n.railcatenary.core.Wire;
import sk.x4yl0n.railcatenary.core.WireNetwork;
import sk.x4yl0n.railcatenary.core.WireType;

/** Vodice sa ukladaju pre celu dimenziu, preto prechadzaju cez hranice chunkov. */
public class WireSavedData extends WorldSavedData {

    private static final String KEY = "railcatenary_wires";

    public final WireNetwork network = new WireNetwork();

    public WireSavedData(String key) {
        super(key);
    }

    public static WireSavedData get(World world) {
        WireSavedData data = (WireSavedData) world.perWorldStorage.loadData(WireSavedData.class, KEY);
        if (data == null) {
            data = new WireSavedData(KEY);
            world.perWorldStorage.setData(KEY, data);
        }
        return data;
    }

    @Override
    public void readFromNBT(NBTTagCompound nbt) {
        network.clear();
        NBTTagList list = nbt.getTagList("wires", 10);
        for (int i = 0; i < list.tagCount(); i++) {
            NBTTagCompound t = list.getCompoundTagAt(i);
            int[] p = t.getIntArray("p");
            boolean old = !t.hasKey("v"); // vodice pred 0.0.13 dostanu novu ciernu a hrubku
            if (p.length == 6) {
                Wire w = new Wire(p[0], p[1], p[2], p[3], p[4], p[5], WireType.byIndex(t.getByte("t")),
                    t.hasKey("s") ? t.getDouble("s") : -1, !old && t.hasKey("c") ? t.getInteger("c") : -1,
                    !old && t.hasKey("w") ? t.getFloat("w") : -1).arms(t.getByte("a1"), t.getByte("a2"));
                w.live = t.getBoolean("live");
                w.broken = t.getByte("br");
                network.add(w);
            }
        }
    }

    @Override
    public void writeToNBT(NBTTagCompound nbt) {
        NBTTagList list = new NBTTagList();
        for (Wire w : network.all()) {
            NBTTagCompound t = new NBTTagCompound();
            t.setIntArray("p", new int[] { w.x1, w.y1, w.z1, w.x2, w.y2, w.z2 });
            t.setByte("t", (byte) w.type.ordinal());
            t.setByte("v", (byte) 2);
            t.setBoolean("live", w.live);
            t.setByte("br", (byte) w.broken);
            t.setByte("a1", (byte) w.arm1);
            t.setByte("a2", (byte) w.arm2);
            t.setDouble("s", w.sag);
            t.setInteger("c", w.color);
            t.setFloat("w", w.width);
            list.appendTag(t);
        }
        nbt.setTag("wires", list);
    }
}
