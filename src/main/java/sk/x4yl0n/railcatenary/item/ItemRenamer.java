package sk.x4yl0n.railcatenary.item;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ChatComponentText;
import net.minecraft.world.World;

import sk.x4yl0n.railcatenary.RailCatenary;
import sk.x4yl0n.railcatenary.board.BlockBoard;
import sk.x4yl0n.railcatenary.board.BoardData;
import sk.x4yl0n.railcatenary.board.TileBoard;
import sk.x4yl0n.railcatenary.core.StationSystem;
import sk.x4yl0n.railcatenary.station.StationData;

/** Premenuj v nakove na Nast1 alebo Kol1 a klikni na tabulu. */
public class ItemRenamer extends Item {

    public ItemRenamer() {
        setUnlocalizedName(RailCatenary.MODID + ".renamer");
        setTextureName(RailCatenary.MODID + ":renamer");
        setMaxStackSize(1);
        setCreativeTab(RailCatenary.TAB);
    }

    @Override
    public boolean onItemUse(ItemStack stack, EntityPlayer player, World world, int x, int y, int z, int side,
        float hitX, float hitY, float hitZ) {
        if (!(world.getBlock(x, y, z) instanceof BlockBoard)) return false;
        if (world.isRemote) return true;
        if (!player.canPlayerEdit(x, y, z, side, stack)) return true;
        String label = StationSystem.label(stack.getDisplayName());
        if (label == null) {
            say(player, "Premenuj v nákove na Nast1 až Nast30 alebo Kol1 až Kol60.");
            return true;
        }
        int count = 0;
        for (TileBoard tile : ItemLinker.connected(world, x, y, z)) {
            tile.label = label;
            tile.markDirty();
            world.markBlockForUpdate(x, y, z);
            if (tile.station.startsWith("~")) {
                StationData data = StationData.get(world);
                data.system(tile.station).addLabel(label);
                data.markDirty();
            }
            world.markBlockForUpdate(tile.xCoord, tile.yCoord, tile.zCoord);
            count++;
        }
        BoardData.get(world).markDirty();
        say(player, "Tabuľa (" + count + " bl.) = " + stack.getDisplayName());
        return true;
    }

    private static void say(EntityPlayer player, String text) {
        player.addChatMessage(new ChatComponentText(text));
    }
}
