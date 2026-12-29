package sk.x4yl0n.railcatenary.client;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.Gui;

import org.lwjgl.opengl.GL11;

import sk.x4yl0n.railcatenary.board.TileBoard;

/** Elektrickova tabula: nazov zastavky a najviac 5 spojov oranzovymi pismenami. */
final class TramScreen {

    private static final int AMBER = 0xFFB000;

    private final FontRenderer font;

    TramScreen(FontRenderer font) {
        this.font = font;
    }

    void draw(TileBoard data, int w, int h) {
        Gui.drawRect(1, 1, w - 1, h - 1, data.off ? 0xFF000000 : 0xFF2B3038);
        GL11.glTranslatef(0F, 0F, 0.2F);
        if (data.off) return;
        Gui.drawRect(3, 2, w - 3, 14, 0xFF000000);
        GL11.glTranslatef(0F, 0F, 0.2F);
        String title = data.title.length() > 0 ? data.title : "Zastavka";
        font.drawString(font.trimStringToWidth(title, w - 10), Math.max(5, (w - font.getStringWidth(title)) / 2), 4,
            0xFFFFFF);
        List<String[]> rows = new ArrayList<String[]>();
        for (String row : data.rows) {
            String[] f = row.split("\t", -1);
            if (f.length == 6) rows.add(f);
        }
        Gui.drawRect(3, 15, w - 3, h - 2, 0xFF0A0A0A);
        GL11.glTranslatef(0F, 0F, 0.2F);
        boolean notice = data.notice.length() > 0;
        int step = Math.max(9, Math.min(11, (h - 18) / 5)), y = 17, limit = notice ? 4 : 5;
        long passed = (System.currentTimeMillis() - data.received) / 1000;
        long first = rows.isEmpty() ? 0 : number(rows.get(0)[2]);
        long shift = Math.min(passed, first); // prva elektricka caka na /rc tram exit
        for (int i = 0; i < Math.min(limit, rows.size()) && y + 8 <= h; i++) {
            String[] f = rows.get(i);
            long seconds = number(f[2]) - shift;
            String time = seconds < 60 ? "<1 min" : seconds / 60 + " min";
            int timeX = w - 6 - font.getStringWidth(time);
            text(f[0], 6, y, 22);
            text(f[1], 30, y, timeX - 52);
            if (f[4].equals("1")) wheelchair(timeX - 20, y);
            if (f[5].equals("1")) snowflake(timeX - 10, y);
            text(time, timeX, y, w);
            y += step;
        }
        if (notice && y + 8 <= h) scroll(data.notice, w, y);
    }

    private void scroll(String s, int w, int y) {
        String loop = s + "      ";
        int start = (int) (System.currentTimeMillis() / 150 % loop.length());
        text(loop.substring(start) + loop, 6, y, w - 12);
    }

    private static long number(String s) {
        return s.matches("[0-9]{1,9}") ? Long.parseLong(s) : 0;
    }

    private void text(String s, int x, int y, int max) {
        font.drawString(font.trimStringToWidth(s, Math.max(0, max)), x, y, AMBER);
    }

    private static void wheelchair(int x, int y) {
        dot(x + 3, y, 2, 2);
        dot(x + 3, y + 2, 1, 3);
        dot(x + 3, y + 4, 4, 1);
        dot(x + 6, y + 4, 1, 3);
        dot(x + 1, y + 3, 1, 4);
        dot(x + 2, y + 7, 3, 1);
    }

    private static void snowflake(int x, int y) {
        dot(x + 3, y, 1, 7);
        dot(x, y + 3, 7, 1);
        dot(x + 1, y + 1, 1, 1);
        dot(x + 5, y + 1, 1, 1);
        dot(x + 1, y + 5, 1, 1);
        dot(x + 5, y + 5, 1, 1);
    }

    private static void dot(int x, int y, int w, int h) {
        Gui.drawRect(x, y, x + w, y + h, 0xFF000000 | AMBER);
    }
}
