package sk.x4yl0n.railcatenary.core;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

/** Elektrickove linky, konecne, typy a zastavky jedneho pocitaca. Casy su v milisekundach. */
public final class TramSystem {
    public static final int MAX_ROWS = 5, MAX_ITEMS = 100;
    private static final Pattern LINE = Pattern.compile("[A-Z]?([1-9][0-9]?|100)|[A-Z]");
    private static final Pattern CODE = Pattern.compile("[A-Za-z0-9]{1,3}");

    private static final class Line {
        int vehicles, max, endA, endB, type, headway = 300;
        long stopUntil, noticeUntil;
    }

    private static final class Stop {
        String name, line, platform, previous = "";
        int dest, travel;
        long nextAt;
    }

    private final Map<Integer, String> terminals = new LinkedHashMap<Integer, String>();
    private final Map<Integer, boolean[]> types = new LinkedHashMap<Integer, boolean[]>();
    private final Map<String, Line> lines = new LinkedHashMap<String, Line>();
    private final Map<String, Stop> stops = new LinkedHashMap<String, Stop>();

    /** "Hlavni-Nadrazi.1.A" -> {nazov, linka, nastupiste}, alebo null. */
    public static String[] parseName(String text) {
        if (text == null) return null;
        String[] p = text.trim().split("\\.");
        if (p.length != 3) return null;
        String name = clean(p[0].replace('-', ' ')), line = p[1].trim().toUpperCase(), platform = p[2].trim()
            .toUpperCase();
        if (name.length() == 0 || !LINE.matcher(line).matches() || !platform.matches("[A-Z]")) return null;
        return new String[] { name, line, platform };
    }

    /** Zaregistruje zastavku z renameru a vrati jej kod; taken su kody pouzite inde. */
    public String register(String name, String line, String platform, Set<String> taken) {
        if (!lines.containsKey(line)) return "Chyba: linka " + line + " neexistuje.";
        for (Map.Entry<String, Stop> e : stops.entrySet()) {
            Stop s = e.getValue();
            if (s.name.equals(name) && s.line.equals(line) && s.platform.equals(platform)) return e.getKey();
        }
        if (stops.size() >= MAX_ITEMS * 5) return "Chyba: prilis vela zastavok.";
        String code = null;
        for (int n = 1; code == null; n++) {
            String c = "" + (char) ('A' + n / 100) + (n % 100 / 10) + (n % 10);
            if (!stops.containsKey(c) && !taken.contains(c)) code = c;
        }
        Stop s = new Stop();
        s.name = name;
        s.line = line;
        s.platform = platform;
        Line l = lines.get(line);
        s.dest = platform.equals("A") ? l.endB : l.endA;
        stops.put(code, s);
        return code;
    }

    public Set<String> codes() { return stops.keySet(); }

    public String execute(long now, String... a) {
        if (a.length < 2) return "Chyba: neuplny prikaz.";
        for (int i = 0; i < a.length; i++) a[i] = clean(a[i]);
        String op = a[0];
        if (op.equals("terminal") && a.length == 3) {
            int id = number(a[2], 9999);
            if (id < 1 || a[1].length() == 0) return "Chyba: zadajte meno a ID.";
            if (terminals.size() >= MAX_ITEMS && !terminals.containsKey(id)) return "Chyba: prilis vela konecnych.";
            terminals.put(id, a[1]);
            return "Konecna " + id + " = " + a[1];
        }
        if (op.equals("delterminal")) {
            int id = number(a[1], 9999);
            for (Line l : lines.values()) if (l.endA == id || l.endB == id) return "Chyba: konecnu pouziva linka.";
            return terminals.remove(id) != null ? "Konecna zmazana." : "Chyba: konecna neexistuje.";
        }
        if (op.equals("type") && a.length == 6) {
            int id = number(a[1], 999);
            if (id < 1) return "Chyba: ID typu 1-999.";
            if (types.size() >= MAX_ITEMS && !types.containsKey(id)) return "Chyba: prilis vela typov.";
            types.put(id, new boolean[] { yes(a[2]), yes(a[3]), yes(a[4]), yes(a[5]) });
            return "Typ " + id + " ulozeny.";
        }
        if (op.equals("deltype")) {
            int id = number(a[1], 999);
            for (Line l : lines.values()) if (l.type == id) return "Chyba: typ pouziva linka.";
            return types.remove(id) != null ? "Typ zmazany." : "Chyba: typ neexistuje.";
        }
        if (op.equals("line") && a.length == 7) return addLine(a);
        if (op.equals("stop") && a.length == 5) return setStop(a);
        Line l = lines.get(a[1].toUpperCase());
        if (l == null) return "Chyba: linka " + a[1] + " neexistuje.";
        String code = a[1].toUpperCase();
        if (op.equals("delline")) {
            lines.remove(code);
            for (java.util.Iterator<Stop> it = stops.values().iterator(); it.hasNext();) {
                if (it.next().line.equals(code)) it.remove();
            }
            return "Linka " + code + " zmazana.";
        }
        if (op.equals("crmt") && a.length == 3) {
            int seconds = time(a[2]);
            if (seconds < 1) return "Chyba: rozostup zadajte ako MM:SS.";
            l.headway = seconds;
            return "Rozostup linky " + code + ": " + a[2];
        }
        if (op.equals("incident") && a.length == 4) {
            int minutes = number(a[3], 999);
            if (minutes < 0) return "Chyba: minuty 0-999.";
            long until = minutes == 0 ? 0 : now + minutes * 60000L;
            l.stopUntil = yes(a[2]) ? until : 0;
            l.noticeUntil = yes(a[2]) ? 0 : until;
            return minutes == 0 ? "Mimoriadnost zrusena." : "Mimoriadnost na linke " + code + " nastavena.";
        }
        return "Chyba: neznamy prikaz.";
    }

    private String addLine(String[] a) {
        String code = a[1].toUpperCase();
        if (!LINE.matcher(code).matches()) return "Chyba: linka 1-100, pripadne s pismenom (N5, B3).";
        Line l = new Line();
        l.vehicles = number(a[2], 100);
        l.max = number(a[3], 100);
        l.endA = number(a[4], 9999);
        l.endB = number(a[5], 9999);
        l.type = a[6].length() == 0 ? 0 : number(a[6], 999);
        if (l.vehicles < 1 || l.max < 1) return "Chyba: pocet vozidiel a maximum 1-100.";
        if (!terminals.containsKey(l.endA) || !terminals.containsKey(l.endB)) return "Chyba: konecna neexistuje.";
        if (l.type != 0) {
            boolean[] t = types.get(l.type);
            if (t == null) return "Chyba: typ neexistuje.";
            // nahradny typ = B, nocny = N
            if (t[3] && code.matches("[0-9]+")) code = "N" + code;
            else if (t[2] && code.matches("[0-9]+")) code = "B" + code;
        }
        if (lines.containsKey(code)) return "Chyba: linka " + code + " uz existuje.";
        if (lines.size() >= MAX_ITEMS) return "Chyba: prilis vela liniek.";
        lines.put(code, l);
        return "Linka " + code + " vytvorena.";
    }

    /** stop: kod, kod predchadzajucej, MM:SS od nej, ID cielovej konecnej. */
    private String setStop(String[] a) {
        Stop s = stops.get(a[1].toUpperCase());
        if (s == null) return "Chyba: zastavka " + a[1] + " neexistuje.";
        String previous = a[2].toUpperCase();
        if (previous.length() > 0 && (!CODE.matcher(previous).matches() || !stops.containsKey(previous)
            || previous.equals(a[1].toUpperCase()))) return "Chyba: predchadzajuca zastavka neexistuje.";
        int travel = a[3].length() == 0 ? 0 : time(a[3]);
        if (travel < 0) return "Chyba: cas zadajte ako MM:SS.";
        if (a[4].length() > 0) {
            int dest = number(a[4], 9999);
            if (!terminals.containsKey(dest)) return "Chyba: konecna neexistuje.";
            s.dest = dest;
        }
        s.previous = previous;
        s.travel = travel;
        return "Zastavka " + a[1].toUpperCase() + " ulozena.";
    }

    /** Vodic odisiel zo zastavky. */
    public String exit(long now, String code) {
        code = code.toUpperCase();
        Stop s = stops.get(code);
        if (s == null) return "Chyba: zastavka " + code + " neexistuje.";
        Line l = lines.get(s.line);
        s.nextAt = now + l.headway * 1000L;
        for (Stop next : stops.values()) {
            if (next.previous.equals(code) && next.line.equals(s.line)) next.nextAt = now + next.travel * 1000L;
        }
        return "Linka " + s.line + " odisla z " + s.name + " " + s.platform;
    }

    /**
     * Riadky tabule, najviac 5: linka, ciel, sekundy do prichodu, sekundy za prvym spojom linky, bezbarierova 0/1,
     * klimatizacia 0/1. null = prevadzka zastavena, tabula je vypnuta.
     */
    public List<String[]> board(String name, String platform, long now) {
        List<String[]> out = new ArrayList<String[]>();
        for (Stop s : stops.values()) {
            if (!s.name.equals(name) || !s.platform.equals(platform)) continue;
            Line l = lines.get(s.line);
            if (l.stopUntil > now) return null;
            boolean[] t = types.get(l.type);
            long first = Math.max(0, (s.nextAt - now + 999) / 1000);
            for (int i = 0; i < Math.min(MAX_ROWS, Math.min(l.vehicles, l.max)); i++) {
                String dest = terminals.get(s.dest);
                out.add(new String[] { s.line, dest == null ? "" : dest, String.valueOf(first + (long) i * l.headway),
                    String.valueOf((long) i * l.headway), t != null && t[0] ? "1" : "0",
                    t != null && t[1] ? "1" : "0" });
            }
        }
        Collections.sort(out, new Comparator<String[]>() {
            public int compare(String[] x, String[] y) {
                return Long.valueOf(x[2]).compareTo(Long.valueOf(y[2]));
            }
        });
        return out.size() > MAX_ROWS ? new ArrayList<String[]>(out.subList(0, MAX_ROWS)) : out;
    }

    /** Text o mimoriadnosti pre tabulu. */
    public String notice(String name, String platform, long now) {
        for (Stop s : stops.values()) {
            if (s.name.equals(name) && s.platform.equals(platform) && lines.get(s.line).noticeUntil > now) {
                return "Mimoriadnost v premavke linky " + s.line + ", prosime o strpenie.";
            }
        }
        return "";
    }

    /** Ukonci uplynute mimoriadnosti. @return true ak sa tabule maju obnovit. */
    public boolean tick(long now) {
        boolean changed = false;
        for (Line l : lines.values()) {
            if (l.stopUntil > 0 && l.stopUntil <= now) {
                l.stopUntil = 0;
                changed = true;
            }
            if (l.noticeUntil > 0 && l.noticeUntil <= now) {
                l.noticeUntil = 0;
                changed = true;
            }
        }
        return changed;
    }

    public String summary() {
        StringBuilder b = new StringBuilder("Konecne:");
        for (Map.Entry<Integer, String> t : terminals.entrySet()) {
            b.append("  ").append(t.getKey()).append('=').append(t.getValue());
        }
        b.append("\nTypy:");
        for (Map.Entry<Integer, boolean[]> t : types.entrySet()) {
            boolean[] v = t.getValue();
            b.append("  ").append(t.getKey()).append(v[0] ? " bezbar." : "").append(v[1] ? " klima" : "")
                .append(v[2] ? " nahradna" : "").append(v[3] ? " nocna" : "");
        }
        b.append("\nLinky:");
        for (Map.Entry<String, Line> e : lines.entrySet()) {
            Line l = e.getValue();
            b.append("  ").append(e.getKey()).append(" (").append(l.endA).append('-').append(l.endB).append(", ")
                .append(l.headway / 60).append(':').append(l.headway % 60 < 10 ? "0" : "").append(l.headway % 60)
                .append(')');
        }
        for (Map.Entry<String, Stop> e : stops.entrySet()) {
            Stop s = e.getValue();
            b.append("\n  ").append(e.getKey()).append(": ").append(s.name).append(" linka ").append(s.line)
                .append(' ').append(s.platform);
            if (s.previous.length() > 0) b.append(" po ").append(s.previous).append(' ').append(s.travel).append(" s");
        }
        return b.toString();
    }

    public List<String[]> save() {
        List<String[]> out = new ArrayList<String[]>();
        for (Map.Entry<Integer, String> t : terminals.entrySet()) {
            out.add(new String[] { "K", "" + t.getKey(), t.getValue() });
        }
        for (Map.Entry<Integer, boolean[]> t : types.entrySet()) {
            boolean[] v = t.getValue();
            out.add(new String[] { "Y", "" + t.getKey(), "" + v[0], "" + v[1], "" + v[2], "" + v[3] });
        }
        for (Map.Entry<String, Line> e : lines.entrySet()) {
            Line l = e.getValue();
            out.add(new String[] { "L", e.getKey(), "" + l.vehicles, "" + l.max, "" + l.endA, "" + l.endB,
                "" + l.type, "" + l.headway, "" + l.stopUntil, "" + l.noticeUntil });
        }
        for (Map.Entry<String, Stop> e : stops.entrySet()) {
            Stop s = e.getValue();
            out.add(new String[] { "S", e.getKey(), s.name, s.line, s.platform, s.previous, "" + s.dest,
                "" + s.travel, "" + s.nextAt });
        }
        return out;
    }

    public void load(String[] r) {
        if (r.length == 3 && r[0].equals("K")) terminals.put(Integer.parseInt(r[1]), r[2]);
        else if (r.length == 6 && r[0].equals("Y")) {
            types.put(Integer.parseInt(r[1]), new boolean[] { Boolean.parseBoolean(r[2]),
                Boolean.parseBoolean(r[3]), Boolean.parseBoolean(r[4]), Boolean.parseBoolean(r[5]) });
        } else if (r.length == 10 && r[0].equals("L")) {
            Line l = new Line();
            l.vehicles = Integer.parseInt(r[2]);
            l.max = Integer.parseInt(r[3]);
            l.endA = Integer.parseInt(r[4]);
            l.endB = Integer.parseInt(r[5]);
            l.type = Integer.parseInt(r[6]);
            l.headway = Integer.parseInt(r[7]);
            l.stopUntil = Long.parseLong(r[8]);
            l.noticeUntil = Long.parseLong(r[9]);
            lines.put(r[1], l);
        } else if (r.length == 9 && r[0].equals("S") && lines.containsKey(r[3])) {
            Stop s = new Stop();
            s.name = r[2];
            s.line = r[3];
            s.platform = r[4];
            s.previous = r[5];
            s.dest = Integer.parseInt(r[6]);
            s.travel = Integer.parseInt(r[7]);
            s.nextAt = Long.parseLong(r[8]);
            stops.put(r[1], s);
        }
    }

    private static boolean yes(String s) { return s.equalsIgnoreCase("ANO") || s.equalsIgnoreCase("ÁNO"); }

    /** "MM:SS" na sekundy, inak -1. */
    static int time(String s) {
        if (!s.matches("[0-9]{1,3}:[0-5][0-9]")) return -1;
        int colon = s.indexOf(':');
        return Integer.parseInt(s.substring(0, colon)) * 60 + Integer.parseInt(s.substring(colon + 1));
    }

    private static int number(String s, int max) {
        if (!s.matches("[0-9]{1,6}")) return -1;
        int v = Integer.parseInt(s);
        return v <= max ? v : -1;
    }

    private static String clean(String s) {
        s = s.replaceAll("[\\p{Cntrl}§]", " ").trim();
        return s.length() > 40 ? s.substring(0, 40) : s;
    }
}
