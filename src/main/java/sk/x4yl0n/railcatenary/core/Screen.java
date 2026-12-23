package sk.x4yl0n.railcatenary.core;

/** Spaja susedne tabule do jedneho displeja (obdlznik od laveho horneho bloku). */
public final class Screen {
    public static final int MAX_W = 8, MAX_H = 6;

    public interface Cells {
        /** Je tabula na pozicii o (right, down) od skumanej? */
        boolean has(int right, int down);
    }

    /** @return {sirka, vyska}, alebo null ak skumany blok nie je lavy horny. */
    public static int[] size(Cells c) {
        if (c.has(-1, 0) || c.has(0, -1)) return null;
        int w = 1, h = 1;
        while (w < MAX_W && c.has(w, 0)) w++;
        while (h < MAX_H && c.has(0, h)) h++;
        return new int[] { w, h };
    }
}
