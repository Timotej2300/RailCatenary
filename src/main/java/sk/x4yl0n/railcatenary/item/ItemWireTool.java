package sk.x4yl0n.railcatenary.item;

import net.minecraft.block.Block;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ChatComponentText;
import net.minecraft.world.World;

import sk.x4yl0n.railcatenary.RailCatenary;
import sk.x4yl0n.railcatenary.block.BlockCatenary;
import sk.x4yl0n.railcatenary.core.Faults;
import sk.x4yl0n.railcatenary.core.Links;
import sk.x4yl0n.railcatenary.core.Wire;
import sk.x4yl0n.railcatenary.core.WireNetwork;
import sk.x4yl0n.railcatenary.core.WireType;
import sk.x4yl0n.railcatenary.net.RcNetwork;
import sk.x4yl0n.railcatenary.world.WireSavedData;

/** Shift + pravy klik do vzduchu meni typ; dva kliky na konektory vytvoria vodic. */
public class ItemWireTool extends Item {

    public ItemWireTool() {
        setUnlocalizedName(RailCatenary.MODID + ".wire_tool");
        setTextureName(RailCatenary.MODID + ":wire_tool");
        setMaxStackSize(1);
        setCreativeTab(RailCatenary.TAB);
    }

    @Override
    public ItemStack onItemRightClick(ItemStack stack, World world, EntityPlayer player) {
        if (world.isRemote) RailCatenary.proxy.openTool();
        return stack;
    }

    @Override
    public boolean onItemUse(ItemStack stack, EntityPlayer player, World world, int x, int y, int z, int side,
        float hitX, float hitY, float hitZ) {
        if (!isConnector(world.getBlock(x, y, z))) return false;
        if (world.isRemote) return true;
        if (!player.canPlayerEdit(x, y, z, side, stack)) return true;

        if (player.isSneaking()) {
            WireSavedData data = WireSavedData.get(world);
            int removed = data.network.removeAt(x, y, z);
            if (removed > 0) {
                data.markDirty();
                RcNetwork.syncDimension(world);
            }
            say(player, "Odstránené spojenia: " + removed);
            return true;
        }
        NBTTagCompound tag = tag(stack);
        int[] s = tag.getIntArray("start"); // x, y, z, dimenzia, rameno
        if (s.length != 5 || s[3] != world.provider.dimensionId
            || world.blockExists(s[0], s[1], s[2]) && !isConnector(world.getBlock(s[0], s[1], s[2]))) {
            tag.setIntArray("start", new int[] { x, y, z, world.provider.dimensionId, tag.getInteger("arm") });
            say(player, "Zaciatok: " + x + " " + y + " " + z);
            return true;
        }
        // nenacitany zaciatok sa neoveri: vzdialenost aj tak obmedzuje dlzka vodica
        WireType type = Links.resolve(end(world, s[0], s[1], s[2]), end(world, x, y, z),
            WireType.byIndex(tag.getInteger("type")));
        if (type == null) {
            say(player, "Tieto dva body sa nedajú spojiť.");
            return true;
        }
        WireSavedData data = WireSavedData.get(world);
        Wire wire = new Wire(s[0], s[1], s[2], x, y, z, type,
            tag.hasKey("sag") && type != WireType.TENSION ? tag.getDouble("sag") : -1, tag.hasKey("color") ? tag.getInteger("color") : -1,
            tag.hasKey("width") ? tag.getFloat("width") : -1)
            .arms(end(world, s[0], s[1], s[2]) == Links.End.ARM ? s[4] : 0,
                end(world, x, y, z) == Links.End.ARM ? tag.getInteger("arm") : 0);
        wire.live = tag.getBoolean("live") && Faults.trolley(type);
        WireNetwork.Result result = data.network.add(wire);
        if (result == WireNetwork.Result.OK) {
            data.markDirty();
            tag.removeTag("start");
            RcNetwork.syncDimension(world);
            say(player, "Vodic vytvoreny (" + type.label + ")");
        } else {
            say(player, "Nedá sa spojiť: " + result + " (max. " + type.maxLength + " blokov)");
        }
        return true;
    }

    private static Links.End end(World world, int x, int y, int z) {
        Block block = world.getBlock(x, y, z);
        if (block == RailCatenary.arm) return Links.End.ARM;
        if (block == RailCatenary.cabinet) return Links.End.CABINET;
        return block == RailCatenary.tensioner ? Links.End.TENSIONER : Links.End.INSULATOR;
    }

    private static boolean isConnector(Block block) {
        return block instanceof BlockCatenary && ((BlockCatenary) block).isConnector;
    }

    private static NBTTagCompound tag(ItemStack stack) {
        if (!stack.hasTagCompound()) stack.setTagCompound(new NBTTagCompound());
        return stack.getTagCompound();
    }

    private static void say(EntityPlayer player, String text) {
        player.addChatMessage(new ChatComponentText(text));
    }
}
