package sk.x4yl0n.railcatenary.core;

public enum WireType {
    // nazov, max. dlzka (bloky), priehyb (bloky), hrubka ciary, farba RGB
    DOUBLE_CONTACT("Trolejove vedenie so zavesmi", 64, 0.0, 2.0f, 0x6B4A2B),
    SINGLE("Jednoduchy vodic", 64, 0.4, 2.0f, 0x505050),
    JUMPER("Prepojovaci kabel", 16, 0.8, 2.5f, 0x202020),
    FEEDER("Napajaci kabel", 48, 1.0, 3.5f, 0x101010);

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

    public static WireType byIndex(int i) {
        WireType[] v = values();
        return i >= 0 && i < v.length ? v[i] : SINGLE;
    }
}
