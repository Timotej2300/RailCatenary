package sk.x4yl0n.railcatenary.core;

/** Nemenne spojenie dvoch konektorov. */
public final class Wire {
    public final int x1, y1, z1, x2, y2, z2;
    public final WireType type;

    public final double sag;
    /** Ktora konzola v bloku (0 alebo 1) na oboch koncoch. */
    public int arm1, arm2;
    /** Live vodic sa moze pretrhnut; broken su bity z Faults. */
    public boolean live;
    public int broken;
    public final int color;
    public final float width;

    public Wire(int x1, int y1, int z1, int x2, int y2, int z2, WireType type) {
        this(x1, y1, z1, x2, y2, z2, type, -1, -1, -1);
    }

    /** Zaporna hodnota znamena predvolbu typu. */
    public Wire(int x1, int y1, int z1, int x2, int y2, int z2, WireType type, double sag, int color, float width) {
        this.sag = sag >= 0 ? Math.min(sag, 4) : type.sag;
        this.color = color >= 0 ? color & 0xFFFFFF : type.color;
        this.width = width >= 0 ? Math.max(1, Math.min(width, 8)) : type.width;
        this.x1 = x1; this.y1 = y1; this.z1 = z1;
        this.x2 = x2; this.y2 = y2; this.z2 = z2;
        this.type = type;
    }

    public Wire arms(int first, int second) {
        arm1 = first;
        arm2 = second;
        return this;
    }

    public double length() {
        double dx = (double) x2 - x1, dy = (double) y2 - y1, dz = (double) z2 - z1;
        return Math.sqrt(dx * dx + dy * dy + dz * dz);
    }

    public boolean touches(int x, int y, int z) {
        return (x1 == x && y1 == y && z1 == z) || (x2 == x && y2 == y && z2 == z);
    }

    /** Rovnaka dvojica konektorov bez ohladu na smer a typ. */
    public boolean sameEnds(Wire o) {
        if (!o.touches(x1, y1, z1) || !o.touches(x2, y2, z2)) return false;
        boolean same = o.x1 == x1 && o.y1 == y1 && o.z1 == z1;
        return arm1 == (same ? o.arm1 : o.arm2) && arm2 == (same ? o.arm2 : o.arm1);
    }

    /** Bod na vodici, t v <0,1>, relativne k stredu prveho konektora. Priehyb je parabola. */
    public double[] point(double t) {
        return new double[] { (x2 - x1) * t, (y2 - y1) * t - 4 * sag * t * (1 - t), (z2 - z1) * t };
    }
}
