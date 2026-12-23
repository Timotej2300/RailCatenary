package sk.x4yl0n.railcatenary.core;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

/** Odchody jednotlivych stanic. Zaznam: vlak, ciel, cas, nastupiste, meskanie, oznam. */
public final class Timetable {
    public static final int MAX_ROWS = 40, MAX_STATIONS = 50;
    private static final Pattern STATION = Pattern.compile("[A-Za-z0-9_-]{1,24}");
    private static final Pattern TRAIN = Pattern.compile("[0-9]{1,6}");
    private static final Pattern TIME = Pattern.compile("([01][0-9]|2[0-3]):[0-5][0-9]");

    private final Map<String, Map<String, String[]>> stations = new LinkedHashMap<String, Map<String, String[]>>();

    /** Vzhlad tabul stanice: pozadie, text (RRGGBB), nadpis. */
    private final Map<String, String[]> designs = new LinkedHashMap<String, String[]>();

    public String design(String station, String background, String text, String title) {
        if (!valid(station)) return "Neplatne ID stanice.";
        if (background == null || text == null || !background.matches("[0-9a-fA-F]{6}")
            || !text.matches("[0-9a-fA-F]{6}")) return "Farba musi byt RRGGBB.";
        if (designs.size() >= MAX_STATIONS && !designs.containsKey(station)) return "Prilis vela stanic.";
        designs.put(station, new String[] { background, text, clean(title, 40) });
        return null;
    }

    public String[] design(String station) {
        String[] d = designs.get(station);
        return d != null ? d : new String[] { "0A3FB4", "FFFFFF", "" };
    }

    public List<String> designed() { return new ArrayList<String>(designs.keySet()); }

    /** @return null pri uspechu, inak dovod. */
    public String set(String station, String train, String dest, String time, String platform, String delay,
        String note) {
        if (!valid(station)) return "Neplatne ID stanice.";
        if (train == null || !TRAIN.matcher(train).matches()) return "Neplatne cislo vlaku.";
        if (time == null || !TIME.matcher(time).matches()) return "Cas musi byt HH:MM.";
        Map<String, String[]> rows = stations.get(station);
        if (rows == null) {
            if (stations.size() >= MAX_STATIONS) return "Prilis vela stanic.";
            rows = new LinkedHashMap<String, String[]>();
            stations.put(station, rows);
        }
        if (rows.size() >= MAX_ROWS && !rows.containsKey(train)) return "Tabula je plna.";
        rows.put(train, new String[] { train, clean(dest, 24), time, clean(platform, 4), clean(delay, 4),
            clean(note, 48) });
        return null;
    }

    public void remove(String station, String train) {
        Map<String, String[]> rows = stations.get(station);
        if (rows == null) return;
        rows.remove(train);
        if (rows.isEmpty()) stations.remove(station);
    }

    public List<String[]> rows(String station) {
        List<String[]> out = new ArrayList<String[]>();
        Map<String, String[]> rows = stations.get(station);
        if (rows != null) out.addAll(rows.values());
        Collections.sort(out, new Comparator<String[]>() {
            public int compare(String[] a, String[] b) {
                return a[2].compareTo(b[2]);
            }
        });
        return out;
    }

    public List<String> stations() { return new ArrayList<String>(stations.keySet()); }

    public static boolean valid(String station) {
        return station != null && STATION.matcher(station).matches();
    }

    private static String clean(String s, int max) {
        if (s == null) return "";
        s = s.replaceAll("[\\p{Cntrl}§]", " ");
        return s.length() > max ? s.substring(0, max) : s;
    }
}
