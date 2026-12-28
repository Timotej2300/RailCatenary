package sk.x4yl0n.railcatenary.power;

import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.IIcon;
import net.minecraft.world.World;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import sk.x4yl0n.railcatenary.RailCatenary;
import sk.x4yl0n.railcatenary.block.BlockCatenary;

/** Elektroskrina: pripaja sa Wire Toolom na konzolu; poistky zapne technik. */
public class BlockCabinet extends BlockCatenary {

    @SideOnly(Side.CLIENT)
    private IIcon off;

    public BlockCabinet() {
        super("cabinet", 0.4F, true);
        setBlockBounds(0.1F, 0F, 0.2F, 0.9F, 1F, 0.8F);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerBlockIcons(IIconRegister register) {
        super.registerBlockIcons(register);
        off = register.registerIcon(RailCatenary.MODID + ":cabinet_off");
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIcon(int side, int meta) {
        return meta == 1 ? off : super.getIcon(side, meta);
    }

    @Override
    public boolean onBlockActivated(World world, int x, int y, int z, EntityPlayer player, int side, float hitX,
        float hitY, float hitZ) {
        if (player.getHeldItem() != null && player.getHeldItem().getItem() == RailCatenary.wireTool) return false;
        if (world.isRemote) return true;
        String text;
        if (world.getBlockMetadata(x, y, z) != 1) text = "Poistky sú zapnuté.";
        else if (player.getHeldItem() == null || player.getHeldItem().getItem() != RailCatenary.repairTool) {
            text = "Poistky sú vypnuté. Zapne ich technik s opravárenským nástrojom.";
        } else if (LineFaults.stillBroken(world, x, y, z)) {
            text = "V úseku je stále pretrhnuté vedenie.";
        } else {
            world.setBlockMetadataWithNotify(x, y, z, 0, 3);
            text = "Poistky zapnuté.";
        }
        player.addChatMessage(new ChatComponentText(text));
        return true;
    }
}
