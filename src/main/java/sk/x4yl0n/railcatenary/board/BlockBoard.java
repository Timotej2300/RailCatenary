package sk.x4yl0n.railcatenary.board;

import net.minecraft.block.BlockContainer;
import net.minecraft.block.material.Material;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;

import sk.x4yl0n.railcatenary.RailCatenary;

/** Tabula; meta = smer, kam mieri predna strana (0 juh, 1 zapad, 2 sever, 3 vychod). */
public class BlockBoard extends BlockContainer {

    public final int rows;
    public final boolean doubleSided;
    public final float panelWidth;

    public BlockBoard(String id, int rows, boolean doubleSided, float panelWidth) {
        super(Material.iron);
        this.rows = rows;
        this.doubleSided = doubleSided;
        this.panelWidth = panelWidth;
        setBlockName(RailCatenary.MODID + "." + id);
        setBlockTextureName(RailCatenary.MODID + ":mast_steel");
        setHardness(2.0F);
        setCreativeTab(RailCatenary.TAB);
        setBlockBounds(0.4F, 0.4F, 0.4F, 0.6F, 1F, 0.6F);
    }

    @Override
    public TileEntity createNewTileEntity(World world, int meta) {
        return new TileBoard();
    }

    @Override
    public void onBlockPlacedBy(World world, int x, int y, int z, EntityLivingBase placer, ItemStack stack) {
        int look = MathHelper.floor_double(placer.rotationYaw * 4.0F / 360.0F + 0.5D) & 3;
        world.setBlockMetadataWithNotify(x, y, z, (look + 2) & 3, 2);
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
