package sk.x4yl0n.railcatenary.client;

import java.util.Collections;
import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;
import net.minecraftforge.client.event.RenderWorldLastEvent;

import org.lwjgl.opengl.GL11;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import sk.x4yl0n.railcatenary.arm.TileArm;
import sk.x4yl0n.railcatenary.core.Arm;
import sk.x4yl0n.railcatenary.core.Wire;
import sk.x4yl0n.railcatenary.core.WireType;

/** Kresli vodice bez entit. Zoznam sa nemeni, iba sa cely vymiena. */
public class WireRenderer {

    private static final double RANGE = 160;

    volatile List<Wire> wires = Collections.emptyList();

    @SubscribeEvent
    public void render(RenderWorldLastEvent event) {
        List<Wire> current = wires;
        EntityLivingBase view = Minecraft.getMinecraft().renderViewEntity;
        World world = Minecraft.getMinecraft().theWorld;
        if (current.isEmpty() || view == null || world == null) return;
        float pt = event.partialTicks;
        double cx = view.lastTickPosX + (view.posX - view.lastTickPosX) * pt;
        double cy = view.lastTickPosY + (view.posY - view.lastTickPosY) * pt;
        double cz = view.lastTickPosZ + (view.posZ - view.lastTickPosZ) * pt;

        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_LINE_BIT | GL11.GL_CURRENT_BIT);
        GL11.glDisable(GL11.GL_TEXTURE_2D);
        GL11.glDisable(GL11.GL_LIGHTING);
        for (Wire w : current) {
            double mx = (w.x1 + w.x2) / 2.0 - cx, mz = (w.z1 + w.z2) / 2.0 - cz;
            if (mx * mx + mz * mz > RANGE * RANGE) continue;
            double[][] a = ends(world, w.x1, w.y1, w.z1, cx, cy, cz);
            double[][] b = ends(world, w.x2, w.y2, w.z2, cx, cy, cz);
            GL11.glLineWidth(w.width);
            if (w.type == WireType.DOUBLE_CONTACT) catenary(w, a, b);
            else curve(a[0], b[0], w.sag, w.color);
        }
        GL11.glPopAttrib();
    }

    /** {horny bod, dolny bod} relativne ku kamere. Bez konzoly je dolny bod o blok nizsie. */
    private static double[][] ends(World world, int x, int y, int z, double cx, double cy, double cz) {
        double px = x + 0.5 - cx, py = y + 0.5 - cy, pz = z + 0.5 - cz;
        TileEntity tile = world.blockExists(x, y, z) ? world.getTileEntity(x, y, z) : null;
        if (tile instanceof TileArm) {
            TileArm arm = (TileArm) tile;
            int dir = tile.getBlockMetadata() & 3;
            double[] top = Arm.top(dir, arm.length, arm.height), low = Arm.contact(dir, arm.length, arm.stagger);
            return new double[][] { { px + top[0], py + top[1], pz + top[2] },
                { px + low[0], py + low[1], pz + low[2] } };
        }
        return new double[][] { { px, py, pz }, { px, py - 1, pz } };
    }

    /** Nosne lano s priehybom, rovny trolejovy drot a zvisle zavesy. */
    private void catenary(Wire w, double[][] a, double[][] b) {
        double gap = (a[0][1] - a[1][1] + b[0][1] - b[1][1]) / 2;
        double sag = w.sag > 0 ? w.sag : Math.max(0, gap - 0.25);
        curve(a[0], b[0], sag, w.color);
        curve(a[1], b[1], 0, w.color);
        int droppers = Math.max(1, (int) (w.length() / 4));
        Tessellator t = Tessellator.instance;
        for (int i = 1; i <= droppers; i++) {
            double s = (double) i / (droppers + 1);
            double[] up = at(a[0], b[0], sag, s), down = at(a[1], b[1], 0, s);
            t.startDrawing(GL11.GL_LINES);
            t.setColorOpaque_I(w.color);
            t.addVertex(up[0], up[1], up[2]);
            t.addVertex(down[0], down[1], down[2]);
            t.draw();
        }
    }

    private static double[] at(double[] a, double[] b, double sag, double t) {
        return new double[] { a[0] + (b[0] - a[0]) * t, a[1] + (b[1] - a[1]) * t - 4 * sag * t * (1 - t),
            a[2] + (b[2] - a[2]) * t };
    }

    private static void curve(double[] a, double[] b, double sag, int color) {
        Tessellator t = Tessellator.instance;
        t.startDrawing(GL11.GL_LINE_STRIP);
        t.setColorOpaque_I(color);
        for (int i = 0; i <= 12; i++) {
            double[] p = at(a, b, sag, i / 12.0);
            t.addVertex(p[0], p[1], p[2]);
        }
        t.draw();
    }
}
