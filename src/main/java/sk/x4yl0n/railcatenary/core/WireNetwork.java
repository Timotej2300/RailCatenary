package sk.x4yl0n.railcatenary.core;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;

/** Zoznam vodicov jednej dimenzie. Nezavisly od chunkov aj od Minecraftu. */
public final class WireNetwork {
    public static final int MAX_WIRES = 10000;

    public enum Result { OK, SAME_POINT, TOO_LONG, DUPLICATE, LIMIT }

    private final List<Wire> wires = new ArrayList<Wire>();

    public Result add(Wire w) {
        if (w.length() == 0) return Result.SAME_POINT;
        if (w.length() > w.type.maxLength) return Result.TOO_LONG;
        for (Wire o : wires) if (o.sameEnds(w)) return Result.DUPLICATE;
        if (wires.size() >= MAX_WIRES) return Result.LIMIT;
        wires.add(w);
        return Result.OK;
    }

    public int removeAt(int x, int y, int z) {
        int n = 0;
        for (Iterator<Wire> it = wires.iterator(); it.hasNext();) {
            if (it.next().touches(x, y, z)) {
                it.remove();
                n++;
            }
        }
        return n;
    }

    public void remove(Wire w) { wires.remove(w); }

    public void clear() { wires.clear(); }

    public List<Wire> all() { return Collections.unmodifiableList(wires); }
}
