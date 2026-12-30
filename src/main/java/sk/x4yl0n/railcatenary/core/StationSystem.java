package sk.x4yl0n.railcatenary.core;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

/** Vlaky, stanice a stav tabul jedneho dispecerskeho pocitaca. */
public final class StationSystem {
    public static final int MAX_PLATFORMS = 30, MAX_TRACKS = 60, MAX_LABELS = 1000, MAX_TRAINS = 100, MAX_STATIONS = 200;
    public static final long DEPART_MS = 60000, CANCEL_MS = 300000;
    private static final Pattern NUMBER = Pattern.compile("[0-9]{1,6}");
    private static final Pattern TIME = Pattern.compile("([01][0-9]|2[0-3]):[0-5][0-9]");
    private static final Pattern LABEL = Pattern.compile("(Nast|Kol|N|K)\\.? ?([0-9]{1,2})([A-Z]{0,2})",
        Pattern.CASE_INSENSITIVE);
    private static final Pattern TRACK = Pattern.compile("([0-9]|[1-5][0-9]|60)[A-Z]{0,2}");

    private static final class Train {
        String number, carrier, type, color, dest, via, time, cars, track = "";
        int platform, delay;
        boolean ready, board;
        long departAt, cancelAt;

        void reset() {
            platform = delay = 0;
            track = "";
            ready = board = false;
            departAt = cancelAt = 0;
        }
    }

    private final Map<String, Train> trains = new LinkedHashMap<String, Train>();
    private final Map<Integer, String> stations = new LinkedHashMap<Integer, String>();
    private final Set<String> labels = new LinkedHashSet<String>();

    /** "Nast1" -> "N1", "Kol 2" -> "K2"; null ak je nazov alebo cislo neplatne. */
    public static String label(String name) {
        if (name == null) return null;
        java.util.regex.Matcher m = LABEL.matcher(name.trim());
        if (!m.matches()) return null;
        boolean platform = m.group(1).toUpperCase().startsWith("N");
        int n = Integer.parseInt(m.group(2));
        // kolaje 0-60, nastupistia 1-30
        if (n < (platform ? 1 : 0) || n > (platform ? MAX_PLATFORMS : MAX_TRACKS)) return null;
        // pismena (3V, 3S...) maju iba kolaje
        String suffix = m.group(3).toUpperCase();
        if (platform && suffix.length() > 0) return null;
        return (platform ? "N" : "K") + n + suffix;
    }

    public void addLabel(String label) { labels.add(label); }

    /**
     * Prikaz z obrazovky. create: cislo, dopravca, typ, farba 0-3, smer, cez (ID ciarkou), cas, radenie.
     *
     * @return sprava pre hraca; chyby zacinaju "Chyba".
     */
    public String execute(long now, String... a) {
        if (a.length == 0) return "Chyba: prazdny prikaz.";
        String op = a[0];
        for (int i = 1; i < a.length; i++) a[i] = clean(a[i]);
        if (op.equals("station") && a.length == 3) {
            int id = number(a[1], 9999);
            if (id < 1 || a[2].length() == 0) return "Chyba: ID 1-9999 a meno stanice.";
            if (stations.containsKey(id)) return "Chyba: ID " + id + " uz existuje.";
            if (stations.size() >= MAX_STATIONS) return "Chyba: prilis vela stanic.";
            stations.put(id, a[2]);
            return "Stanica " + id + " = " + a[2];
        }
        if (op.equals("create") && a.length == 9) return create(a);
        if ((op.equals("track") || op.equals("deltrack")) && a.length == 2) {
            String label = label("Kol" + a[1]);
            if (label == null) return "Chyba: kolaj 0-60, pripadne s pismenami (3V).";
            if (op.equals("deltrack")) {
                return labels.remove(label) ? "Kolaj " + a[1] + " zmazana." : "Chyba: kolaj neexistuje.";
            }
            if (labels.size() >= MAX_LABELS) return "Chyba: prilis vela kolaji.";
            labels.add(label);
            return "Kolaj " + label.substring(1) + " vytvorena.";
        }
        if (op.equals("design") && a.length == 7) return setDesign(a);
        if (a.length < 2) return "Chyba: chyba cislo vlaku.";
        Train t = trains.get(a[1]);
        if (t == null) return "Chyba: vlak " + a[1] + " neexistuje.";
        if (op.equals("ready")) {
            t.ready = true;
            return "Vlak " + t.number + " je pripraveny.";
        }
        if (op.equals("depart")) {
            t.departAt = now + DEPART_MS;
            return "Vlak " + t.number + " zmizne z tabul o 1 minutu.";
        }
        if (op.equals("cancel")) {
            t.cancelAt = now + CANCEL_MS;
            t.ready = false;
            t.departAt = 0;
            return "Vlak " + t.number + " je zruseny.";
        }
        if (op.equals("delay") && a.length == 3) {
            int minutes = number(a[2], 999);
            if (minutes < 0) return "Chyba: meskanie 0-999 minut.";
            t.delay = minutes;
            return "Meskanie " + t.number + ": " + minutes;
        }
        if (op.equals("board")) {
            t.board = true;
            return "Vlak " + t.number + " je na odchodovych tabuliach.";
        }
        if (op.equals("assign") && a.length == 4) {
            int platform = number(a[2], MAX_PLATFORMS);
            String track = a[3].toUpperCase();
            if (platform < 1 || !TRACK.matcher(track).matches()) return "Chyba: nastupiste 1-30, kolaj 0-60 (3V).";
            if (!labels.contains("N" + platform) && !labels.contains("K" + track)) {
                return "Chyba: neexistuje tabula Nast" + platform + " ani kolaj " + track + ".";
            }
            t.platform = platform;
            t.track = track;
            return "Vlak " + t.number + ": nastupiste " + platform + ", kolaj " + track;
        }
        return "Chyba: neznamy prikaz.";
    }

    /** dep = odchodova, plat = nastupistna, track = kolajova: styl, pozadie, text, zvyraznenie, nadpis. */
    private final Map<String, String[]> designs = new LinkedHashMap<String, String[]>();

    public String[] design(String kind) {
        String[] d = designs.get(kind);
        return d != null ? d : new String[] { "blue", "0A3FB4", "FFFFFF", "FFDD33", "" };
    }

    private String setDesign(String[] a) {
        if (!a[1].matches("dep|plat|track") || !a[2].matches("blue|led")) return "Chyba: neznamy dizajn.";
        for (int i = 3; i <= 5; i++) if (!a[i].matches("[0-9A-Fa-f]{6}")) return "Chyba: farba ma byt RRGGBB.";
        designs.put(a[1], new String[] { a[2], a[3], a[4], a[5], a[6].length() > 30 ? a[6].substring(0, 30) : a[6] });
        return "Dizajn ulozeny.";
    }

    private String create(String[] a) {
        if (!NUMBER.matcher(a[1]).matches()) return "Chyba: cislo vlaku ma mat 1-6 cislic.";
        if (trains.containsKey(a[1])) return "Chyba: tento vlak uz existuje.";
        if (trains.size() >= MAX_TRAINS) return "Chyba: prilis vela vlakov.";
        if (a[5].length() == 0) return "Chyba: chyba smer.";
        if (!TIME.matcher(a[7]).matches()) return "Chyba: odchod ma byt HH:MM.";
        for (String id : a[6].split(",")) {
            if (id.trim().length() > 0 && !stations.containsKey(number(id.trim(), 9999))) {
                return "Chyba: stanica s ID " + id.trim() + " neexistuje.";
            }
        }
        Train t = new Train();
        t.number = a[1];
        t.carrier = a[2];
        t.type = a[3];
        t.color = String.valueOf(Math.max(0, number(a[4], 3)));
        t.dest = a[5];
        t.via = a[6];
        t.time = a[7];
        t.cars = a[8];
        trains.put(t.number, t);
        return "Vlak " + t.number + " vytvoreny.";
    }

    /** Dokonci odchody a zrusenia. @return true ak sa nieco zmenilo. */
    public boolean tick(long now) {
        boolean changed = false;
        for (Train t : trains.values()) {
            if (t.departAt > 0 && now >= t.departAt || t.cancelAt > 0 && now >= t.cancelAt) {
                t.reset();
                changed = true;
            }
        }
        return changed;
    }

    /**
     * Riadky tabule: "" = odchodova, N3 = nastupiste 3, K5 = kolaj 5. Polia: typ, farba, cislo, dopravca, smer,
     * cez, cas, nastupiste, kolaj, meskanie, stav (R pripraveny, Z zruseny), radenie. Zrusene su na konci.
     */
    public List<String[]> rows(String label) {
        List<Train> shown = new ArrayList<Train>();
        for (Train t : trains.values()) {
            boolean cancelled = t.cancelAt > 0;
            if (label.length() == 0 ? t.board || cancelled
                : t.platform > 0 && (label.equals("N" + t.platform) || label.equals("K" + t.track))) shown.add(t);
        }
        Collections.sort(shown, new Comparator<Train>() {
            public int compare(Train x, Train y) {
                int c = (x.cancelAt > 0 ? 1 : 0) - (y.cancelAt > 0 ? 1 : 0);
                return c != 0 ? c : x.time.compareTo(y.time);
            }
        });
        List<String[]> out = new ArrayList<String[]>();
        for (Train t : shown) {
            out.add(new String[] { t.type, t.color, t.number, t.carrier, t.dest, via(t.via), t.time,
                t.platform > 0 ? String.valueOf(t.platform) : "", t.platform > 0 ? t.track : "",
                t.delay > 0 ? String.valueOf(t.delay) : "", t.cancelAt > 0 ? "Z" : t.ready ? "R" : "", t.cars });
        }
        return out;
    }

    private String via(String ids) {
        StringBuilder b = new StringBuilder();
        for (String id : ids.split(",")) {
            String name = stations.get(number(id.trim(), 9999));
            if (name != null) b.append(b.length() > 0 ? "," : "").append(name);
        }
        return b.toString();
    }

    /** Prehlad pre obrazovku dispecera. */
    public String summary() {
        StringBuilder b = new StringBuilder("Vlaky:");
        for (Train t : trains.values()) {
            b.append("\n  ").append(t.type).append(' ').append(t.number).append(' ').append(t.time).append(' ')
                .append(t.dest);
            if (t.platform > 0) b.append(" N").append(t.platform).append(" K").append(t.track);
            if (t.cancelAt > 0) b.append(" ZRUSENY");
        }
        b.append("\nStanice:");
        for (Map.Entry<Integer, String> s : stations.entrySet()) {
            b.append("  ").append(s.getKey()).append('=').append(s.getValue());
        }
        b.append("\nTabule:");
        for (String l : labels) b.append(' ').append(l.startsWith("N") ? "Nast" : "Kol").append(l.substring(1));
        return b.toString();
    }

    /** Radenie "Loko,1.1,2.2,Rest.3" -> dvojice {text, druh: L, 1, 2, R alebo ""}. */
    public static List<String[]> cars(String cars) {
        List<String[]> out = new ArrayList<String[]>();
        for (String raw : cars.split(",")) {
            String c = raw.trim();
            while (c.endsWith(".")) c = c.substring(0, c.length() - 1);
            if (c.length() == 0) continue;
            String low = c.toLowerCase();
            if (low.startsWith("lok")) out.add(new String[] { "L", "L" });
            else if (low.startsWith("rest")) out.add(new String[] { c.substring(4).replace(".", "").trim(), "R" });
            else if (c.matches("[0-9]+\\.[12]")) {
                int dot = c.indexOf('.');
                out.add(new String[] { c.substring(0, dot), c.substring(dot + 1) });
            } else out.add(new String[] { c, "" });
        }
        return out;
    }

    /** Ulozenie: kazdy zaznam je pole retazcov. */
    public List<String[]> save() {
        List<String[]> out = new ArrayList<String[]>();
        for (Map.Entry<Integer, String> s : stations.entrySet()) {
            out.add(new String[] { "S", String.valueOf(s.getKey()), s.getValue() });
        }
        for (String l : labels) out.add(new String[] { "L", l });
        for (Train t : trains.values()) {
            out.add(new String[] { "T", t.number, t.carrier, t.type, t.color, t.dest, t.via, t.time, t.cars,
                "" + t.platform, t.track, "" + t.delay, "" + t.ready, "" + t.board, "" + t.departAt,
                "" + t.cancelAt });
        }
        for (Map.Entry<String, String[]> d : designs.entrySet()) {
            String[] v = d.getValue();
            out.add(new String[] { "D", d.getKey(), v[0], v[1], v[2], v[3], v[4] });
        }
        return out;
    }

    public void load(String[] r) {
        if (r.length == 7 && r[0].equals("D")) {
            designs.put(r[1], new String[] { r[2], r[3], r[4], r[5], r[6] });
            return;
        }
        if (r.length == 3 && r[0].equals("S")) stations.put(number(r[1], 9999), r[2]);
        else if (r.length == 2 && r[0].equals("L")) labels.add(r[1]);
        else if (r.length == 16 && r[0].equals("T")) {
            Train t = new Train();
            t.number = r[1]; t.carrier = r[2]; t.type = r[3]; t.color = r[4]; t.dest = r[5]; t.via = r[6];
            t.time = r[7]; t.cars = r[8];
            t.platform = Integer.parseInt(r[9]);
            t.track = t.platform > 0 ? r[10] : "";
            t.delay = Integer.parseInt(r[11]);
            t.ready = Boolean.parseBoolean(r[12]);
            t.board = Boolean.parseBoolean(r[13]);
            t.departAt = Long.parseLong(r[14]);
            t.cancelAt = Long.parseLong(r[15]);
            trains.put(t.number, t);
        }
    }

    private static int number(String s, int max) {
        if (!s.matches("[0-9]{1,6}")) return -1;
        int v = Integer.parseInt(s);
        return v <= max ? v : -1;
    }

    private static String clean(String s) {
        s = s.replaceAll("[\\p{Cntrl}§]", " ").trim();
        return s.length() > 60 ? s.substring(0, 60) : s;
    }
}
