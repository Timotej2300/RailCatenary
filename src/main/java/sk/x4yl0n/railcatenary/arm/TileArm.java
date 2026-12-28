package sk.x4yl0n.railcatenary.arm;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.Packet;
import net.minecraft.network.play.server.S35PacketUpdateTileEntity;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.AxisAlignedBB;

import sk.x4yl0n.railcatenary.core.ArmSettings;

public class TileArm extends TileEntity {

    public int[] settings = ArmSettings.defaults();
    /** Druha konzola v tom istom bloku, inak null. */
    public int[] second;

    public int[] get(int index) {
        return index == 1 && second != null ? second : settings;
    }

    @Override
    public boolean canUpdate() {
        return false;
    }

    @Override
    public void readFromNBT(NBTTagCompound nbt) {
        super.readFromNBT(nbt);
        second = nbt.hasKey("cfg2") ? ArmSettings.clean(nbt.getIntArray("cfg2")) : null;
        if (nbt.hasKey("cfg")) settings = ArmSettings.clean(nbt.getIntArray("cfg"));
        else if (nbt.hasKey("len")) { // konzoly z verzie 0.0.12
            settings = ArmSettings.clean(new int[] { nbt.getInteger("len"), nbt.getInteger("hei"),
                Math.abs(nbt.getInteger("stg")) });
        }
    }

    @Override
    public void writeToNBT(NBTTagCompound nbt) {
        super.writeToNBT(nbt);
        nbt.setIntArray("cfg", settings);
        if (second != null) nbt.setIntArray("cfg2", second);
    }

    @Override
    public Packet getDescriptionPacket() {
        NBTTagCompound nbt = new NBTTagCompound();
        writeToNBT(nbt);
        return new S35PacketUpdateTileEntity(xCoord, yCoord, zCoord, 0, nbt);
    }

    @Override
    public void onDataPacket(NetworkManager net, S35PacketUpdateTileEntity packet) {
        readFromNBT(packet.func_148857_g());
    }

    @Override
    public AxisAlignedBB getRenderBoundingBox() {
        return AxisAlignedBB.getBoundingBox(xCoord - 14, yCoord - 1, zCoord - 14, xCoord + 15, yCoord + 4, zCoord + 15);
    }
}
