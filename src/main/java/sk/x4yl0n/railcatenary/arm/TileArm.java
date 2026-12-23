package sk.x4yl0n.railcatenary.arm;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.Packet;
import net.minecraft.network.play.server.S35PacketUpdateTileEntity;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.AxisAlignedBB;

import sk.x4yl0n.railcatenary.core.Arm;

public class TileArm extends TileEntity {

    public int length = 3, height = 3, stagger = 2;
    public boolean holder = true;

    public void set(int newLength, int newHeight, int newStagger, boolean newHolder) {
        length = Arm.clamp(newLength, 1, 6);
        height = Arm.clamp(newHeight, 1, 6);
        stagger = Arm.clamp(newStagger, -5, 5);
        holder = newHolder;
    }

    @Override
    public boolean canUpdate() {
        return false;
    }

    @Override
    public void readFromNBT(NBTTagCompound nbt) {
        super.readFromNBT(nbt);
        if (nbt.hasKey("len")) {
            set(nbt.getInteger("len"), nbt.getInteger("hei"), nbt.getInteger("stg"), nbt.getBoolean("hold"));
        }
    }

    @Override
    public void writeToNBT(NBTTagCompound nbt) {
        super.writeToNBT(nbt);
        nbt.setInteger("len", length);
        nbt.setInteger("hei", height);
        nbt.setInteger("stg", stagger);
        nbt.setBoolean("hold", holder);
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
        return AxisAlignedBB.getBoundingBox(xCoord - 7, yCoord - 1, zCoord - 7, xCoord + 8, yCoord + 4, zCoord + 8);
    }
}
