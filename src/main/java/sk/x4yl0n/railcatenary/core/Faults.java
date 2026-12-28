package sk.x4yl0n.railcatenary.core;

import java.util.HashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Set;

/** Pretrhnute vedenie a useky elektroskrin. Uzol je blok a cislo ramena. */
public final class Faults {
    /** Bity Wire.broken. */
    public static final int BROKEN = 1, HALF_A = 2, HALF_B = 4;

    public interface Cabinets {
        boolean at(int x, int y, int z);
    }

    public static boolean trolley(WireType t) {
        return t == WireType.DOUBLE_CONTACT || t == WireType.CONTACT;
    }

    /**
     * Skrine, ktorych usek obsahuje dany vodic. Usek konci na uzle, kde je pripojena dalsia skrina.
     *
     * @return pozicie skrin ako "x,y,z"
     */
    public static Set<String> cabinetsFor(List<Wire> wires, Wire broken, Cabinets cabinets) {
        Set<String> found = new HashSet<String>(), seen = new HashSet<String>();
        LinkedList<String> queue = new LinkedList<String>();
        queue.add(node(broken, true));
        queue.add(node(broken, false));
        while (!queue.isEmpty()) {
            String node = queue.removeFirst();
            if (!seen.add(node)) continue;
            boolean boundary = false;
            for (Wire w : wires) { // privody zo skrin v tomto uzle
                if (node.equals(node(w, true)) && cabinets.at(w.x2, w.y2, w.z2)) {
                    found.add(w.x2 + "," + w.y2 + "," + w.z2);
                    boundary = true;
                }
                if (node.equals(node(w, false)) && cabinets.at(w.x1, w.y1, w.z1)) {
                    found.add(w.x1 + "," + w.y1 + "," + w.z1);
                    boundary = true;
                }
            }
            if (boundary) continue;
            for (Wire w : wires) {
                if (!trolley(w.type) || w.broken != 0) continue;
                if (node.equals(node(w, true))) queue.add(node(w, false));
                if (node.equals(node(w, false))) queue.add(node(w, true));
            }
        }
        return found;
    }

    private static String node(Wire w, boolean first) {
        return first ? w.x1 + "," + w.y1 + "," + w.z1 + "#" + w.arm1 : w.x2 + "," + w.y2 + "," + w.z2 + "#" + w.arm2;
    }

    /** Zvesi polovice pretrhnutych vodicov na danom bode; bez oboch polovic vodic zmizne. */
    public static int repair(WireNetwork network, int x, int y, int z) {
        int n = 0;
        for (Wire w : new java.util.ArrayList<Wire>(network.all())) {
            if (w.broken == 0 || !w.touches(x, y, z)) continue;
            int bit = w.x1 == x && w.y1 == y && w.z1 == z ? HALF_A : HALF_B;
            if ((w.broken & bit) != 0) continue;
            w.broken |= bit;
            n++;
            if ((w.broken & (HALF_A | HALF_B)) == (HALF_A | HALF_B)) network.remove(w);
        }
        return n;
    }
}
