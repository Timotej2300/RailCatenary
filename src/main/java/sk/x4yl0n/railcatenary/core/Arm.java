package sk.x4yl0n.railcatenary.core;

/** Geometria nastavitelnej konzoly, suradnice relativne k stredu bloku konzoly. */
public final class Arm {
    private static final int[][] DIRECTIONS = { { 0, 1 }, { -1, 0 }, { 0, -1 }, { 1, 0 } };

    /** u = od stoziara smerom k trati, v = bocne. */
    public static double[] point(int dir, double u, double y, double v) {
        int[] d = DIRECTIONS[dir & 3];
        return new double[] { d[0] * u - d[1] * v, y, d[1] * u + d[0] * v };
    }

    /** Koniec ramena; length v desatinach bloku od strany pri stoziari. */
    public static double tip(int length) { return -0.5 + length / 10.0; }

    /** Uchytenie nosneho lana. height v polovicach bloku. */
    public static double[] top(int dir, int length, int height) {
        return point(dir, tip(length), height / 2.0, 0);
    }

    /** Uchytenie trolejoveho drotu. stagger v desatinach bloku. */
    public static double[] contact(int dir, int length, int stagger) {
        return point(dir, tip(length), 0, stagger / 10.0);
    }

    /** Priehyb nosneho lana: rastie s rozpatim, najviac do polovice vysky zavesu. */
    public static double sag(double gap, double length) { return Math.max(0, Math.min(gap * 0.5, 0.02 * length)); }

    public static int clamp(int v, int min, int max) { return Math.max(min, Math.min(max, v)); }
}
