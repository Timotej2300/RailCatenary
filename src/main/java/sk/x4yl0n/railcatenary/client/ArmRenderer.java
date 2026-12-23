package sk.x4yl0n.railcatenary.client;

import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.tileentity.TileEntity;

import org.lwjgl.opengl.GL11;

import sk.x4yl0n.railcatenary.arm.TileArm;
import sk.x4yl0n.railcatenary.core.Arm;

/** Rurky konzoly, izolatory a drziak trolejoveho drotu. */
public class ArmRenderer extends TileEntitySpecialRenderer {

    private static final int TUBE = 0x8A9096, INSULATOR = 0x6E241C;

    @Override
    public void renderTileEntityAt(TileEntity tile, double x, double y, double z, float partial) {
        TileArm arm = (TileArm) tile;
        int dir = arm.getBlockMetadata() & 3;
        double tip = Arm.tip(arm.length), top = arm.height / 2.0, level = Math.min(0.25, top / 2);
        GL11.glPushMatrix();
        GL11.glTranslated(x + 0.5, y + 0.5, z + 0.5);
        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_CURRENT_BIT);
        GL11.glDisable(GL11.GL_TEXTURE_2D);
        GL11.glDisable(GL11.GL_LIGHTING);
        GL11.glDisable(GL11.GL_CULL_FACE);
        double[] foot = Arm.point(dir, -0.5, 0, 0), head = Arm.point(dir, -0.5, top, 0);
        double[] end = Arm.top(dir, arm.length, arm.height);
        insulated(foot, end); // sikma vzpera
        insulated(head, end); // horne tiahlo
        if (arm.holder) {
            double join = -0.5 + arm.length * level / top;
            double[] a = Arm.point(dir, join, level, 0), b = Arm.point(dir, tip + 0.4, level, 0);
            tube(a, b, 0.03, TUBE);
            tube(b, Arm.contact(dir, arm.length, arm.stagger), 0.02, TUBE);
        } else {
            tube(end, Arm.contact(dir, arm.length, arm.stagger), 0.015, TUBE);
        }
        GL11.glPopAttrib();
        GL11.glPopMatrix();
    }

    private void insulated(double[] from, double[] to) {
        tube(from, to, 0.035, TUBE);
        tube(mix(from, to, 0.05), mix(from, to, 0.2), 0.08, INSULATOR);
    }

    private static double[] mix(double[] a, double[] b, double t) {
        return new double[] { a[0] + (b[0] - a[0]) * t, a[1] + (b[1] - a[1]) * t, a[2] + (b[2] - a[2]) * t };
    }

    /** Hranol so stvorcovym prierezom medzi dvoma bodmi. */
    private static void tube(double[] a, double[] b, double r, int color) {
        double dx = b[0] - a[0], dy = b[1] - a[1], dz = b[2] - a[2];
        double len = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (len < 1.0e-4) return;
        // prvy kolmy vektor lezi vo vodorovnej rovine
        double ux = -dz, uz = dx, h = Math.sqrt(ux * ux + uz * uz);
        if (h < 1.0e-4) {
            ux = 1;
            uz = 0;
            h = 1;
        }
        ux *= r / h;
        uz *= r / h;
        double vx = (dy * uz) / len, vy = (dz * ux - dx * uz) / len, vz = (-dy * ux) / len;
        double[][] ring = { { ux + vx, vy, uz + vz }, { -ux + vx, vy, -uz + vz }, { -ux - vx, -vy, -uz - vz },
            { ux - vx, -vy, uz - vz } };
        Tessellator t = Tessellator.instance;
        t.startDrawingQuads();
        for (int i = 0; i < 4; i++) {
            double[] p = ring[i], q = ring[(i + 1) % 4];
            int shade = i % 2 == 0 ? color : (color >> 1) & 0x7F7F7F;
            t.setColorOpaque_I(shade);
            t.addVertex(a[0] + p[0], a[1] + p[1], a[2] + p[2]);
            t.addVertex(a[0] + q[0], a[1] + q[1], a[2] + q[2]);
            t.addVertex(b[0] + q[0], b[1] + q[1], b[2] + q[2]);
            t.addVertex(b[0] + p[0], b[1] + p[1], b[2] + p[2]);
        }
        t.draw();
    }
}
