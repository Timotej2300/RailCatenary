package sk.x4yl0n.railcatenary.core;

/** Nastavenia konzoly ako pole cisel: rovnaky tvar v predmete, bloku aj pakete. */
public final class ArmSettings {
    /** Indexy. SIDE 0 = LEFT, 1 = RIGHT. */
    public static final int LENGTH = 0, HEIGHT = 1, STAGGER = 2, SIDE = 3, ARM_LENGTH = 4, ARM_TYPE = 5,
        INSULATOR = 6, CABLE = 7, COUNT = 8;
    private static final int[] MIN = { 5, 1, 0, 0, 5, 0, 0, 1 };
    private static final int[] MAX = { 50, 6, 5, 1, 20, 2, 2, 5 };
    private static final int[] DEFAULT = { 30, 3, 2, 0, 10, 0, 0, 3 };

    public static int[] defaults() { return DEFAULT.clone(); }

    /** Chybajuce hodnoty doplni predvolbou, ostatne oreze do rozsahu. */
    public static int[] clean(int[] in) {
        int[] out = defaults();
        for (int i = 0; in != null && i < Math.min(in.length, COUNT); i++) {
            out[i] = Math.max(MIN[i], Math.min(MAX[i], in[i]));
        }
        return out;
    }

    /** Nastavenia do verzie 0.0.16 mali vzdialenost v celych blokoch, teraz je v desatinach. */
    public static int[] upgrade(int[] old) {
        if (old == null || old.length == 0) return defaults();
        int[] copy = old.clone();
        copy[LENGTH] *= 10;
        return clean(copy);
    }

    /** Vychylenie drotu od osi so znamienkom podla strany. */
    public static int signedStagger(int[] s) { return s[SIDE] == 0 ? s[STAGGER] : -s[STAGGER]; }
}
