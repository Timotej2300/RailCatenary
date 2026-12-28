package sk.x4yl0n.railcatenary.station;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.world.World;

import sk.x4yl0n.railcatenary.RailCatenary;
import sk.x4yl0n.railcatenary.net.PacketStation;
import sk.x4yl0n.railcatenary.net.RcNetwork;

/** Dispecersky pocitac (iba zapnut / vypnut) alebo monitor (obsluha). */
public class BlockStation extends Block {

    public final boolean monitor;

    public BlockStation(String id, boolean monitor) {
        super(Material.iron);
        this.monitor = monitor;
        setBlockName(RailCatenary.MODID + "." + id);
        setBlockTextureName(RailCatenary.MODID + ":" + id);
        setHardness(2.0F);
        setCreativeTab(RailCatenary.TAB);
    }

    @Override
    public boolean onBlockActivated(World world, int x, int y, int z, EntityPlayer player, int side, float hitX,
        float hitY, float hitZ) {
        if (player.getHeldItem() != null && player.getHeldItem().getItem() == RailCatenary.linker) return false;
        // server overi prava a posle obsah obrazovky
        if (world.isRemote) RcNetwork.channel.sendToServer(new PacketStation(x, y, z, "open", ""));
        return true;
    }
}
