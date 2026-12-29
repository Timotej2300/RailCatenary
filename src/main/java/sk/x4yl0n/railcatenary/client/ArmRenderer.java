package sk.x4yl0n.railcatenary.client;

import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;

import net.minecraft.block.Block;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.tileentity.TileEntity;

import org.lwjgl.opengl.GL11;

import sk.x4yl0n.railcatenary.arm.TileArm;
import sk.x4yl0n.railcatenary.block.BlockCatenary;
import sk.x4yl0n.railcatenary.core.Arm;
import sk.x4yl0n.railcatenary.core.ArmSettings;

/** Rurky konzoly, objimky na stoziari, izolatory a registracne rameno. */
public class ArmRenderer extends TileEntitySpecialRenderer {

    private final Map<String, Integer> lists = new HashMap<String, Integer>();
    private static final int TUBE = 0x8A9096, CABLE = 0x111111;
    private static final int[] INSULATORS = { 0x7A2A1E, 0x2E7D5B, 0xB8BCC0 };

    @Override
    public void renderTileEntityAt(TileEntity tile, double x, double y, double z, float partial) {
        TileArm arm = (TileArm) tile;
        render(tile, arm.settings, x, y, z);
        if (arm.second != null) render(tile, arm.second, x, y, z);
    }

    private void render(TileEntity tile, int[] s, double x, double y, double z) {
        int dir = tile.getBlockMetadata() & 3;
        double wall = -0.5 - inset(tile, dir); // povrch stoziara za konzolou
        // rovnake konzoly zdielaju jeden predpocitany zoznam
        String key = dir + " " + wall + " " + Arrays.toString(s);
        Integer list = lists.get(key);
        if (list == null) {
            if (lists.size() > 128) {
                for (int old : lists.values()) GL11.glDeleteLists(old, 1);
                lists.clear();
            }
            list = GL11.glGenLists(1);
            lists.put(key, list);
            GL11.glNewList(list, GL11.GL_COMPILE);
            build(s, dir, wall);
            GL11.glEndList();
        }
        GL11.glPushMatrix();
        GL11.glTranslated(x + 0.5, y + 0.5, z + 0.5);
        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_CURRENT_BIT);
        GL11.glDisable(GL11.GL_TEXTURE_2D);
        GL11.glDisable(GL11.GL_LIGHTING);
        GL11.glDisable(GL11.GL_CULL_FACE);
        GL11.glCallList(list);
        GL11.glPopAttrib();
        GL11.glPopMatrix();
    }

    private void build(int[] s, int dir, double wall) {
        int length = s[ArmSettings.LENGTH];
        Tessellator.instance.startDrawingQuads();
        double cable = 0.012 + 0.006 * s[ArmSettings.CABLE];
        int insulator = INSULATORS[s[ArmSettings.INSULATOR]];
        double tip = Arm.tip(length), top = s[ArmSettings.HEIGHT] / 2.0, level = Math.min(0.25, top / 2);

        double[] foot = Arm.point(dir, wall, 0, 0), head = Arm.point(dir, wall, top, 0);
        double[] end = Arm.top(dir, length, s[ArmSettings.HEIGHT]);
        clamp(dir, wall, 0);
        clamp(dir, wall, top);
        insulated(foot, end, 0.04, TUBE, insulator); // sikma vzpera
        insulated(head, end, cable, CABLE, insulator); // nosne lanko konzoly

        double[] contact = Arm.contact(dir, length, ArmSettings.signedStagger(s));
        double reach = s[ArmSettings.ARM_LENGTH] / 10.0;
        // LEFT: rameno od stoziara, RIGHT: zrkadlovo spoza drotu
        double from = s[ArmSettings.SIDE] == 0 ? tip - reach : tip + reach;
        double[] a = Arm.point(dir, from, level, 0);
        double[] b = Arm.point(dir, s[ArmSettings.SIDE] == 0 ? tip + 0.3 : tip - 0.3, level, 0);
        double[] support;
        if (s[ArmSettings.SIDE] == 0) {
            // bod na vzpere v rovnakej vyske ako rameno
            support = Arm.point(dir, wall + (tip - wall) * level / top, level, 0);
        } else {
            double[] beyond = Arm.point(dir, from, top, 0);
            Draw.tube(end, beyond, 0.03, TUBE);
            support = beyond;
        }
        if (s[ArmSettings.ARM_TYPE] == 2) { // iba zaves zhora
            Draw.tube(end, contact, cable, CABLE);
        } else {
            Draw.tube(support, a, 0.025, TUBE);
            if (s[ArmSettings.ARM_TYPE] == 1) { // lomene rameno
                double[] knee = { (a[0] + b[0]) / 2, level - 0.18, (a[2] + b[2]) / 2 };
                Draw.tube(a, knee, 0.03, TUBE);
                Draw.tube(knee, b, 0.03, TUBE);
                Draw.tube(knee, contact, 0.02, TUBE);
            } else {
                Draw.tube(a, b, 0.03, TUBE);
                Draw.tube(b, contact, 0.02, TUBE);
            }
        }
        Tessellator.instance.draw();
    }

    /** O kolko je stoziar za konzolou uzsi nez cely blok. */
    private static double inset(TileEntity tile, int dir) {
        double[] back = Arm.point(dir, -1, 0, 0);
        Block block = tile.getWorldObj().getBlock(tile.xCoord + (int) back[0], tile.yCoord,
            tile.zCoord + (int) back[2]);
        if (!(block instanceof BlockCatenary)) return 0;
        String id = ((BlockCatenary) block).id;
        if (id.equals("mast_concrete")) return 0.27;
        if (id.equals("mast_lattice")) return 0.21;
        return id.equals("mast_steel") ? 0.33 : 0;
    }

    private static void clamp(int dir, double wall, double y) {
        Draw.tube(Arm.point(dir, wall - 0.06, y, 0), Arm.point(dir, wall + 0.07, y, 0), 0.09, 0x454A50);
    }

    private static void insulated(double[] from, double[] to, double r, int color, int insulator) {
        Draw.tube(from, to, r, color);
        for (int i = 0; i < 4; i++) { // zebrovanie izolatora
            double t = 0.07 + i * 0.035;
            Draw.tube(mix(from, to, t), mix(from, to, t + 0.02), 0.09, insulator);
        }
        Draw.tube(mix(from, to, 0.06), mix(from, to, 0.21), 0.05, insulator);
    }

    private static double[] mix(double[] a, double[] b, double t) {
        return new double[] { a[0] + (b[0] - a[0]) * t, a[1] + (b[1] - a[1]) * t, a[2] + (b[2] - a[2]) * t };
    }
}
