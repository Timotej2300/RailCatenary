package sk.x4yl0n.railcatenary.client;

import java.util.Collections;
import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.entity.EntityLivingBase;
import net.minecraftforge.client.event.RenderWorldLastEvent;

import org.lwjgl.opengl.GL11;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import sk.x4yl0n.railcatenary.core.Wire;
import sk.x4yl0n.railcatenary.core.WireType;

/** Kresli vodice bez entit. Zoznam sa nemeni, iba sa cely vymiena. */
public class WireRenderer {

    private static final int SEGMENTS = 12;
    private static final double RANGE = 160;

    volatile List<Wire> wires = Collections.emptyList();

    @SubscribeEvent
    public void render(RenderWorldLastEvent event) {
        List<Wire> current = wires;
        EntityLivingBase view = Minecraft.getMinecraft().renderViewEntity;
        if (current.isEmpty() || view == null) return;
        float pt = event.partialTicks;
        double cx = view.lastTickPosX + (view.posX - view.lastTickPosX) * pt;
        double cy = view.lastTickPosY + (view.posY - view.lastTickPosY) * pt;
        double cz = view.lastTickPosZ + (view.posZ - view.lastTickPosZ) * pt;

        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_LINE_BIT | GL11.GL_CURRENT_BIT);
        GL11.glDisable(GL11.GL_TEXTURE_2D);
        GL11.glDisable(GL11.GL_LIGHTING);
        for (Wire w : current) {
            // vzdialenost k stredu vodica
            double mx = (w.x1 + w.x2) / 2.0 - cx, mz = (w.z1 + w.z2) / 2.0 - cz;
            if (mx * mx + mz * mz > RANGE * RANGE) continue;
            double x = w.x1 + 0.5 - cx, y = w.y1 + 0.5 - cy, z = w.z1 + 0.5 - cz;
            GL11.glLineWidth(w.width);
            strip(w, x, y, z);
            if (w.type == WireType.DOUBLE_CONTACT) strip(w, x, y - 0.15, z);
        }
        GL11.glPopAttrib();
    }

    private void strip(Wire w, double x, double y, double z) {
        Tessellator t = Tessellator.instance;
        t.startDrawing(GL11.GL_LINE_STRIP);
        t.setColorOpaque_I(w.color);
        for (int i = 0; i <= SEGMENTS; i++) {
            double[] p = w.point((double) i / SEGMENTS);
            t.addVertex(x + p[0], y + p[1], z + p[2]);
        }
        t.draw();
    }
}
