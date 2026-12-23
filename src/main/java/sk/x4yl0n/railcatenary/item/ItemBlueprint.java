package sk.x4yl0n.railcatenary.item;

import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;

import sk.x4yl0n.railcatenary.RailCatenary;
import sk.x4yl0n.railcatenary.core.Blueprint;

/** Shift + pravy klik do vzduchu meni zostavu; klik na vrch bloku stavia (iba kreativ). */
public class ItemBlueprint extends Item {

    private static final String[] NAMES = { "Stožiar s konzolou", "Portál", "Napínací stožiar", "Stožiar s nastaviteľnou konzolou" };

    public ItemBlueprint() {
        setUnlocalizedName(RailCatenary.MODID + ".blueprint");
        setTextureName(RailCatenary.MODID + ":blueprint");
        setMaxStackSize(1);
        setCreativeTab(RailCatenary.TAB);
    }

    @Override
    public ItemStack onItemRightClick(ItemStack stack, World world, EntityPlayer player) {
        if (!world.isRemote && player.isSneaking()) {
            if (!stack.hasTagCompound()) stack.setTagCompound(new NBTTagCompound());
            int next = (stack.getTagCompound().getInteger("type") + 1) % NAMES.length;
            stack.getTagCompound().setInteger("type", next);
            player.addChatMessage(new ChatComponentText("Zostava: " + NAMES[next]));
        }
        return stack;
    }

    @Override
    public boolean onItemUse(ItemStack stack, EntityPlayer player, World world, int x, int y, int z, int side,
        float hitX, float hitY, float hitZ) {
        if (side != 1 || player.isSneaking()) return false;
        if (world.isRemote) return true;
        if (!player.capabilities.isCreativeMode) {
            player.addChatMessage(new ChatComponentText("Blueprint funguje iba v kreatívnom režime."));
            return true;
        }
        int index = stack.hasTagCompound() ? stack.getTagCompound().getInteger("type") : 0;
        Blueprint.Type type = Blueprint.Type.values()[Math.abs(index) % NAMES.length];
        int dir = MathHelper.floor_double(player.rotationYaw * 4.0F / 360.0F + 0.5D) & 3;
        List<Blueprint.Piece> pieces = Blueprint.layout(type, dir);
        for (Blueprint.Piece p : pieces) {
            int px = x + p.x, py = y + 1 + p.y, pz = z + p.z;
            if (py > 255 || !world.getBlock(px, py, pz).isReplaceable(world, px, py, pz)
                || !player.canPlayerEdit(px, py, pz, 1, stack)) {
                player.addChatMessage(new ChatComponentText("Na stavbu tu nie je voľné miesto."));
                return true;
            }
        }
        for (Blueprint.Piece p : pieces) {
            world.setBlock(x + p.x, y + 1 + p.y, z + p.z, block(p.part), p.meta, 3);
        }
        return true;
    }

    public static Block block(Blueprint.Part part) {
        switch (part) {
            case MAST:
                return RailCatenary.mastSteel;
            case BEAM:
                return RailCatenary.cantilever;
            case CONNECTOR:
                return RailCatenary.connector;
            case ARM:
                return RailCatenary.arm;
            default:
                return RailCatenary.tensioner;
        }
    }
}
