package sk.x4yl0n.railcatenary.net;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.world.World;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.PlayerEvent;
import cpw.mods.fml.common.network.NetworkRegistry;
import cpw.mods.fml.common.network.simpleimpl.SimpleNetworkWrapper;
import cpw.mods.fml.relauncher.Side;
import sk.x4yl0n.railcatenary.RailCatenary;
import sk.x4yl0n.railcatenary.world.WireSavedData;

public final class RcNetwork {

    public static SimpleNetworkWrapper channel;

    public static void init() {
        channel = NetworkRegistry.INSTANCE.newSimpleChannel(RailCatenary.MODID);
        channel.registerMessage(PacketWires.Handler.class, PacketWires.class, 0, Side.CLIENT);
        channel.registerMessage(PacketAction.Handler.class, PacketAction.class, 1, Side.SERVER);
        channel.registerMessage(PacketAudio.Handler.class, PacketAudio.class, 2, Side.CLIENT);
        channel.registerMessage(PacketStatus.Handler.class, PacketStatus.class, 3, Side.CLIENT);
        channel.registerMessage(PacketComputer.ToServer.class, PacketComputer.class, 4, Side.SERVER);
        channel.registerMessage(PacketComputer.ToClient.class, PacketComputer.class, 5, Side.CLIENT);
        channel.registerMessage(PacketArm.Handler.class, PacketArm.class, 6, Side.SERVER);
        channel.registerMessage(PacketStation.ToServer.class, PacketStation.class, 7, Side.SERVER);
        channel.registerMessage(PacketStation.ToClient.class, PacketStation.class, 8, Side.CLIENT);
        channel.registerMessage(PacketTool.Handler.class, PacketTool.class, 9, Side.SERVER);
    }

    public static void syncDimension(World world) {
        channel.sendToDimension(new PacketWires(WireSavedData.get(world).network.all()), world.provider.dimensionId);
    }

    private static void syncPlayer(EntityPlayer player) {
        if (player instanceof EntityPlayerMP) {
            channel.sendTo(
                new PacketWires(WireSavedData.get(player.worldObj).network.all()),
                (EntityPlayerMP) player);
        }
    }

    public static class PlayerSync {

        @SubscribeEvent
        public void login(PlayerEvent.PlayerLoggedInEvent e) {
            syncPlayer(e.player);
        }

        @SubscribeEvent
        public void dimension(PlayerEvent.PlayerChangedDimensionEvent e) {
            syncPlayer(e.player);
        }

        @SubscribeEvent
        public void respawn(PlayerEvent.PlayerRespawnEvent e) {
            syncPlayer(e.player);
        }
    }
}
