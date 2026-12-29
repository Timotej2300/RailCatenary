package sk.x4yl0n.railcatenary.tram;

import java.util.Random;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.item.ItemStack;
import net.minecraft.util.IIcon;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import sk.x4yl0n.railcatenary.RailCatenary;

/**
 * Elektrickovy semafor: body zvislo = volno, vodorovne = stoj. Meta: bity 0-1 smer, bit 4 volno.
 * Prepina sa planovanym tickom, bez TileEntity.
 */
public class BlockSignal extends Block {

    /** Strana bloku, kam mieri celo pre smer 0 juh, 1 zapad, 2 sever, 3 vychod. */
    private static final int[] FRONT = { 3, 4, 2, 5 };

    @SideOnly(Side.CLIENT)
    private IIcon go, stop;

    public BlockSignal() {
        super(Material.iron);
        setBlockName(RailCatenary.MODID + ".tram_signal");
        setHardness(2.0F);
        setCreativeTab(RailCatenary.TAB);
        setBlockBounds(0.25F, 0.25F, 0.25F, 0.75F, 0.75F, 0.75F);
    }

    @Override
    public void onBlockAdded(World world, int x, int y, int z) {
        if (!world.isRemote) world.scheduleBlockUpdate(x, y, z, this, duration(world.rand));
    }

    @Override
    public void onBlockPlacedBy(World world, int x, int y, int z, EntityLivingBase placer, ItemStack stack) {
        int look = MathHelper.floor_double(placer.rotationYaw * 4.0F / 360.0F + 0.5D) & 3;
        world.setBlockMetadataWithNotify(x, y, z, (look + 2) & 3, 3);
    }

    @Override
    public void updateTick(World world, int x, int y, int z, Random random) {
        if (world.isRemote) return;
        world.setBlockMetadataWithNotify(x, y, z, world.getBlockMetadata(x, y, z) ^ 4, 3);
        world.scheduleBlockUpdate(x, y, z, this, duration(random));
    }

    /** 20-30 sekund, kazda piata navest az 40. */
    private static int duration(Random random) {
        int seconds = random.nextInt(5) == 0 ? 31 + random.nextInt(10) : 20 + random.nextInt(11);
        return seconds * 20;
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
    @SideOnly(Side.CLIENT)
    public void registerBlockIcons(IIconRegister register) {
        blockIcon = register.registerIcon(RailCatenary.MODID + ":signal_side");
        go = register.registerIcon(RailCatenary.MODID + ":signal_go");
        stop = register.registerIcon(RailCatenary.MODID + ":signal_stop");
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIcon(int side, int meta) {
        if (side != FRONT[meta & 3]) return blockIcon;
        return (meta & 4) != 0 ? go : stop;
    }
}
