package sk.x4yl0n.railcatenary.item;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedList;
import java.util.List;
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
import sk.x4yl0n.railcatenary.station.StationData;
import sk.x4yl0n.railcatenary.tram.TramData;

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
        if (block != RailCatenary.computer && block != RailCatenary.stationPc && block != RailCatenary.monitor && block != RailCatenary.tramPc
            && !(block instanceof BlockBoard)) return false;
        if (world.isRemote) return true;
        if (!player.canPlayerEdit(x, y, z, side, stack)) return true;
        if (!stack.hasTagCompound()) stack.setTagCompound(new NBTTagCompound());
        NBTTagCompound tag = stack.getTagCompound();
        if (block == RailCatenary.stationPc) {
            tag.setString("screen", StationData.id(x, y, z));
            tag.setInteger("dim", world.provider.dimensionId);
            say(player, "Počítač vybraný. Klikni na monitor alebo tabuľu.");
            return true;
        }
        if (block == RailCatenary.tramPc) {
            tag.setString("screen", TramData.id(x, y, z));
            tag.setInteger("dim", world.provider.dimensionId);
            say(player, "Električkový počítač vybraný. Klikni na monitor alebo tabuľu.");
            return true;
        }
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
        String screen = tag.getString("screen");
        if (block == RailCatenary.monitor) {
            if (!screen.startsWith("~") && !screen.startsWith("!")) {
                say(player, "Monitor patrí k dispečerskému počítaču.");
                return true;
            }
            StationData data = StationData.get(world);
            data.monitors.put(x + "," + y + "," + z, screen);
            data.markDirty();
            say(player, "Monitor prepojený.");
            return true;
        }
        if (((BlockBoard) block).tram != screen.startsWith("!")) {
            say(player, "Električkové tabule patria k električkovému počítaču, ostatné k vlakovému.");
            return true;
        }
        int count = 0;
        for (TileBoard tile : connected(world, x, y, z)) {
            tile.station = screen;
            tile.markDirty();
            if (screen.startsWith("~") && tile.label.length() > 0) {
                StationData data = StationData.get(world);
                data.system(screen).addLabel(tile.label);
                data.markDirty();
            }
            world.markBlockForUpdate(tile.xCoord, tile.yCoord, tile.zCoord);
            count++;
        }
        BoardData.get(world).changed(world, screen);
        say(player, "Spárované bloky: " + count);
        return true;
    }

    /** Vsetky susedne tabule rovnakeho typu a smeru, najviac 64. */
    static List<TileBoard> connected(World world, int x, int y, int z) {
        Block block = world.getBlock(x, y, z);
        int meta = world.getBlockMetadata(x, y, z);
        List<TileBoard> out = new ArrayList<TileBoard>();
        Set<String> seen = new HashSet<String>();
        LinkedList<int[]> queue = new LinkedList<int[]>();
        queue.add(new int[] { x, y, z });
        while (!queue.isEmpty() && out.size() < 64) {
            int[] p = queue.removeFirst();
            if (!seen.add(p[0] + "," + p[1] + "," + p[2]) || !world.blockExists(p[0], p[1], p[2])
                || world.getBlock(p[0], p[1], p[2]) != block || world.getBlockMetadata(p[0], p[1], p[2]) != meta) {
                continue;
            }
            TileEntity tile = world.getTileEntity(p[0], p[1], p[2]);
            if (tile instanceof TileBoard) out.add((TileBoard) tile);
            for (int[] s : SIDES) queue.add(new int[] { p[0] + s[0], p[1] + s[1], p[2] + s[2] });
        }
        return out;
    }

    private static void say(EntityPlayer player, String text) {
        player.addChatMessage(new ChatComponentText(text));
    }
}
