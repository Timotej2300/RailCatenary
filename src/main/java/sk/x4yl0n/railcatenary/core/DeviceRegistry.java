package sk.x4yl0n.railcatenary.core;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

/** Zariadenia a historia RCCS. Stav sa obnovi prehranim ulozenych prikazov. */
public final class DeviceRegistry {
    public static final int MAX_DEVICES = 200, MAX_HISTORY = 50;
    private static final Pattern ID = Pattern.compile("[A-Za-z0-9_-]{1,16}");

    private final Map<String, PowerDevice> devices = new LinkedHashMap<String, PowerDevice>();
    private final LinkedList<String> history = new LinkedList<String>();

    /** @return null pri uspechu, inak dovod odmietnutia. */
    public String execute(String... a) {
        if (a.length < 2 || !ID.matcher(a[1]).matches()) return "Neplatny prikaz alebo ID.";
        String op = a[0], id = a[1];
        if (op.equals("add")) {
            if (devices.containsKey(id)) return "ID uz existuje.";
            if (devices.size() >= MAX_DEVICES) return "Prilis vela zariadeni.";
            if (a.length == 3 && a[2].equals("breaker")) {
                devices.put(id, new PowerDevice(id, PowerDevice.Kind.BREAKER, null));
                return null;
            }
            if (a.length == 4 && a[2].equals("disconnector")) {
                PowerDevice guard = devices.get(a[3]);
                if (guard == null || guard.kind != PowerDevice.Kind.BREAKER) return "Neznamy vypinac: " + a[3];
                devices.put(id, new PowerDevice(id, PowerDevice.Kind.DISCONNECTOR, guard));
                return null;
            }
            return "Pouzitie: add <id> breaker | add <id> disconnector <vypinac>";
        }
        PowerDevice d = devices.get(id);
        if (d == null) return "Nezname zariadenie: " + id;
        String arg = a.length > 2 ? a[2].replaceAll("[\\p{Cntrl}§]", " ") : null;
        if (arg != null && arg.length() > 48) arg = arg.substring(0, 48);
        if (op.equals("loc") && arg != null) { d.location = arg; return null; }
        if (op.equals("tech") && arg != null) { d.technician = ID.matcher(arg).matches() ? arg : null; return null; }
        if (op.equals("on")) return d.close();
        if (op.equals("off")) return d.open();
        if (op.equals("fault") && arg != null) { d.setFault(arg); return null; }
        if (op.equals("repair")) { d.clearFault(); return null; }
        if (op.equals("outage") && arg != null) return d.addOutage(arg) ? null : "Zariadenie najprv vypnite.";
        if (op.equals("endoutage") && arg != null) { d.endOutage(arg); return null; }
        return "Neznamy prikaz.";
    }

    public void log(String entry) {
        history.addFirst(entry);
        while (history.size() > MAX_HISTORY) history.removeLast();
    }

    public List<String> history() { return new ArrayList<String>(history); }

    public List<String> describe() {
        List<String> out = new ArrayList<String>();
        for (PowerDevice d : devices.values()) out.add(d.describe());
        return out;
    }

    /** Stav pre dispecersky nakres, jeden riadok na zariadenie. */
    public String table() {
        StringBuilder b = new StringBuilder();
        for (PowerDevice d : devices.values()) {
            StringBuilder outages = new StringBuilder();
            for (String o : d.outages()) outages.append(o).append(' ');
            b.append(d.id).append('\t').append(d.kind).append('\t').append(d.guard == null ? "" : d.guard.id)
                .append('\t').append(d.isClosed() ? "1" : "0").append('\t').append(orEmpty(d.fault()))
                .append('\t').append(orEmpty(d.technician)).append('\t').append(outages.toString().trim())
                .append('\t').append(orEmpty(d.location)).append('\n');
        }
        return b.toString();
    }

    private static String orEmpty(String s) { return s == null ? "" : s; }

    /** Prikazy, ktorych prehranim vznikne rovnaky stav. */
    public List<String[]> snapshot() {
        List<String[]> out = new ArrayList<String[]>();
        for (PowerDevice d : devices.values()) {
            out.add(d.guard == null
                ? (d.kind == PowerDevice.Kind.BREAKER ? new String[] { "add", d.id, "breaker" } : null)
                : new String[] { "add", d.id, "disconnector", d.guard.id });
        }
        // najprv odpinace (vypinace su este vypnute), potom vypinace, nakoniec blokovania
        for (PowerDevice.Kind k : new PowerDevice.Kind[] { PowerDevice.Kind.DISCONNECTOR, PowerDevice.Kind.BREAKER }) {
            for (PowerDevice d : devices.values()) {
                if (d.kind == k && d.isClosed()) out.add(new String[] { "on", d.id });
            }
        }
        for (PowerDevice d : devices.values()) {
            if (d.fault() != null) out.add(new String[] { "fault", d.id, d.fault() });
            if (d.location != null) out.add(new String[] { "loc", d.id, d.location });
            if (d.technician != null) out.add(new String[] { "tech", d.id, d.technician });
            for (String o : d.outages()) out.add(new String[] { "outage", d.id, o });
        }
        return out;
    }
}
