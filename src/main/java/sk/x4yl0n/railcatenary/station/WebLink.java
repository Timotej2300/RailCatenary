package sk.x4yl0n.railcatenary.station;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ThreadFactory;

import net.minecraft.world.World;

import cpw.mods.fml.common.FMLLog;
import sk.x4yl0n.railcatenary.board.BoardData;
import sk.x4yl0n.railcatenary.core.StationSystem;
import sk.x4yl0n.railcatenary.core.WebSync;
import sk.x4yl0n.railcatenary.rccs.ServerActions;

/** Synchronizacia prepojenych pocitacov s webom. Siet bezi mimo hlavneho vlakna. */
public final class WebLink {

    public static boolean enabled = true;
    public static String url = "https://railcatenary.vercel.app";
    public static int seconds = 10;

    private static final List<String> ALLOWED = Arrays.asList("create", "ready", "depart", "cancel", "delay",
        "board", "assign", "station", "track", "deltrack", "design");

    private static final ExecutorService NETWORK = Executors.newSingleThreadExecutor(new ThreadFactory() {

        @Override
        public Thread newThread(Runnable r) {
            Thread t = new Thread(r, "RailCatenary web");
            t.setDaemon(true);
            return t;
        }
    });

    /** Stav jedneho spojenia; meni ho iba hlavne vlakno. */
    private static final class Link {

        String sent = "";
        long sentAt, warnedAt;
        boolean busy;
        int wait;
        List<String> results = new ArrayList<String>();
    }

    private static final Map<String, Link> LINKS = new HashMap<String, Link>();

    /** Volane raz za sekundu. */
    public static void tick(final World world) {
        if (!enabled) return;
        final StationData data = StationData.get(world);
        for (final Map.Entry<String, String[]> e : data.web.entrySet()) {
            final String id = e.getKey(), code = e.getValue()[0], secret = e.getValue()[1];
            if (!Boolean.TRUE.equals(data.power.get(id))) continue;
            Link found = LINKS.get(code);
            if (found == null) LINKS.put(code, found = new Link());
            final Link link = found;
            if (link.busy || ++link.wait < seconds) continue;
            link.wait = 0;
            link.busy = true;
            final List<String[]> records = data.system(id).save();
            StringBuilder b = new StringBuilder();
            for (String[] r : records) b.append(Arrays.toString(r));
            final String snapshot = b.toString();
            final long now = System.currentTimeMillis();
            final boolean full = !snapshot.equals(link.sent) || now - link.sentAt > 60000;
            final List<String> results = new ArrayList<String>(link.results);
            final String base = url;
            NETWORK.execute(new Runnable() {

                @Override
                public void run() {
                    try {
                        final List<String> commands = WebSync.post(base, code, secret, full ? records : null, results);
                        ServerActions.TASKS.add(new Runnable() {

                            @Override
                            public void run() {
                                link.busy = false;
                                if (full) {
                                    link.sent = snapshot;
                                    link.sentAt = now;
                                }
                                link.results.removeAll(results);
                                apply(world, id, link, commands);
                            }
                        });
                    } catch (final IOException ex) {
                        ServerActions.TASKS.add(new Runnable() {

                            @Override
                            public void run() {
                                link.busy = false;
                                if (System.currentTimeMillis() - link.warnedAt > 60000) {
                                    link.warnedAt = System.currentTimeMillis();
                                    FMLLog.warning("[RailCatenary] Web: %s", ex.toString());
                                }
                            }
                        });
                    }
                }
            });
        }
    }

    private static void apply(World world, String id, Link link, List<String> commands) {
        if (commands.isEmpty()) return;
        StationData data = StationData.get(world);
        StationSystem system = data.system(id);
        for (String command : commands) {
            String[] a = command.split("\t", -1);
            if (command.length() <= 500 && ALLOWED.contains(a[0])) {
                link.results.add(system.execute(System.currentTimeMillis(), a));
            }
        }
        data.markDirty();
        BoardData.get(world).changed(world, id);
    }
}
