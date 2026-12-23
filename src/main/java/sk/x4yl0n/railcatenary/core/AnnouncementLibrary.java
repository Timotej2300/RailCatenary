package sk.x4yl0n.railcatenary.core;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;
import java.util.regex.Pattern;

/** Bezpecne vyhladanie hlasenia podla skutocneho cisla vlaku. */
public final class AnnouncementLibrary {
    public static final long MAX_BYTES = 5L * 1024 * 1024;
    private static final Pattern TRAIN = Pattern.compile("[0-9]{1,6}");
    private static final Pattern NAME = Pattern.compile("[\\p{L}0-9_ .-]{1,80}\\.ogg");

    public static final class Lookup {
        public final File file;
        public final String error;
        private Lookup(File file, String error) { this.file = file; this.error = error; }
    }

    private final File root;

    public AnnouncementLibrary(File root) { this.root = root; }

    /** Subory aj manifest sa citaju pri kazdom volani, restart netreba. */
    public Lookup find(String train) {
        return find("", train);
    }

    /** Prednost ma nahravka stanice: kluc stanica.vlak v manifeste alebo subor stanica_vlak.ogg. */
    public Lookup find(String station, String train) {
        if (train == null || !TRAIN.matcher(train).matches()) return fail("Neplatne cislo vlaku.");
        try {
            boolean own = Timetable.valid(station);
            String name = own && new File(root, station + "_" + train + ".ogg").isFile()
                ? station + "_" + train + ".ogg" : train + ".ogg";
            File manifest = new File(root, "manifest.properties");
            if (manifest.isFile()) {
                Properties p = new Properties();
                InputStream in = new FileInputStream(manifest);
                try {
                    p.load(new java.io.InputStreamReader(in, "UTF-8"));
                } finally {
                    in.close();
                }
                name = p.getProperty(train, name).trim();
                if (own) name = p.getProperty(station + "." + train, name).trim();
            }
            if (!NAME.matcher(name).matches()) return fail("Nepovoleny nazov suboru: " + name);
            File file = new File(root, name);
            if (!file.isFile()) return fail("Pre vlak " + train + " sa nenašlo zvukové hlásenie.");
            // odmietne aj symbolicke odkazy veduce mimo priecinka
            if (!root.getCanonicalFile().equals(file.getCanonicalFile().getParentFile())) {
                return fail("Subor je mimo priecinka hlaseni.");
            }
            if (file.length() > MAX_BYTES) return fail("Subor je vacsi ako 5 MB.");
            InputStream in = new FileInputStream(file);
            try {
                byte[] h = new byte[4];
                if (in.read(h) != 4 || h[0] != 'O' || h[1] != 'g' || h[2] != 'g' || h[3] != 'S') {
                    return fail("Subor nie je platny OGG: " + name);
                }
            } finally {
                in.close();
            }
            return new Lookup(file, null);
        } catch (IOException e) {
            return fail("Chyba citania: " + e.getMessage());
        }
    }

    private static Lookup fail(String why) { return new Lookup(null, why); }
}
