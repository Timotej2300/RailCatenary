package sk.x4yl0n.railcatenary.arm;

import net.minecraft.block.Block;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;

import sk.x4yl0n.railcatenary.RailCatenary;
import sk.x4yl0n.railcatenary.block.BlockCatenary;

/** Konzola: umiestni sa na bok stoziara; meta = smer ramena (0 juh, 1 zapad, 2 sever, 3 vychod). */
public class BlockArm extends BlockCatenary {

    public BlockArm() {
        super("arm", 0.2F, true);
    }

    @Override
    public boolean hasTileEntity(int meta) {
        return true;
    }

    @Override
    public TileEntity createTileEntity(World world, int meta) {
        return new TileArm();
    }

    @Override
    public int getRenderType() {
        return -1;
    }

    @Override
    public void onBlockPlacedBy(World world, int x, int y, int z, EntityLivingBase placer, ItemStack stack) {
        int dir = MathHelper.floor_double(placer.rotationYaw * 4.0F / 360.0F + 0.5D) & 3;
        // ak je za chrbtom konzoly stoziar na niektorej strane, rameno mieri od neho
        int[][] behind = { { 0, -1 }, { 1, 0 }, { 0, 1 }, { -1, 0 } };
        for (int i = 0; i < 4; i++) {
            Block other = world.getBlock(x + behind[i][0], y, z + behind[i][1]);
            if (other instanceof BlockCatenary && !((BlockCatenary) other).isConnector) {
                dir = i;
                break;
            }
        }
        world.setBlockMetadataWithNotify(x, y, z, dir, 2);
        TileEntity tile = world.getTileEntity(x, y, z);
        if (tile instanceof TileArm) {
            ((TileArm) tile).settings = ItemBlockArm.read(stack);
            tile.markDirty();
            world.markBlockForUpdate(x, y, z);
        }
    }

    @Override
    public boolean onBlockActivated(World world, int x, int y, int z, EntityPlayer player, int side, float hitX,
        float hitY, float hitZ) {
        ItemStack held = player.getHeldItem();
        if (held != null && (held.getItem() == RailCatenary.wireTool || held.getItem() == RailCatenary.repairTool
            || held.getItem() instanceof ItemBlockArm)) {
            return false;
        }
        if (world.isRemote) RailCatenary.proxy.openArm(x, y, z);
        return true;
    }
}
