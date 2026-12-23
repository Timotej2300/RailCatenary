package sk.x4yl0n.railcatenary.block;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.world.World;

import sk.x4yl0n.railcatenary.RailCatenary;
import sk.x4yl0n.railcatenary.net.RcNetwork;
import sk.x4yl0n.railcatenary.world.WireSavedData;

/** Staticky stlp alebo izolator: bez TileEntity a bez tickovania. */
public class BlockCatenary extends Block {

    public final String id;
    public final boolean isConnector;

    public BlockCatenary(String id, float halfWidth, boolean isConnector) {
        super(Material.iron);
        this.id = id;
        this.isConnector = isConnector;
        setBlockName(RailCatenary.MODID + "." + id);
        setBlockTextureName(RailCatenary.MODID + ":" + (id.equals("tensioner") ? "mast_steel" : id));
        setHardness(2.0F);
        setCreativeTab(RailCatenary.TAB);
        float lo = 0.5F - halfWidth, hi = 0.5F + halfWidth;
        setBlockBounds(lo, isConnector ? lo : 0F, lo, hi, isConnector ? hi : 1F, hi);
    }

    /** Nastavi klientsky proxy. */
    public static int renderId;

    @Override
    public int getRenderType() {
        return renderId;
    }

    @Override
    public boolean isOpaqueCube() {
        return false;
    }

    @Override
    public boolean renderAsNormalBlock() {
        return false;
    }

    @Override
    public void breakBlock(World world, int x, int y, int z, Block block, int meta) {
        if (!world.isRemote && isConnector) {
            WireSavedData data = WireSavedData.get(world);
            if (data.network.removeAt(x, y, z) > 0) {
                data.markDirty();
                RcNetwork.syncDimension(world);
            }
        }
        super.breakBlock(world, x, y, z, block, meta);
    }
}
