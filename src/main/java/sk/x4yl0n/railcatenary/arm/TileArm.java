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

    @Override
    public boolean canUpdate() {
        return false;
    }

    @Override
    public void readFromNBT(NBTTagCompound nbt) {
        super.readFromNBT(nbt);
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
