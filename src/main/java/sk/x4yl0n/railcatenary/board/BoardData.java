package sk.x4yl0n.railcatenary.board;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.world.World;
import net.minecraft.world.WorldSavedData;

import sk.x4yl0n.railcatenary.core.Timetable;

public class BoardData extends WorldSavedData {

    private static final String KEY = "railcatenary_boards";
    public Timetable timetable = new Timetable();

    public BoardData(String key) {
        super(key);
    }

    public static BoardData get(World world) {
        BoardData data = (BoardData) world.perWorldStorage.loadData(BoardData.class, KEY);
        if (data == null) {
            data = new BoardData(KEY);
            world.perWorldStorage.setData(KEY, data);
        }
        return data;
    }

    /** Posle zmenu iba nacitanym tabuliam danej stanice. */
    public void changed(World world, String station) {
        markDirty();
        for (Object o : world.loadedTileEntityList) {
            if (o instanceof TileBoard && station.equals(((TileBoard) o).station)) {
                TileBoard t = (TileBoard) o;
                world.markBlockForUpdate(t.xCoord, t.yCoord, t.zCoord);
            }
        }
    }

    @Override
    public void readFromNBT(NBTTagCompound nbt) {
        timetable = new Timetable();
        NBTTagList list = nbt.getTagList("rows", 10);
        for (int i = 0; i < list.tagCount(); i++) {
            NBTTagCompound t = list.getCompoundTagAt(i);
            timetable.set(t.getString("s"), t.getString("0"), t.getString("1"), t.getString("2"), t.getString("3"),
                t.getString("4"), t.getString("5"));
        }
        NBTTagList designs = nbt.getTagList("designs", 10);
        for (int i = 0; i < designs.tagCount(); i++) {
            NBTTagCompound t = designs.getCompoundTagAt(i);
            timetable.design(t.getString("s"), t.getString("b"), t.getString("f"), t.getString("t"));
        }
    }

    @Override
    public void writeToNBT(NBTTagCompound nbt) {
        NBTTagList list = new NBTTagList();
        for (String station : timetable.stations()) {
            for (String[] row : timetable.rows(station)) {
                NBTTagCompound t = new NBTTagCompound();
                t.setString("s", station);
                for (int i = 0; i < row.length; i++) t.setString(String.valueOf(i), row[i]);
                list.appendTag(t);
            }
        }
        nbt.setTag("rows", list);
        NBTTagList designs = new NBTTagList();
        for (String station : timetable.designed()) {
            String[] d = timetable.design(station);
            NBTTagCompound t = new NBTTagCompound();
            t.setString("s", station);
            t.setString("b", d[0]);
            t.setString("f", d[1]);
            t.setString("t", d[2]);
            designs.appendTag(t);
        }
        nbt.setTag("designs", designs);
    }
}
