package sk.x4yl0n.railcatenary.arm;

import net.minecraft.block.Block;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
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

    public static int[] read(ItemStack stack) {
        if (stack == null || !stack.hasTagCompound()) return ArmSettings.defaults();
        return ArmSettings.clean(stack.getTagCompound().getIntArray("cfg"));
    }

    public static void write(ItemStack stack, int[] settings) {
        if (!stack.hasTagCompound()) stack.setTagCompound(new NBTTagCompound());
        stack.getTagCompound().setIntArray("cfg", ArmSettings.clean(settings));
    }
}
