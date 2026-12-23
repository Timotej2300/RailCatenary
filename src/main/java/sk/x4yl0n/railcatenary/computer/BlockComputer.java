package sk.x4yl0n.railcatenary.computer;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.world.World;

import sk.x4yl0n.railcatenary.RailCatenary;

public class BlockComputer extends Block {

    public BlockComputer() {
        super(Material.iron);
        setBlockName(RailCatenary.MODID + ".computer");
        setBlockTextureName(RailCatenary.MODID + ":rccs_console");
        setHardness(2.0F);
        setCreativeTab(RailCatenary.TAB);
    }

    @Override
    public boolean onBlockActivated(World world, int x, int y, int z, EntityPlayer player, int side, float hitX,
        float hitY, float hitZ) {
        // bonder ma prednost pred otvorenim obrazovky
        if (player.getHeldItem() != null && player.getHeldItem().getItem() == RailCatenary.linker) return false;
        if (world.isRemote) RailCatenary.proxy.openComputer(x, y, z);
        return true;
    }
}
