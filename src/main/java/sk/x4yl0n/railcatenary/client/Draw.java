package sk.x4yl0n.railcatenary.client;

import net.minecraft.client.renderer.Tessellator;

/** Hranaty "drot" v blokovych jednotkach; volat medzi startDrawingQuads() a draw(). */
final class Draw {

    static void tube(double[] a, double[] b, double r, int color) {
        double dx = b[0] - a[0], dy = b[1] - a[1], dz = b[2] - a[2];
        double len = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (len < 1.0e-4) return;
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
        for (int i = 0; i < 4; i++) {
            double[] p = ring[i], q = ring[(i + 1) % 4];
            t.setColorOpaque_I(i % 2 == 0 ? color : (color >> 1) & 0x7F7F7F);
            t.addVertex(a[0] + p[0], a[1] + p[1], a[2] + p[2]);
            t.addVertex(a[0] + q[0], a[1] + q[1], a[2] + q[2]);
            t.addVertex(b[0] + q[0], b[1] + q[1], b[2] + q[2]);
            t.addVertex(b[0] + p[0], b[1] + p[1], b[2] + p[2]);
        }
    }
}
