package sk.x4yl0n.railcatenary.client;

import net.minecraft.block.Block;
import net.minecraft.client.renderer.RenderBlocks;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.world.IBlockAccess;

import org.lwjgl.opengl.GL11;

import cpw.mods.fml.client.registry.ISimpleBlockRenderingHandler;
import sk.x4yl0n.railcatenary.block.BlockCatenary;

/** Modely z kvadrov; kreslia sa raz do chunku, bez TileEntity. */
public class CatenaryRenderer implements ISimpleBlockRenderingHandler {

    private final int id;

    CatenaryRenderer(int id) {
        this.id = id;
    }

    /** Kazdy riadok: x1 y1 z1 x2 y2 z2 v sestnastinach bloku. */
    private static int[][] boxes(String name) {
        if (name.equals("mast_concrete")) {
            return new int[][] { { 5, 0, 5, 11, 16, 11 }, { 4, 0, 6, 12, 16, 10 }, { 6, 0, 4, 10, 16, 12 } };
        }
        if (name.equals("mast_lattice")) {
            return new int[][] { { 3, 0, 3, 5, 16, 5 }, { 11, 0, 3, 13, 16, 5 }, { 3, 0, 11, 5, 16, 13 },
                { 11, 0, 11, 13, 16, 13 }, { 5, 0, 3, 11, 1, 5 }, { 5, 8, 11, 11, 9, 13 }, { 3, 8, 5, 5, 9, 11 },
                { 11, 0, 5, 13, 1, 11 }, { 7, 4, 3, 9, 6, 5 }, { 7, 12, 11, 9, 14, 13 } };
        }
        if (name.equals("mast_steel")) { // profil I
            return new int[][] { { 5, 0, 5, 11, 16, 7 }, { 7, 0, 7, 9, 16, 9 }, { 5, 0, 9, 11, 16, 11 } };
        }
        if (name.equals("tensioner")) { // kladka, lano a protizavazie
            return new int[][] { { 4, 9, 7, 12, 15, 9 }, { 6, 7, 7, 10, 17, 9 }, { 11, -16, 7, 12, 12, 8 },
                { 9, -32, 5, 15, -16, 11 } };
        }
        if (name.equals("cabinet")) { // skrina s priechodkou navrchu
            return new int[][] { { 2, 0, 4, 14, 14, 12 }, { 1, 14, 3, 15, 15, 13 }, { 7, 15, 7, 9, 16, 9 } };
        }
        return new int[][] { { 6, 6, 6, 10, 16, 10 }, { 5, 8, 5, 11, 9, 11 }, { 5, 11, 5, 11, 12, 11 } };
    }

    @Override
    public boolean renderWorldBlock(IBlockAccess world, int x, int y, int z, Block block, int modelId,
        RenderBlocks renderer) {
        renderer.renderAllFaces = true;
        for (int[] b : boxes(((BlockCatenary) block).id)) {
            renderer.setRenderBounds(b[0] / 16D, b[1] / 16D, b[2] / 16D, b[3] / 16D, b[4] / 16D, b[5] / 16D);
            renderer.renderStandardBlock(block, x, y, z);
        }
        renderer.renderAllFaces = false;
        return true;
    }

    @Override
    public void renderInventoryBlock(Block block, int meta, int modelId, RenderBlocks renderer) {
        Tessellator t = Tessellator.instance;
        GL11.glTranslatef(-0.5F, -0.5F, -0.5F);
        for (int[] b : boxes(((BlockCatenary) block).id)) {
            renderer.setRenderBounds(b[0] / 16D, b[1] / 16D, b[2] / 16D, b[3] / 16D, b[4] / 16D, b[5] / 16D);
            t.startDrawingQuads();
            t.setNormal(0F, -1F, 0F);
            renderer.renderFaceYNeg(block, 0, 0, 0, block.getIcon(0, meta));
            t.setNormal(0F, 1F, 0F);
            renderer.renderFaceYPos(block, 0, 0, 0, block.getIcon(1, meta));
            t.setNormal(0F, 0F, -1F);
            renderer.renderFaceZNeg(block, 0, 0, 0, block.getIcon(2, meta));
            t.setNormal(0F, 0F, 1F);
            renderer.renderFaceZPos(block, 0, 0, 0, block.getIcon(3, meta));
            t.setNormal(-1F, 0F, 0F);
            renderer.renderFaceXNeg(block, 0, 0, 0, block.getIcon(4, meta));
            t.setNormal(1F, 0F, 0F);
            renderer.renderFaceXPos(block, 0, 0, 0, block.getIcon(5, meta));
            t.draw();
        }
        GL11.glTranslatef(0.5F, 0.5F, 0.5F);
    }

    @Override
    public boolean shouldRender3DInInventory(int modelId) {
        return true;
    }

    @Override
    public int getRenderId() {
        return id;
    }
}
