package sk.x4yl0n.railcatenary.core;

import java.util.HashSet;
import java.util.Set;

/** Vypinac alebo odpinac s bezpecnostnymi blokovaniami (iba herna simulacia). */
public final class PowerDevice {
    public enum Kind { BREAKER, DISCONNECTOR }

    public final String id;
    public final Kind kind;
    /** Pre odpinac: vypinac, ktory musi byt pri manipulacii vypnuty. */
    final PowerDevice guard;
    private final Set<String> outages = new HashSet<String>();
    private String fault;
    private boolean closed;
    String technician;
    String location;

    public PowerDevice(String id, Kind kind, PowerDevice guard) {
        this.id = id;
        this.kind = kind;
        this.guard = guard;
    }

    String fault() { return fault; }

    Set<String> outages() { return outages; }

    public String describe() {
        return id + (closed ? " ZAP" : " VYP") + (technician != null ? " technik " + technician : "") + (fault != null ? " PORUCHA: " + fault : "")
            + (outages.isEmpty() ? "" : " VYLUKA " + outages);
    }

    public boolean isClosed() { return closed; }

    /** @return null pri uspechu, inak dovod odmietnutia. */
    public String close() {
        if (fault != null) return id + ": poruchove blokovanie (" + fault + ")";
        if (!outages.isEmpty()) return id + ": aktivna vyluka " + outages;
        String g = guardCheck();
        if (g != null) return g;
        closed = true;
        return null;
    }

    public String open() {
        String g = guardCheck();
        if (g != null) return g;
        closed = false;
        return null;
    }

    private String guardCheck() {
        if (kind == Kind.DISCONNECTOR && guard != null && guard.closed) {
            return id + ": najprv vypnite " + guard.id;
        }
        return null;
    }

    /** Porucha vypne vypinac; odpinac zostava v aktualnej polohe. */
    public void setFault(String description) {
        fault = description;
        if (kind == Kind.BREAKER) closed = false;
    }

    public void clearFault() { fault = null; }

    /** Vyluku mozno zaviest iba na vypnutom zariadeni. */
    public boolean addOutage(String outageId) {
        if (closed) return false;
        outages.add(outageId);
        return true;
    }

    public void endOutage(String outageId) { outages.remove(outageId); }
}
