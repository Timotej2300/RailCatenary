package sk.x4yl0n.railcatenary.client;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.Gui;

import org.lwjgl.opengl.GL11;

import sk.x4yl0n.railcatenary.board.TileBoard;
import sk.x4yl0n.railcatenary.core.StationSystem;

/** Obraz tabul dispecerskeho pocitaca: odchodova, nastupistna a kolajova. */
final class SystemScreen {

    private static final int[] TYPE_COLORS = { 0xE8C500, 0x2E9E4F, 0x2458C8, 0xD02828 };
    private static final int WHITE = 0xFFFFFF, DIM = 0xC8D4FF, YELLOW = 0xFFDD33;

    private final FontRenderer font;

    SystemScreen(FontRenderer font) {
        this.font = font;
    }

    void draw(TileBoard data, int w, int h) {
        List<String[]> rows = new ArrayList<String[]>();
        for (String row : data.rows) {
            String[] f = row.split("\t", -1);
            if (f.length == 12) rows.add(f);
        }
        if (data.label.length() == 0) departures(rows, w, h);
        else single(data.label, rows, w, h);
    }

    private void departures(List<String[]> rows, int w, int h) {
        Gui.drawRect(1, 1, w - 1, 22, 0xFF081F66);
        big("O D J E Z D", w / 2 - font.getStringWidth("O D J E Z D") * 7 / 10, 3, 1.4F, WHITE);
        int time = w - 82, platform = w - 50, track = w - 32;
        text("Vlak", 4, 13, 30, DIM);
        text("Cieľová stanica / cez", 66, 13, time - 70, DIM);
        text("Čas", time, 13, 30, DIM);
        text("Nást", platform - 6, 13, 24, DIM);
        text("Koľaj", track, 13, 30, DIM);
        int y = 25;
        for (String[] f : rows) {
            if (y + 19 > h) break;
            boolean cancelled = f[10].equals("Z");
            badge(f, 2, y);
            text(f[2], 30, y + 1, 36, WHITE);
            text(f[3], 30, y + 10, 36, DIM);
            text(f[4], 66, y + 1, time - 70, WHITE);
            text(cancelled ? "ZRUŠENÝ" : via(f[5]), 66, y + 10, time - 70, cancelled ? YELLOW : DIM);
            if (visible(f)) text(f[6], time, y + 1, 30, WHITE);
            if (f[9].length() > 0 && !cancelled) text("+" + f[9], time, y + 10, 30, YELLOW);
            text(f[7], platform, y + 5, 16, WHITE);
            if (f[8].length() > 0) big(f[8], track + 4, y + 2, 2F, WHITE);
            Gui.drawRect(2, y + 19, w - 2, y + 20, 0x50FFFFFF);
            y += 21;
        }
    }

    /** Nastupiste (N) alebo kolaj (K): najblizsi vlak s velkym cislom. */
    private void single(String label, List<String[]> rows, int w, int h) {
        boolean platform = label.startsWith("N");
        String number = label.substring(1);
        big(number, w - 8 - font.getStringWidth(number) * 3, h - 28, 3F, WHITE);
        text(platform ? "Nást." : "Koľaj", w - 34, h - 38, 32, DIM);
        if (rows.isEmpty()) return;
        String[] f = rows.get(0);
        badge(f, 3, 4);
        text(f[2], 4, 18, 40, WHITE);
        text(f[3], 4, 29, 40, WHITE);
        int room = w - 90;
        text(f[4], 48, 4, room, WHITE);
        boolean cancelled = f[10].equals("Z");
        if (cancelled) text("ZRUŠENÝ", 48, 16, room, YELLOW);
        else if (f[5].length() > 0) text("cez: " + via(f[5]), 48, 16, room, WHITE);
        if (visible(f)) text(f[6], w - 34, 4, 32, WHITE);
        if (f[9].length() > 0 && !cancelled) text("+" + f[9] + "'", w - 34, 15, 32, YELLOW);
        cars(f[11], 48, 30, w - 40);
    }

    private void cars(String radenie, int x, int y, int limit) {
        for (String[] car : StationSystem.cars(radenie)) {
            if (x + 14 > limit) break;
            int color = car[1].equals("L") ? 0xFF222222 : car[1].equals("1") ? 0xFFC9A400
                : car[1].equals("R") ? 0xFFB02020 : 0xFF2E9E4F;
            Gui.drawRect(x, y, x + 13, y + 10, color);
            text(car[0], x + 2, y + 1, 12, WHITE);
            if (car[1].equals("1") || car[1].equals("2")) text(car[1] + ".", x + 3, y + 12, 12, DIM);
            else if (car[1].equals("R")) text("R", x + 3, y + 12, 12, DIM);
            x += 15;
        }
    }

    private void badge(String[] f, int x, int y) {
        Gui.drawRect(x, y, x + 5, y + 11, 0xFFD02828);
        int color = TYPE_COLORS[Math.max(0, Math.min(3, f[1].length() == 1 ? f[1].charAt(0) - '0' : 2))];
        Gui.drawRect(x + 6, y, x + 25, y + 11, 0xFF000000 | color);
        text(f[0], x + 8, y + 2, 17, color == TYPE_COLORS[0] ? 0x000000 : WHITE);
    }

    /** Cez stanice sa striedaju po jednej kazde 3 sekundy. */
    private static String via(String names) {
        if (names.length() == 0) return "";
        String[] all = names.split(",");
        return all[(int) (System.currentTimeMillis() / 3000 % all.length)];
    }

    /** Pripraveny vlak: cas blikne raz za 2 sekundy. */
    private static boolean visible(String[] f) {
        return !f[10].equals("R") || System.currentTimeMillis() % 2000 < 1000;
    }

    private void text(String s, int x, int y, int max, int color) {
        font.drawString(font.trimStringToWidth(s, Math.max(0, max)), x, y, color);
    }

    private void big(String s, int x, int y, float factor, int color) {
        GL11.glPushMatrix();
        GL11.glTranslatef(x, y, 0F);
        GL11.glScalef(factor, factor, 1F);
        font.drawString(s, 0, 0, color);
        GL11.glPopMatrix();
    }
}
