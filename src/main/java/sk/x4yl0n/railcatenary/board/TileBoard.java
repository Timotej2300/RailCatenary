package sk.x4yl0n.railcatenary.board;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.Packet;
import net.minecraft.network.play.server.S35PacketUpdateTileEntity;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.AxisAlignedBB;

/** Netickuje; riadky pridu klientovi v popisnom pakete. */
public class TileBoard extends TileEntity {

    public String station = "";
    /** Iba na klientovi. */
    public List<String> rows = new ArrayList<String>();

    public int background = 0x08224A, text = 0xFFD23F;
    public String title = "";
    /** Cas poslednej zmeny na klientovi, pre animaciu. */
    public long changed;

    @Override
    public boolean canUpdate() {
        return false;
    }

    @Override
    public void readFromNBT(NBTTagCompound nbt) {
        super.readFromNBT(nbt);
        station = nbt.getString("station");
    }

    @Override
    public void writeToNBT(NBTTagCompound nbt) {
        super.writeToNBT(nbt);
        nbt.setString("station", station);
    }

    @Override
    public Packet getDescriptionPacket() {
        NBTTagCompound nbt = new NBTTagCompound();
        nbt.setString("station", station);
        String[] design = BoardData.get(worldObj).timetable.design(station);
        nbt.setInteger("bg", Integer.parseInt(design[0], 16));
        nbt.setInteger("fg", Integer.parseInt(design[1], 16));
        nbt.setString("title", design[2]);
        List<String[]> all = BoardData.get(worldObj).timetable.rows(station);
        int limit = ((BlockBoard) getBlockType()).rows;
        int n = 0;
        for (String[] r : all) {
            if (n == limit) break;
            String line = r[2] + "  " + r[0] + "  " + r[1] + "  " + r[3] + (r[4].length() > 0 ? "  +" + r[4] : "")
                + (r[5].length() > 0 ? "  " + r[5] : "");
            nbt.setString("r" + n++, line);
        }
        return new S35PacketUpdateTileEntity(xCoord, yCoord, zCoord, 0, nbt);
    }

    @Override
    public void onDataPacket(NetworkManager net, S35PacketUpdateTileEntity packet) {
        NBTTagCompound nbt = packet.func_148857_g();
        station = nbt.getString("station");
        List<String> next = new ArrayList<String>();
        for (int i = 0; nbt.hasKey("r" + i); i++) next.add(nbt.getString("r" + i));
        if (!next.equals(rows)) changed = System.currentTimeMillis();
        rows = next;
        background = nbt.getInteger("bg");
        text = nbt.getInteger("fg");
        title = nbt.getString("title");
    }

    @Override
    public AxisAlignedBB getRenderBoundingBox() {
        return AxisAlignedBB.getBoundingBox(xCoord - 2, yCoord - 2, zCoord - 2, xCoord + 3, yCoord + 2, zCoord + 3);
    }
}
