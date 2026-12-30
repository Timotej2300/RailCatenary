package sk.x4yl0n.railcatenary;

import java.io.File;

import net.minecraft.block.Block;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.item.Item;
import net.minecraftforge.common.config.Configuration;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.Loader;
import cpw.mods.fml.common.Mod;
import cpw.mods.fml.common.SidedProxy;
import cpw.mods.fml.common.event.FMLInitializationEvent;
import cpw.mods.fml.common.event.FMLPreInitializationEvent;
import cpw.mods.fml.common.event.FMLServerStartingEvent;
import cpw.mods.fml.common.registry.GameRegistry;
import sk.x4yl0n.railcatenary.block.BlockCatenary;
import sk.x4yl0n.railcatenary.command.CommandRc;
import sk.x4yl0n.railcatenary.compat.ComputerCraftCompat;
import sk.x4yl0n.railcatenary.core.AnnouncementLibrary;
import sk.x4yl0n.railcatenary.arm.BlockArm;
import sk.x4yl0n.railcatenary.arm.ItemBlockArm;
import sk.x4yl0n.railcatenary.arm.TileArm;
import sk.x4yl0n.railcatenary.block.BlockCantilever;
import sk.x4yl0n.railcatenary.board.BlockBoard;
import sk.x4yl0n.railcatenary.board.TileBoard;
import sk.x4yl0n.railcatenary.computer.BlockComputer;
import sk.x4yl0n.railcatenary.item.ItemBlueprint;
import sk.x4yl0n.railcatenary.item.ItemLinker;
import sk.x4yl0n.railcatenary.item.ItemRenamer;
import sk.x4yl0n.railcatenary.power.BlockCabinet;
import sk.x4yl0n.railcatenary.power.ItemRepairTool;
import sk.x4yl0n.railcatenary.station.BlockStation;
import sk.x4yl0n.railcatenary.station.WebLink;
import sk.x4yl0n.railcatenary.tram.BlockSignal;
import sk.x4yl0n.railcatenary.item.ItemWireTool;
import sk.x4yl0n.railcatenary.rccs.BlockConsole;
import sk.x4yl0n.railcatenary.rccs.BlockSpeaker;
import sk.x4yl0n.railcatenary.rccs.ServerActions;
import sk.x4yl0n.railcatenary.net.RcNetwork;

@Mod(
    modid = RailCatenary.MODID,
    name = "RailCatenary CZ/SK",
    version = Tags.VERSION,
    acceptedMinecraftVersions = "[1.7.10]")
public class RailCatenary {

    public static final String MODID = "railcatenary";

    @SidedProxy(
        clientSide = "sk.x4yl0n.railcatenary.client.ClientProxy",
        serverSide = "sk.x4yl0n.railcatenary.CommonProxy")
    public static CommonProxy proxy;

    public static final CreativeTabs TAB = new CreativeTabs(MODID) {

        @Override
        public Item getTabIconItem() {
            return wireTool;
        }
    };

    public static Item wireTool;
    public static Block mastConcrete, mastSteel, mastLattice, connector, cantilever, console, computer, tensioner, speaker, arm;
    public static Item linker, renamer;
    public static Block stationPc, monitor, cabinet, tramPc;
    public static Item repairTool;
    /** Priemerny cas do pretrhnutia jedneho live vodica v minutach, 0 = iba prikazom. */
    public static int breakMinutes;
    public static Item blueprint;
    public static AnnouncementLibrary announcements;
    public static File sounds, projects;
    private static boolean computerCraft;

    @Mod.EventHandler
    public void preInit(FMLPreInitializationEvent event) {
        mastConcrete = register(new BlockCatenary("mast_concrete", 0.25F, false));
        mastSteel = register(new BlockCatenary("mast_steel", 0.18F, false));
        mastLattice = register(new BlockCatenary("mast_lattice", 0.3F, false));
        connector = register(new BlockCatenary("connector", 0.15F, true));
        tensioner = register(new BlockCatenary("tensioner", 0.3F, true));
        wireTool = new ItemWireTool();
        GameRegistry.registerItem(wireTool, "wire_tool");

        cantilever = new BlockCantilever();
        GameRegistry.registerBlock(cantilever, "cantilever");
        console = new BlockConsole();
        GameRegistry.registerBlock(console, "rccs_console");
        blueprint = new ItemBlueprint();
        GameRegistry.registerItem(blueprint, "blueprint");

        computer = new BlockComputer();
        GameRegistry.registerBlock(computer, "computer");
        GameRegistry.registerBlock(new BlockBoard("board_small", 3, false), "board_small");
        GameRegistry.registerBlock(new BlockBoard("board_double", 3, true), "board_double");
        GameRegistry.registerBlock(new BlockBoard("board_departures", 40, false), "board_departures");
        GameRegistry.registerTileEntity(TileBoard.class, MODID + ":board");

        speaker = new BlockSpeaker();
        GameRegistry.registerBlock(speaker, "speaker");

        Configuration config = new Configuration(event.getSuggestedConfigurationFile());
        computerCraft = config.getBoolean("enabled", "computercraft", false,
            "Kazdy CC pocitac pri pulte moze ovladat RCCS.");
        breakMinutes = config.getInt("meanMinutes", "live", 120, 0, 100000,
            "Priemerny cas do pretrhnutia live vodica (minuty). 0 = iba prikazom /rc break.");
        WebLink.enabled = config.getBoolean("enabled", "web", true,
            "Povoli prepojenie dispecerskeho pocitaca s webom (az po kliknuti na Prepojit).");
        WebLink.url = config.getString("url", "web", "https://railcatenary.vercel.app", "Adresa webu.");
        WebLink.seconds = config.getInt("seconds", "web", 10, 3, 600, "Ako casto sa pocitac ozve webu.");
        config.save();

        BlockArm armBlock = new BlockArm();
        GameRegistry.registerBlock(armBlock, ItemBlockArm.class, armBlock.id);
        arm = armBlock;
        GameRegistry.registerTileEntity(TileArm.class, MODID + ":arm");
        linker = new ItemLinker();
        GameRegistry.registerItem(linker, "linker");

        stationPc = new BlockStation("station_pc", false);
        GameRegistry.registerBlock(stationPc, "station_pc");
        monitor = new BlockStation("monitor", true);
        GameRegistry.registerBlock(monitor, "monitor");
        renamer = new ItemRenamer();
        GameRegistry.registerItem(renamer, "renamer");

        cabinet = new BlockCabinet();
        GameRegistry.registerBlock(cabinet, "cabinet");
        repairTool = new ItemRepairTool();
        GameRegistry.registerItem(repairTool, "repair_tool");

        tramPc = new BlockStation("tram_pc", false);
        GameRegistry.registerBlock(tramPc, "tram_pc");
        for (boolean both : new boolean[] { false, true }) {
            String name = both ? "tram_board_double" : "tram_board";
            BlockBoard board = new BlockBoard(name, 5, both);
            board.tram = true;
            GameRegistry.registerBlock(board, name);
        }
        GameRegistry.registerBlock(new BlockSignal(), "tram_signal");

        File folder = new File(event.getModConfigurationDirectory(), "RailCatenary/Hlasenia");
        folder.mkdirs();
        announcements = new AnnouncementLibrary(folder);
        sounds = folder;
        projects = new File(event.getModConfigurationDirectory(), "RailCatenary/Projekty");
        projects.mkdirs();
        RcNetwork.init();
    }

    @Mod.EventHandler
    public void init(FMLInitializationEvent event) {
        FMLCommonHandler.instance().bus().register(new RcNetwork.PlayerSync());
        FMLCommonHandler.instance().bus().register(new ServerActions());
        if (computerCraft && Loader.isModLoaded("ComputerCraft")) ComputerCraftCompat.register();
        proxy.init();
    }

    @Mod.EventHandler
    public void serverStarting(FMLServerStartingEvent event) {
        event.registerServerCommand(new CommandRc());
    }

    private static Block register(BlockCatenary block) {
        GameRegistry.registerBlock(block, block.id);
        return block;
    }
}
