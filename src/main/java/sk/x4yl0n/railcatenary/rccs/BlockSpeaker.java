package sk.x4yl0n.railcatenary.rccs;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;

import sk.x4yl0n.railcatenary.RailCatenary;

public class BlockSpeaker extends Block {

    public BlockSpeaker() {
        super(Material.iron);
        setBlockName(RailCatenary.MODID + ".speaker");
        setBlockTextureName(RailCatenary.MODID + ":speaker");
        setHardness(2.0F);
        setCreativeTab(RailCatenary.TAB);
        setBlockBounds(0.2F, 0.2F, 0.2F, 0.8F, 0.8F, 0.8F);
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
