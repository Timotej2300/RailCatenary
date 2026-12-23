package sk.x4yl0n.railcatenary.rccs;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.world.World;

import sk.x4yl0n.railcatenary.RailCatenary;

public class BlockConsole extends Block {

    public BlockConsole() {
        super(Material.iron);
        setBlockName(RailCatenary.MODID + ".rccs_console");
        setBlockTextureName(RailCatenary.MODID + ":rccs_console");
        setHardness(2.0F);
        setCreativeTab(RailCatenary.TAB);
    }

    @Override
    public boolean onBlockActivated(World world, int x, int y, int z, EntityPlayer player, int side, float hitX,
        float hitY, float hitZ) {
        if (world.isRemote) RailCatenary.proxy.openConsole(x, y, z);
        return true;
    }
}
