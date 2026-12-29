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
import sk.x4yl0n.railcatenary.RailCatenary;
import sk.x4yl0n.railcatenary.arm.TileArm;
import sk.x4yl0n.railcatenary.core.Arm;
import sk.x4yl0n.railcatenary.core.ArmSettings;
import sk.x4yl0n.railcatenary.core.Faults;
import sk.x4yl0n.railcatenary.core.Wire;
import sk.x4yl0n.railcatenary.core.WireType;

/** Kresli vodice bez entit. Zoznam sa nemeni, iba sa cely vymiena. */
public class WireRenderer {

    private static final double RANGE = 128, DETAIL = 48, REBUILD_MOVE = 16;
    private static final long REFRESH_MS = 4000;

    /** Zoznam sa zostavi iba pri zmene; kazdu snimku sa len vykresli. */
    private int list;
    private List<Wire> built;
    private int builtVersion;
    private long builtAt;
    private double ox, oy, oz;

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

        long now = System.currentTimeMillis();
        boolean rebuild = list == 0 || built != current || builtVersion != TileArm.clientVersion
            || now - builtAt > REFRESH_MS || Math.abs(cx - ox) > REBUILD_MOVE || Math.abs(cz - oz) > REBUILD_MOVE
            || Math.abs(cy - oy) > REBUILD_MOVE;
        if (rebuild) {
            if (list == 0) list = GL11.glGenLists(1);
            built = current;
            builtVersion = TileArm.clientVersion;
            builtAt = now;
            ox = Math.floor(cx);
            oy = Math.floor(cy);
            oz = Math.floor(cz);
            GL11.glNewList(list, GL11.GL_COMPILE);
            build(world, current, ox, oy, oz);
            GL11.glEndList();
        }
        GL11.glPushMatrix();
        GL11.glTranslated(ox - cx, oy - cy, oz - cz);
        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_CURRENT_BIT);
        GL11.glDisable(GL11.GL_TEXTURE_2D);
        GL11.glDisable(GL11.GL_LIGHTING);
        GL11.glDisable(GL11.GL_CULL_FACE);
        GL11.glCallList(list);
        GL11.glPopAttrib();
        GL11.glPopMatrix();
    }

    /** Suradnice su relativne k bodu (cx, cy, cz). Vzdialene vodice su jednoduchsie. */
    private void build(World world, List<Wire> current, double cx, double cy, double cz) {
        Tessellator.instance.startDrawingQuads();
        for (Wire w : current) {
            double mx = (w.x1 + w.x2) / 2.0 - cx, mz = (w.z1 + w.z2) / 2.0 - cz;
            double distance = mx * mx + mz * mz;
            if (distance > RANGE * RANGE) continue;
            boolean near = distance < DETAIL * DETAIL;
            segments = near ? 8 : 3;
            double[][] a = ends(world, w.x1, w.y1, w.z1, w.arm1, cx, cy, cz);
            double[][] b = ends(world, w.x2, w.y2, w.z2, w.arm2, cx, cy, cz);
            double r = 0.007 * w.width; // polomer v blokoch
            if (w.broken != 0) hanging(w, a, b, r);
            else if (w.type == WireType.DOUBLE_CONTACT) catenary(w, a[0], b[0], a, b, r, near);
            else if (w.type == WireType.TENSION) {
                // napinadlo (bez konzoly) drzi nosne lano aj trolej
                boolean first = world.getBlock(w.x1, w.y1, w.z1) == RailCatenary.tensioner;
                double[][] pulley = first ? a : b, other = first ? b : a;
                curve(pulley[0], other[0], 0, r, w.color);
                curve(pulley[0], other[1], 0, r, w.color);
            } else if (w.type == WireType.CONTACT) {
                curve(a[a[2] != null ? 1 : 0], b[b[2] != null ? 1 : 0], w.sag, r, w.color);
            } else {
                // prepojka sa napaja na trolejovy drot, ostatne na nosne lano
                int level = w.type == WireType.JUMPER ? 1 : 0;
                curve(a[a[2] != null ? level : 0], b[b[2] != null ? level : 0], w.sag, r, w.color);
            }
        }
        Tessellator.instance.draw();
    }

    /** {horny bod, dolny bod, znacka konzoly alebo null}, relativne ku kamere. */
    private static double[][] ends(World world, int x, int y, int z, int index,
        double cx, double cy, double cz) {
        double px = x + 0.5 - cx, py = y + 0.5 - cy, pz = z + 0.5 - cz;
        TileEntity tile = world.blockExists(x, y, z) ? world.getTileEntity(x, y, z) : null;
        if (tile instanceof TileArm) {
            int[] s = ((TileArm) tile).get(index);
            int dir = tile.getBlockMetadata() & 3;
            double[] top = Arm.top(dir, s[ArmSettings.LENGTH], s[ArmSettings.HEIGHT]);
            double[] low = Arm.contact(dir, s[ArmSettings.LENGTH], ArmSettings.signedStagger(s));
            return new double[][] { { px + top[0], py + top[1], pz + top[2] },
                { px + low[0], py + low[1], pz + low[2] }, {} };
        }
        return new double[][] { { px, py, pz }, { px, py - 1, pz }, null };
    }

    /** Nosne lano s priehybom, rovny trolejovy drot a zvisle zavesy. */
    private void catenary(Wire w, double[] topA, double[] topB, double[][] a, double[][] b, double r,
        boolean near) {
        double gap = (topA[1] - a[1][1] + topB[1] - b[1][1]) / 2;
        double sag = w.sag > 0 ? w.sag : Arm.sag(gap, w.length());
        curve(topA, topB, sag, r, w.color);
        curve(a[1], b[1], 0, r, w.color);
        int droppers = near ? Math.max(1, (int) (w.length() / 5)) : 0;
        for (int i = 1; i <= droppers; i++) {
            double s = (double) i / (droppers + 1);
            Draw.tube(at(topA, topB, sag, s), at(a[1], b[1], 0, s), r * 0.5, w.color);
        }
    }

    /** Pretrhnute vedenie: obe polovice visia zo svojich koncov k zemi. */
    private static void hanging(Wire w, double[][] a, double[][] b, double r) {
        boolean both = w.type == WireType.DOUBLE_CONTACT;
        for (int level = both ? 0 : 1; level < 2; level++) {
            double[] pa = a[a[2] != null ? level : 0], pb = b[b[2] != null ? level : 0];
            if ((w.broken & Faults.HALF_A) == 0) dangle(pa, pb, w.length(), r, w.color);
            if ((w.broken & Faults.HALF_B) == 0) dangle(pb, pa, w.length(), r, w.color);
        }
    }

    private static void dangle(double[] from, double[] to, double length, double r, int color) {
        double drop = Math.min(5, length / 3);
        double[] mid = { from[0] + (to[0] - from[0]) * 0.18, from[1] - drop * 0.7, from[2] + (to[2] - from[2]) * 0.18 };
        double[] tip = { from[0] + (to[0] - from[0]) * 0.22, from[1] - drop, from[2] + (to[2] - from[2]) * 0.22 };
        Draw.tube(from, mid, r, color);
        Draw.tube(mid, tip, r, color);
    }

    private int segments = 8;

    private static double[] at(double[] a, double[] b, double sag, double t) {
        return new double[] { a[0] + (b[0] - a[0]) * t, a[1] + (b[1] - a[1]) * t - 4 * sag * t * (1 - t),
            a[2] + (b[2] - a[2]) * t };
    }

    private void curve(double[] a, double[] b, double sag, double r, int color) {
        int parts = sag > 0 ? segments : 1;
        for (int i = 0; i < parts; i++) {
            Draw.tube(at(a, b, sag, (double) i / parts), at(a, b, sag, (i + 1.0) / parts), r, color);
        }
    }
}
