package sk.x4yl0n.railcatenary.arm;

import net.minecraft.block.Block;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;

import sk.x4yl0n.railcatenary.RailCatenary;
import sk.x4yl0n.railcatenary.core.ArmSettings;

/** Pravy klik do vzduchu otvori nastavenia, ktore sa pouziju pri polozeni. */
public class ItemBlockArm extends ItemBlock {

    public ItemBlockArm(Block block) {
        super(block);
    }

    @Override
    public ItemStack onItemRightClick(ItemStack stack, World world, EntityPlayer player) {
        if (world.isRemote) RailCatenary.proxy.openArm(0, -1, 0);
        return stack;
    }

    @Override
    public boolean onItemUse(ItemStack stack, EntityPlayer player, World world, int x, int y, int z, int side,
        float hitX, float hitY, float hitZ) {
        TileEntity tile = world.getBlock(x, y, z) == RailCatenary.arm ? world.getTileEntity(x, y, z) : null;
        if (!(tile instanceof TileArm) || ((TileArm) tile).second != null) {
            return super.onItemUse(stack, player, world, x, y, z, side, hitX, hitY, hitZ);
        }
        if (!world.isRemote && player.canPlayerEdit(x, y, z, side, stack)) {
            TileArm arm = (TileArm) tile;
            int[] added = read(stack);
            // rovnake ramena by sa prekryvali
            if (added[ArmSettings.LENGTH] == arm.settings[ArmSettings.LENGTH]) {
                added[ArmSettings.LENGTH] += added[ArmSettings.LENGTH] > 30 ? -15 : 15;
            }
            arm.second = ArmSettings.clean(added);
            arm.markDirty();
            world.markBlockForUpdate(x, y, z);
            if (!player.capabilities.isCreativeMode) stack.stackSize--;
        }
        return true;
    }

    public static int[] read(ItemStack stack) {
        if (stack == null || !stack.hasTagCompound()) return ArmSettings.defaults();
        NBTTagCompound tag = stack.getTagCompound();
        if (tag.hasKey("arm")) return ArmSettings.clean(tag.getIntArray("arm"));
        return tag.hasKey("cfg") ? ArmSettings.upgrade(tag.getIntArray("cfg")) : ArmSettings.defaults();
    }

    public static void write(ItemStack stack, int[] settings) {
        if (!stack.hasTagCompound()) stack.setTagCompound(new NBTTagCompound());
        stack.getTagCompound().setIntArray("arm", ArmSettings.clean(settings));
    }
}
