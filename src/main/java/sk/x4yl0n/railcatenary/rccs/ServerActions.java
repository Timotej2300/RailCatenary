package sk.x4yl0n.railcatenary.rccs;

import java.io.DataInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.HashMap;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.server.MinecraftServer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ChatComponentText;
import net.minecraft.world.World;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import cpw.mods.fml.common.network.simpleimpl.IMessage;
import sk.x4yl0n.railcatenary.RailCatenary;
import sk.x4yl0n.railcatenary.arm.ItemBlockArm;
import sk.x4yl0n.railcatenary.arm.TileArm;
import sk.x4yl0n.railcatenary.computer.ComputerActions;
import sk.x4yl0n.railcatenary.core.AnnouncementLibrary;
import sk.x4yl0n.railcatenary.net.PacketAction;
import sk.x4yl0n.railcatenary.net.PacketArm;
import sk.x4yl0n.railcatenary.net.PacketStation;
import sk.x4yl0n.railcatenary.net.PacketTool;
import sk.x4yl0n.railcatenary.core.WireType;
import sk.x4yl0n.railcatenary.power.LineFaults;
import sk.x4yl0n.railcatenary.station.StationActions;
import sk.x4yl0n.railcatenary.station.StationData;
import sk.x4yl0n.railcatenary.station.WebLink;
import sk.x4yl0n.railcatenary.tram.TramData;
import sk.x4yl0n.railcatenary.net.PacketAudio;
import sk.x4yl0n.railcatenary.net.PacketComputer;
import sk.x4yl0n.railcatenary.net.PacketStatus;
import sk.x4yl0n.railcatenary.net.RcNetwork;

/** Ziadosti z konzoly sa spracuju v hlavnom vlakne servera. */
public class ServerActions {

    private static final int CHUNK = 30000;
    private static final long COOLDOWN_MS = 5000;
    public static final Queue<Runnable> TASKS = new ConcurrentLinkedQueue<Runnable>();
    private static final Queue<Request> QUEUE = new ConcurrentLinkedQueue<Request>();

    private static final Map<String, Long> lastPlay = new HashMap<String, Long>();
    private static int nextAudioId;
    private int ticks;

    private static final class Request {

        final EntityPlayerMP player;
        final IMessage action;

        Request(EntityPlayerMP player, IMessage action) {
            this.player = player;
            this.action = action;
        }
    }

    public static void enqueue(EntityPlayerMP player, IMessage action) {
        if (QUEUE.size() < 100) QUEUE.add(new Request(player, action));
    }

    @SubscribeEvent
    public void tick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        if (++ticks % 20 == 0) {
            for (World world : MinecraftServer.getServer().worldServers) {
                StationData.get(world).tick(world);
                TramData.get(world).tick(world);
                WebLink.tick(world);
                LineFaults.randomBreak(world);
            }
        }
        Runnable task;
        while ((task = TASKS.poll()) != null) task.run();
        Request r;
        while ((r = QUEUE.poll()) != null) {
            if (r.action instanceof PacketAction) handle(r.player, (PacketAction) r.action);
            else if (r.action instanceof PacketArm) adjust(r.player, (PacketArm) r.action);
            else if (r.action instanceof PacketStation) StationActions.handle(r.player, (PacketStation) r.action);
            else if (r.action instanceof PacketTool) tool(r.player, (PacketTool) r.action);
            else ComputerActions.handle(r.player, (PacketComputer) r.action);
        }
    }

    private static void tool(EntityPlayerMP p, PacketTool m) {
        ItemStack held = p.getHeldItem();
        if (held == null || held.getItem() != RailCatenary.wireTool) return;
        if (!held.hasTagCompound()) held.setTagCompound(new NBTTagCompound());
        held.getTagCompound().setInteger("type", WireType.byIndex(m.type).ordinal());
        held.getTagCompound().setInteger("arm", m.arm == 1 ? 1 : 0);
        held.getTagCompound().setBoolean("live", m.live);
        held.getTagCompound().removeTag("start");
    }

    private static void adjust(EntityPlayerMP p, PacketArm m) {
        if (m.y < 0) { // predmet v ruke
            ItemStack held = p.getHeldItem();
            if (held != null && held.getItem() instanceof ItemBlockArm) ItemBlockArm.write(held, m.settings);
            return;
        }
        if (!p.worldObj.blockExists(m.x, m.y, m.z) || p.getDistanceSq(m.x + 0.5, m.y + 0.5, m.z + 0.5) > 64
            || !p.canPlayerEdit(m.x, m.y, m.z, 1, p.getHeldItem())) return;
        TileEntity tile = p.worldObj.getTileEntity(m.x, m.y, m.z);
        if (tile instanceof TileArm) {
            TileArm arm = (TileArm) tile;
            if (m.index == 1 && arm.second != null) arm.second = m.settings.clone();
            else arm.settings = m.settings.clone();
            tile.markDirty();
            p.worldObj.markBlockForUpdate(m.x, m.y, m.z);
        }
    }

    private void handle(EntityPlayerMP p, PacketAction a) {
        if (!p.worldObj.blockExists(a.x, a.y, a.z) || p.worldObj.getBlock(a.x, a.y, a.z) != RailCatenary.console
            || p.getDistanceSq(a.x + 0.5, a.y + 0.5, a.z + 0.5) > 64) return;
        if (!allowed(p)) {
            status(p, "Nemáte oprávnenie dispečera.");
            return;
        }
        DeviceData data = DeviceData.get(p.worldObj);
        if (a.type == PacketAction.STOP) {
            for (Object o : p.worldObj.playerEntities) {
                RcNetwork.channel.sendTo(PacketAudio.stop(), (EntityPlayerMP) o);
            }
            status(p, "Hlásenie zastavené.");
        } else if (a.type == PacketAction.DEVICE) {
            if (a.train.length() > 0 && a.train.length() <= 100) {
                String[] cmd = a.train.split("\t");
                String error = data.registry.execute(cmd);
                data.registry.log(p.getCommandSenderName() + ": " + cmd[0] + (cmd.length > 1 ? " " + cmd[1] : "")
                    + (error == null ? "" : " - ODMIETNUTE"));
                data.markDirty();
                if (error != null) p.addChatMessage(new ChatComponentText(error));
            }
            status(p, "D\n" + data.registry.table());
        } else if (a.type == PacketAction.PLAY) {
            status(p, announce(p.worldObj, a.x, a.y, a.z, a.train, a.radius, a.station, a.volume));
        } else {
            StringBuilder b = new StringBuilder();
            append(b, data.registry.describe(), 5);
            append(b, data.registry.history(), 5);
            status(p, b.length() == 0 ? "Pripravené." : b.toString());
        }
    }

    public static boolean allowed(EntityPlayerMP p) {
        MinecraftServer server = MinecraftServer.getServer();
        boolean owner = server.isSinglePlayer() && p.getCommandSenderName().equals(server.getServerOwner());
        return owner || p.canCommandSenderUseCommand(2, "rc");
    }

    /** Odvysiela hlasenie hracom v dosahu; volat iba z hlavneho vlakna. */
    public static String announce(World world, int x, int y, int z, String train, int requested, String station,
        int volume) {
        String key = world.provider.dimensionId + ":" + x + ":" + y + ":" + z;
        Long last = lastPlay.get(key);
        long now = System.currentTimeMillis();
        if (last != null && now - last < COOLDOWN_MS) return "Počkajte pred ďalším hlásením.";
        AnnouncementLibrary.Lookup found = RailCatenary.announcements.find(station, train);
        // bez reproduktorov stanice sa vysiela z konzoly
        List<int[]> sources = new ArrayList<int[]>();
        if (station.length() > 0) {
            sources = SpeakerData.get(world).of(world, station);
            if (sources.isEmpty()) return "Stanica nemá reproduktory: " + station;
        } else {
            sources.add(new int[] { x, y, z });
        }
        if (found.file == null) return found.error;
        byte[] bytes;
        try {
            bytes = read(found.file);
        } catch (IOException e) {
            return "Súbor sa nedá prečítať: " + e.getMessage();
        }
        lastPlay.put(key, now);
        int radius = Math.max(16, Math.min(128, requested));
        int id = ++nextAudioId, total = (bytes.length + CHUNK - 1) / CHUNK, listeners = 0;
        for (Object o : world.playerEntities) {
            EntityPlayerMP q = (EntityPlayerMP) o;
            if (!near(q, sources, radius)) continue;
            listeners++;
            for (int i = 0; i < total; i++) {
                byte[] part = new byte[Math.min(CHUNK, bytes.length - i * CHUNK)];
                System.arraycopy(bytes, i * CHUNK, part, 0, part.length);
                RcNetwork.channel.sendTo(new PacketAudio(id, i, total, part, volume), q);
            }
        }
        DeviceData data = DeviceData.get(world);
        data.registry.log(new SimpleDateFormat("HH:mm").format(new Date()) + " vlak " + train);
        data.markDirty();
        return "Vysiela sa vlak " + train + " (poslucháči: " + listeners + ")";
    }

    private static boolean near(EntityPlayerMP p, List<int[]> sources, int radius) {
        for (int[] s : sources) {
            if (p.getDistanceSq(s[0], s[1], s[2]) <= (double) radius * radius) return true;
        }
        return false;
    }

    private static byte[] read(File file) throws IOException {
        long length = file.length();
        if (length > AnnouncementLibrary.MAX_BYTES) throw new IOException("prilis velky");
        byte[] bytes = new byte[(int) length];
        DataInputStream in = new DataInputStream(new FileInputStream(file));
        try {
            in.readFully(bytes);
        } finally {
            in.close();
        }
        return bytes;
    }

    private static void append(StringBuilder b, List<String> lines, int max) {
        for (int i = 0; i < Math.min(max, lines.size()); i++) b.append(lines.get(i)).append('\n');
    }

    private static void status(EntityPlayerMP p, String text) {
        RcNetwork.channel.sendTo(new PacketStatus(text), p);
    }
}
