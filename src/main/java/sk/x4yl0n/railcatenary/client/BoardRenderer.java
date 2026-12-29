package sk.x4yl0n.railcatenary.client;

import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;

import org.lwjgl.opengl.GL11;

import sk.x4yl0n.railcatenary.board.BlockBoard;
import sk.x4yl0n.railcatenary.board.TileBoard;
import sk.x4yl0n.railcatenary.core.Screen;

/** Displej na prednej stene plneho bloku; susedne bloky tvoria jeden obraz. */
public class BoardRenderer extends TileEntitySpecialRenderer {

    /** Smer "doprava" z pohladu divaka pre meta 0..3. */
    private static final int[][] RIGHT = { { 1, 0 }, { 0, 1 }, { -1, 0 }, { 0, -1 } };

    @Override
    public void renderTileEntityAt(TileEntity tile, double x, double y, double z, float partial) {
        if (!(tile.getBlockType() instanceof BlockBoard)) return;
        BlockBoard block = (BlockBoard) tile.getBlockType();
        int meta = tile.getBlockMetadata() & 3;
        face(tile, block, meta, meta, x, y, z);
        if (block.doubleSided) face(tile, block, meta, (meta + 2) & 3, x, y, z);
    }

    private void face(final TileEntity tile, final BlockBoard block, final int meta, int facing, double x, double y,
        double z) {
        final World world = tile.getWorldObj();
        final int[] r = RIGHT[facing];
        int[] size = Screen.size(new Screen.Cells() {

            @Override
            public boolean has(int right, int down) {
                int px = tile.xCoord + r[0] * right, py = tile.yCoord - down, pz = tile.zCoord + r[1] * right;
                return world.getBlock(px, py, pz) == block && (world.getBlockMetadata(px, py, pz) & 3) == meta;
            }
        });
        if (size == null) return;
        TileBoard data = linked((TileBoard) tile, r, size);

        boolean system = data.station.startsWith("~");
        if (block.tram) system = false;
        boolean table = block.rows > 3;
        int w = Math.max(64 * size[0], system ? (data.label.length() == 0 ? 256 : 192) : table ? 220 : 120);
        if (block.tram) w = Math.max(64 * size[0], 200);
        float scale = (float) size[0] / w;
        int h = (int) (size[1] / scale);

        GL11.glPushMatrix();
        GL11.glTranslated(x + 0.5, y + 0.5, z + 0.5);
        GL11.glRotatef(-90F * facing, 0F, 1F, 0F);
        GL11.glTranslatef(-0.5F, 0.5F, 0.503F);
        GL11.glScalef(scale, -scale, scale);
        GL11.glPushAttrib(GL11.GL_ENABLE_BIT);
        GL11.glDisable(GL11.GL_LIGHTING);
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 240F, 240F);
        if (!block.tram) Gui.drawRect(1, 1, w - 1, h - 1, 0xFF000000 | data.background);
        GL11.glTranslatef(0F, 0F, 0.3F);
        if (block.tram) new TramScreen(func_147498_b()).draw(data, w, h);
        else if (system) new SystemScreen(func_147498_b()).draw(data, w, h);
        else if (table) table(data, w, h);
        else next(data, w, h);
        GL11.glPopAttrib();
        GL11.glPopMatrix();
    }

    /** Prvy sparovany blok displeja nesie udaje. */
    private static TileBoard linked(TileBoard origin, int[] r, int[] size) {
        for (int down = 0; down < size[1]; down++) {
            for (int right = 0; right < size[0]; right++) {
                TileEntity t = origin.getWorldObj().getTileEntity(origin.xCoord + r[0] * right,
                    origin.yCoord - down, origin.zCoord + r[1] * right);
                if (t instanceof TileBoard && ((TileBoard) t).station.length() > 0) return (TileBoard) t;
            }
        }
        return origin;
    }

    /** Velka odchodova tabula. */
    private void table(TileBoard data, int w, int h) {
        Gui.drawRect(1, 1, w - 1, 26, 0xFF081F66);
        big(data.title.length() > 0 ? data.title : "O D C H O D Y", 4, 4, 1.4F, 0xFFFFFF);
        int time = w - 90, platform = w - 56, delay = w - 28;
        text("Vlak", 4, 17, 40, 0xC8D4FF);
        text("Cieľová stanica", 46, 17, time - 48, 0xC8D4FF);
        text("Čas", time, 17, 30, 0xC8D4FF);
        text("Nást.", platform, 17, 26, 0xC8D4FF);
        text("Mešk.", delay, 17, 26, 0xC8D4FF);
        boolean notes = System.currentTimeMillis() / 3000 % 2 == 1;
        int y = 29;
        for (String row : data.rows) {
            if (y + 9 > h) break;
            String[] f = row.split("\t", -1);
            if (f.length != 6) continue;
            text(f[0], 4, y, 40, data.text);
            boolean note = notes && f[5].length() > 0;
            text(animate(data, note ? f[5] : f[1]), 46, y, time - 48, note ? 0xFFDD33 : data.text);
            text(f[2], time, y, 32, data.text);
            text(f[3], platform + 6, y, 20, data.text);
            text(f[4], delay + 4, y, 22, 0xFFDD33);
            Gui.drawRect(3, y + 9, w - 3, y + 10, 0x40FFFFFF);
            y += 11;
        }
        if (data.rows.isEmpty()) text("Žiadne odchody", 4, 29, w - 8, data.text);
    }

    /** Nastupistna tabula: najblizsi vlak. */
    private void next(TileBoard data, int w, int h) {
        String[] f = data.rows.isEmpty() ? null : data.rows.get(0).split("\t", -1);
        if (f == null || f.length != 6) {
            text(data.title.length() > 0 ? data.title : "Nástupište", 4, 4, w - 8, data.text);
            return;
        }
        big(f[2], 4, 4, 2F, data.text);
        text(f[0], w - 44, 4, 40, data.text);
        if (f[4].length() > 0) text("+" + f[4] + " min", w - 44, 15, 40, 0xFFDD33);
        big(animate(data, f[1]), 4, 24, Math.min(1.5F, (w - 8F) / Math.max(1, width(f[1]))), data.text);
        text("Nástupište " + f[3], 4, 40, w - 8, data.text);
        if (h >= 60) text(f[5], 4, 51, w - 8, 0xFFDD33);
    }

    private static String animate(TileBoard data, String s) {
        long shown = (System.currentTimeMillis() - data.changed) / 30;
        return s.substring(0, (int) Math.max(0, Math.min(s.length(), shown)));
    }

    private int width(String s) {
        return func_147498_b().getStringWidth(s);
    }

    private void text(String s, int x, int y, int max, int color) {
        FontRenderer font = func_147498_b();
        font.drawString(font.trimStringToWidth(s, Math.max(0, max)), x, y, color);
    }

    private void big(String s, int x, int y, float factor, int color) {
        GL11.glPushMatrix();
        GL11.glTranslatef(x, y, 0F);
        GL11.glScalef(factor, factor, 1F);
        func_147498_b().drawString(s, 0, 0, color);
        GL11.glPopMatrix();
    }
}
