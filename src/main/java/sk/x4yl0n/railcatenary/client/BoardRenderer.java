package sk.x4yl0n.railcatenary.client;

import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.tileentity.TileEntity;

import org.lwjgl.opengl.GL11;

import sk.x4yl0n.railcatenary.board.BlockBoard;
import sk.x4yl0n.railcatenary.board.TileBoard;

public class BoardRenderer extends TileEntitySpecialRenderer {

    private static final float SCALE = 1F / 96F;

    @Override
    public void renderTileEntityAt(TileEntity tile, double x, double y, double z, float partial) {
        if (!(tile.getBlockType() instanceof BlockBoard)) return;
        TileBoard board = (TileBoard) tile;
        BlockBoard block = (BlockBoard) tile.getBlockType();
        int meta = tile.getBlockMetadata() & 3;
        GL11.glPushMatrix();
        GL11.glTranslated(x + 0.5, y + 0.5, z + 0.5);
        GL11.glRotatef(-90F * meta, 0F, 1F, 0F);
        GL11.glPushAttrib(GL11.GL_ENABLE_BIT);
        GL11.glDisable(GL11.GL_LIGHTING);
        face(board, block);
        if (block.doubleSided) {
            GL11.glRotatef(180F, 0F, 1F, 0F);
            face(board, block);
        }
        GL11.glPopAttrib();
        GL11.glPopMatrix();
    }

    private void face(TileBoard board, BlockBoard block) {
        FontRenderer font = func_147498_b();
        int w = (int) (block.panelWidth / SCALE), h = 12 + block.rows * 10;
        GL11.glPushMatrix();
        GL11.glTranslatef(0F, h * SCALE / 2F, 0.11F);
        GL11.glScalef(SCALE, -SCALE, SCALE);
        Gui.drawRect(-w / 2, 0, w / 2, h, 0xFF000000 | board.background);
        GL11.glTranslatef(0F, 0F, 0.5F);
        String head = board.title.length() > 0 ? board.title
            : board.station.length() > 0 ? "Odchody - " + board.station : "Nenastavena tabula";
        font.drawString(font.trimStringToWidth(head, w - 6), -w / 2 + 3, 2, 0xFFFFFF);
        // po zmene sa riadky postupne vypisu zlava doprava
        int shown = (int) Math.min(200, (System.currentTimeMillis() - board.changed) / 15);
        int line = 12;
        for (String row : board.rows) {
            String part = row.substring(0, Math.min(shown, row.length()));
            font.drawString(font.trimStringToWidth(part, w - 6), -w / 2 + 3, line, board.text);
            line += 10;
        }
        GL11.glPopMatrix();
    }
}
