package sk.x4yl0n.railcatenary.core;

public enum WireType {
    // nazov, max. dlzka (bloky), priehyb (bloky), hrubka (1-8), farba RGB
    // poradie sa uklada do sveta, nove typy iba na koniec
    DOUBLE_CONTACT("Trolejove vedenie so zavesmi", 64, 0.0, 3.0f, 0x111111),
    SINGLE("Jednoduchy vodic", 64, 0.4, 2.0f, 0x222222),
    JUMPER("Prepojovaci kabel", 16, 0.8, 2.0f, 0x151515),
    FEEDER("Napajaci kabel", 48, 1.0, 4.0f, 0x0A0A0A),
    TENSION("Napinacie lano", 16, 0.0, 3.0f, 0x333333);

    public final String label;
    public final int maxLength;
    public final double sag;
    public final float width;
    public final int color;

    WireType(String label, int maxLength, double sag, float width, int color) {
        this.label = label;
        this.maxLength = maxLength;
        this.sag = sag;
        this.width = width;
        this.color = color;
    }

    /** Typy, ktore hrac prepina; TENSION sa vyberie samo pri napinadle. */
    public static final int SELECTABLE = 4;

    public static WireType byIndex(int i) {
        WireType[] v = values();
        return i >= 0 && i < v.length ? v[i] : SINGLE;
    }
}
