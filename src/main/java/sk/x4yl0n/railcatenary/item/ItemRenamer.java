package sk.x4yl0n.railcatenary.item;

import java.util.List;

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
import sk.x4yl0n.railcatenary.core.TramSystem;
import sk.x4yl0n.railcatenary.tram.TramData;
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
        if (((BlockBoard) world.getBlock(x, y, z)).tram) {
            tram(stack, player, world, x, y, z);
            return true;
        }
        String label = StationSystem.label(stack.getDisplayName());
        if (label == null) {
            say(player, "Premenuj v nákove na Nast1 až Nast30 alebo Kol0 až Kol60 (aj Kol3V).");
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

    /** Meno v tvare Hlavni-Nadrazi.1.A; tabula uz musi byt prepojena bonderom. */
    private void tram(ItemStack stack, EntityPlayer player, World world, int x, int y, int z) {
        String[] name = TramSystem.parseName(stack.getDisplayName());
        if (name == null) {
            say(player, "Premenuj v nákove na Meno-Stanice.linka.nástupište, napr. Hlavní-Nádraží.1.A");
            return;
        }
        List<TileBoard> tiles = ItemLinker.connected(world, x, y, z);
        String id = "";
        for (TileBoard tile : tiles) if (tile.station.startsWith("!")) id = tile.station;
        if (id.length() == 0) {
            say(player, "Najprv tabuľu prepoj bonderom s električkovým počítačom.");
            return;
        }
        TramData data = TramData.get(world);
        String code = data.system(id).register(name[0], name[1], name[2], data.codesExcept(id));
        if (code.startsWith("Chyba")) {
            say(player, code);
            return;
        }
        data.markDirty();
        for (TileBoard tile : tiles) {
            tile.station = id;
            tile.label = name[0] + "|" + name[2];
            tile.markDirty();
        }
        BoardData.get(world).changed(world, id);
        say(player, name[0] + " " + name[2] + ", linka " + name[1] + ": kód zastávky " + code);
    }

    private static void say(EntityPlayer player, String text) {
        player.addChatMessage(new ChatComponentText(text));
    }
}
