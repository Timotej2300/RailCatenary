package sk.x4yl0n.railcatenary.command;

import java.util.Arrays;

import net.minecraft.command.CommandBase;
import net.minecraft.command.ICommandSender;
import net.minecraft.command.WrongUsageException;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.ChunkCoordinates;
import net.minecraft.world.World;

import sk.x4yl0n.railcatenary.RailCatenary;
import sk.x4yl0n.railcatenary.board.BoardData;
import sk.x4yl0n.railcatenary.board.TileBoard;
import sk.x4yl0n.railcatenary.core.Timetable;
import sk.x4yl0n.railcatenary.power.LineFaults;
import sk.x4yl0n.railcatenary.project.Importer;
import sk.x4yl0n.railcatenary.core.AnnouncementLibrary;
import sk.x4yl0n.railcatenary.rccs.DeviceData;
import sk.x4yl0n.railcatenary.tram.TramData;
import sk.x4yl0n.railcatenary.rccs.SpeakerData;

/** /rc check <cislo vlaku> - overi subor hlasenia na serveri (zatial neprehrava). */
public class CommandRc extends CommandBase {

    @Override
    public String getCommandName() {
        return "rc";
    }

    @Override
    public String getCommandUsage(ICommandSender sender) {
        return "/rc check <cisloVlaku> | /rc tram exit <kod> | /rc break | /rc import <subor.rcproj> | /rc sign <x> <y> <z> <stanica> | /rc device <add|on|off|fault|repair|tech|outage|endoutage|list> ...";
    }

    @Override
    public int getRequiredPermissionLevel() {
        return 2;
    }

    /** Vodici nemaju operatora; ostatne podprikazy sa kontroluju v processCommand. */
    @Override
    public boolean canCommandSenderUseCommand(ICommandSender sender) {
        return true;
    }

    @Override
    public void processCommand(ICommandSender sender, String[] args) {
        if (args.length == 3 && "tram".equals(args[0]) && "exit".equals(args[1])) {
            say(sender, TramData.get(sender.getEntityWorld()).exit(sender.getEntityWorld(), args[2]));
            return;
        }
        if (!sender.canCommandSenderUseCommand(2, "rc")) {
            say(sender, "Na tento prikaz nemate opravnenie.");
            return;
        }
        if (args.length == 2 && "import".equals(args[0])) {
            ChunkCoordinates at = sender.getPlayerCoordinates();
            say(sender, Importer.run(sender.getEntityWorld(), args[1], at.posX + 2, at.posY, at.posZ + 2, null));
            return;
        }
        if (args.length == 1 && "break".equals(args[0])) {
            say(sender, LineFaults.breakOne(sender.getEntityWorld()) ? "OK" : "Ziadny live vodic.");
            return;
        }
        // /rc wire <sag|color|width> <hodnota> | /rc wire reset
        if (args.length >= 2 && "wire".equals(args[0])) {
            ItemStack held = getCommandSenderAsPlayer(sender).getHeldItem();
            if (held == null || held.getItem() != RailCatenary.wireTool) {
                say(sender, "Drzte Wire Tool.");
                return;
            }
            if (!held.hasTagCompound()) held.setTagCompound(new NBTTagCompound());
            NBTTagCompound tag = held.getTagCompound();
            if (args[1].equals("reset")) {
                tag.removeTag("sag");
                tag.removeTag("color");
                tag.removeTag("width");
            } else if (args.length == 3 && args[1].equals("sag")) {
                tag.setDouble("sag", parseDoubleBounded(sender, args[2], 0, 4));
            } else if (args.length == 3 && args[1].equals("width")) {
                tag.setFloat("width", (float) parseDoubleBounded(sender, args[2], 1, 8));
            } else if (args.length == 3 && args[1].equals("color") && args[2].matches("[0-9a-fA-F]{6}")) {
                tag.setInteger("color", Integer.parseInt(args[2], 16));
            } else {
                throw new WrongUsageException("/rc wire sag|width <cislo> | color <RRGGBB> | reset");
            }
            say(sender, "OK");
            return;
        }
        // /rc speaker <x> <y> <z> <stanica>
        if (args.length == 5 && "speaker".equals(args[0])) {
            World world = sender.getEntityWorld();
            int x = parseInt(sender, args[1]), y = parseInt(sender, args[2]), z = parseInt(sender, args[3]);
            boolean ok = world.blockExists(x, y, z) && world.getBlock(x, y, z) == RailCatenary.speaker
                && Timetable.valid(args[4]) && SpeakerData.get(world).add(x, y, z, args[4]);
            say(sender, ok ? "OK" : "Na pozicii nie je reproduktor alebo je zle ID stanice.");
            return;
        }
        // /rc design <stanica> <pozadie> <text> [nadpis]
        if (args.length >= 4 && "design".equals(args[0])) {
            BoardData boards = BoardData.get(sender.getEntityWorld());
            String title = join(Arrays.copyOfRange(args, 4, args.length));
            String error = boards.timetable.design(args[1], args[2], args[3], title);
            if (error == null) boards.changed(sender.getEntityWorld(), args[1]);
            say(sender, error == null ? "OK" : error);
            return;
        }
        // /rc sign <x> <y> <z> <stanica>
        if (args.length == 5 && "sign".equals(args[0])) {
            World world = sender.getEntityWorld();
            int x = parseInt(sender, args[1]), y = parseInt(sender, args[2]), z = parseInt(sender, args[3]);
            TileEntity tile = world.blockExists(x, y, z) ? world.getTileEntity(x, y, z) : null;
            if (!(tile instanceof TileBoard) || !Timetable.valid(args[4])) {
                say(sender, "Na pozicii nie je tabula alebo je zle ID stanice.");
                return;
            }
            ((TileBoard) tile).station = args[4];
            tile.markDirty();
            world.markBlockForUpdate(x, y, z);
            say(sender, "OK");
            return;
        }
        if (args.length >= 2 && "device".equals(args[0])) {
            DeviceData data = DeviceData.get(sender.getEntityWorld());
            if ("list".equals(args[1])) {
                for (String line : data.registry.describe()) say(sender, line);
                return;
            }
            String[] cmd = Arrays.copyOfRange(args, 1, args.length);
            String error = data.registry.execute(cmd);
            data.registry.log(sender.getCommandSenderName() + ": " + join(cmd) + (error == null ? "" : " - ODMIETNUTE"));
            data.markDirty();
            say(sender, error == null ? "OK" : error);
            return;
        }
        if (args.length != 2 || !"check".equals(args[0])) throw new WrongUsageException(getCommandUsage(sender));
        AnnouncementLibrary.Lookup found = RailCatenary.announcements.find(args[1]);
        sender.addChatMessage(
            new ChatComponentText(found.file != null ? "Hlásenie nájdené: " + found.file.getName() : found.error));
    }

    private static void say(ICommandSender sender, String text) {
        sender.addChatMessage(new ChatComponentText(text));
    }

    private static String join(String[] parts) {
        StringBuilder b = new StringBuilder();
        for (String p : parts) b.append(p).append(' ');
        return b.toString().trim();
    }
}
