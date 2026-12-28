package sk.x4yl0n.railcatenary.power;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ChatComponentText;
import net.minecraft.world.World;

import sk.x4yl0n.railcatenary.RailCatenary;
import sk.x4yl0n.railcatenary.block.BlockCatenary;
import sk.x4yl0n.railcatenary.core.Faults;
import sk.x4yl0n.railcatenary.net.RcNetwork;
import sk.x4yl0n.railcatenary.world.WireSavedData;

/** Zvesi pretrhnuty drot z jedneho konca; po oboch koncoch sa natiahne novy Wire Toolom. */
public class ItemRepairTool extends Item {

    public ItemRepairTool() {
        setUnlocalizedName(RailCatenary.MODID + ".repair_tool");
        setTextureName(RailCatenary.MODID + ":repair_tool");
        setMaxStackSize(1);
        setCreativeTab(RailCatenary.TAB);
    }

    @Override
    public boolean onItemUse(ItemStack stack, EntityPlayer player, World world, int x, int y, int z, int side,
        float hitX, float hitY, float hitZ) {
        if (!(world.getBlock(x, y, z) instanceof BlockCatenary)) return false;
        if (world.isRemote) return true;
        if (!player.canPlayerEdit(x, y, z, side, stack)) return true;
        WireSavedData data = WireSavedData.get(world);
        int n = Faults.repair(data.network, x, y, z);
        if (n > 0) {
            data.markDirty();
            RcNetwork.syncDimension(world);
        }
        player.addChatMessage(new ChatComponentText(
            n > 0 ? "Zvesené konce: " + n + ". Po oboch stranách natiahni nový drôt." : "Tu nie je pretrhnutý drôt."));
        return true;
    }
}
