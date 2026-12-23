package sk.x4yl0n.railcatenary.block;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.item.ItemStack;
import net.minecraft.util.MathHelper;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;

import sk.x4yl0n.railcatenary.RailCatenary;

/** Vodorovne rameno konzoly alebo portalu; meta 0 = os X, 1 = os Z. */
public class BlockCantilever extends Block {

    public BlockCantilever() {
        super(Material.iron);
        setBlockName(RailCatenary.MODID + ".cantilever");
        setBlockTextureName(RailCatenary.MODID + ":mast_steel");
        setHardness(2.0F);
        setCreativeTab(RailCatenary.TAB);
    }

    @Override
    public void setBlockBoundsBasedOnState(IBlockAccess world, int x, int y, int z) {
        if (world.getBlockMetadata(x, y, z) == 0) setBlockBounds(0F, 0.4F, 0.4F, 1F, 0.6F, 0.6F);
        else setBlockBounds(0.4F, 0.4F, 0F, 0.6F, 0.6F, 1F);
    }

    @Override
    public void onBlockPlacedBy(World world, int x, int y, int z, EntityLivingBase placer, ItemStack stack) {
        int facing = MathHelper.floor_double(placer.rotationYaw * 4.0F / 360.0F + 0.5D) & 3;
        world.setBlockMetadataWithNotify(x, y, z, (facing & 1) == 1 ? 0 : 1, 2);
    }

    @Override
    public void setBlockBoundsForItemRender() {
        setBlockBounds(0F, 0.4F, 0.4F, 1F, 0.6F, 0.6F);
    }

    @Override
    public boolean isOpaqueCube() {
        return false;
    }

    @Override
    public boolean renderAsNormalBlock() {
        return false;
    }
}
