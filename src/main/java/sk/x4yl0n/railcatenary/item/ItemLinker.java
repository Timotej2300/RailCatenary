package sk.x4yl0n.railcatenary.item;

import java.util.HashSet;
import java.util.LinkedList;
import java.util.Set;

import net.minecraft.block.Block;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ChatComponentText;
import net.minecraft.world.World;

import sk.x4yl0n.railcatenary.RailCatenary;
import sk.x4yl0n.railcatenary.board.BlockBoard;
import sk.x4yl0n.railcatenary.board.BoardData;
import sk.x4yl0n.railcatenary.board.TileBoard;
import sk.x4yl0n.railcatenary.computer.ComputerActions;

/** Bonder: klik na pocitac, potom na tabulu. Sparuje cely spojeny displej. */
public class ItemLinker extends Item {

    private static final int[][] SIDES = { { 1, 0, 0 }, { -1, 0, 0 }, { 0, 1, 0 }, { 0, -1, 0 }, { 0, 0, 1 },
        { 0, 0, -1 } };

    public ItemLinker() {
        setUnlocalizedName(RailCatenary.MODID + ".linker");
        setTextureName(RailCatenary.MODID + ":linker");
        setMaxStackSize(1);
        setCreativeTab(RailCatenary.TAB);
    }

    @Override
    public boolean onItemUse(ItemStack stack, EntityPlayer player, World world, int x, int y, int z, int side,
        float hitX, float hitY, float hitZ) {
        Block block = world.getBlock(x, y, z);
        if (block != RailCatenary.computer && !(block instanceof BlockBoard)) return false;
        if (world.isRemote) return true;
        if (!player.canPlayerEdit(x, y, z, side, stack)) return true;
        if (!stack.hasTagCompound()) stack.setTagCompound(new NBTTagCompound());
        NBTTagCompound tag = stack.getTagCompound();
        if (block == RailCatenary.computer) {
            tag.setString("screen", ComputerActions.screenId(x, y, z));
            tag.setInteger("dim", world.provider.dimensionId);
            say(player, "Počítač vybraný. Teraz klikni na tabuľu.");
            return true;
        }
        if (!tag.hasKey("screen") || tag.getInteger("dim") != world.provider.dimensionId) {
            say(player, "Najprv klikni bonderom na počítač.");
            return true;
        }
        int count = link(world, block, x, y, z, tag.getString("screen"));
        BoardData.get(world).changed(world, tag.getString("screen"));
        say(player, "Spárované bloky: " + count + ". V počítači použi rc.train(...)");
        return true;
    }

    private static int link(World world, Block block, int x, int y, int z, String screen) {
        int meta = world.getBlockMetadata(x, y, z), count = 0;
        Set<String> seen = new HashSet<String>();
        LinkedList<int[]> queue = new LinkedList<int[]>();
        queue.add(new int[] { x, y, z });
        while (!queue.isEmpty() && count < 64) {
            int[] p = queue.removeFirst();
            if (!seen.add(p[0] + "," + p[1] + "," + p[2]) || !world.blockExists(p[0], p[1], p[2])
                || world.getBlock(p[0], p[1], p[2]) != block || world.getBlockMetadata(p[0], p[1], p[2]) != meta) {
                continue;
            }
            TileEntity tile = world.getTileEntity(p[0], p[1], p[2]);
            if (tile instanceof TileBoard) {
                ((TileBoard) tile).station = screen;
                tile.markDirty();
                world.markBlockForUpdate(p[0], p[1], p[2]);
                count++;
            }
            for (int[] s : SIDES) queue.add(new int[] { p[0] + s[0], p[1] + s[1], p[2] + s[2] });
        }
        return count;
    }

    private static void say(EntityPlayer player, String text) {
        player.addChatMessage(new ChatComponentText(text));
    }
}
