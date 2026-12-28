package dev.neonix;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

/** 3D hat, halo, wings and crystals on your own character (third person). */
public final class Cosmetics {
    /** Wing outline: distance from the back, height. */
    private static final float[][] WING = {
            {0.35f, 0.45f}, {0.85f, 0.72f}, {1.30f, 0.60f}, {1.05f, 0.34f}, {1.15f, 0.08f},
            {0.80f, 0.02f}, {0.78f, -0.32f}, {0.48f, -0.22f}, {0.32f, -0.48f}, {0.10f, -0.20f}
    };

    private Cosmetics() {}

    public static void render(WorldRenderContext context) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer p = mc.player;
        if (p == null || mc.options.getCameraType().isFirstPerson() || p.isInvisible() || p.isSpectator()) {
            return;
        }
        if (!(Modules.HAT.enabled || Modules.HALO.enabled || Modules.WINGS.enabled || Modules.AURA.enabled)) {
            return;
        }
        float partial = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
        Vec3 pos = p.getPosition(partial);
        Vec3 camera = context.worldState().cameraRenderState.pos;
        double time = System.currentTimeMillis() / 1000.0;

        context.matrices().pushPose();
        context.matrices().translate(pos.x - camera.x, pos.y - camera.y, pos.z - camera.z);
        Matrix4f m = context.matrices().last().pose();
        VertexConsumer vc = context.consumers().getBuffer(RenderTypes.debugFilledBox());

        float head = p.getBbHeight();
        if (Modules.HAT.enabled) {
            hat(vc, m, head + 0.02f, time);
        }
        if (Modules.HALO.enabled) {
            halo(vc, m, head + (Modules.HAT.enabled ? 0.55f : 0.35f) + (float) Math.sin(time * 2) * 0.03f, time);
        }
        if (Modules.WINGS.enabled) {
            float yaw = (float) Math.toRadians(Mth.rotLerp(partial, p.yBodyRotO, p.yBodyRot));
            wings(vc, m, head * 0.68f, yaw, time);
        }
        if (Modules.AURA.enabled) {
            for (int i = 0; i < 4; i++) {
                double a = time * 1.6 + Math.PI / 2 * i;
                crystal(vc, m, (float) Math.cos(a) * 0.95f, head / 2 + (float) Math.sin(time * 2 + i * 1.7) * 0.5f,
                        (float) Math.sin(a) * 0.95f, time + i);
            }
        }
        context.matrices().popPose();
    }

    static int color(double phase, int alpha) {
        return Ui.withAlpha(Ui.accent(phase), alpha);
    }

    /** One quad, drawn from both sides. */
    static void quad(VertexConsumer vc, Matrix4f m, float[] a, float[] b, float[] c, float[] d,
                             int ca, int cb, int cc, int cd) {
        vc.addVertex(m, a[0], a[1], a[2]).setColor(ca);
        vc.addVertex(m, b[0], b[1], b[2]).setColor(cb);
        vc.addVertex(m, c[0], c[1], c[2]).setColor(cc);
        vc.addVertex(m, d[0], d[1], d[2]).setColor(cd);
        vc.addVertex(m, d[0], d[1], d[2]).setColor(cd);
        vc.addVertex(m, c[0], c[1], c[2]).setColor(cc);
        vc.addVertex(m, b[0], b[1], b[2]).setColor(cb);
        vc.addVertex(m, a[0], a[1], a[2]).setColor(ca);
    }

    private static float[] circle(double angle, float radius, float y) {
        return new float[]{(float) Math.cos(angle) * radius, y, (float) Math.sin(angle) * radius};
    }

    private static void hat(VertexConsumer vc, Matrix4f m, float y, double time) {
        float[] tip = {0, y + 0.32f, 0};
        int n = 48;
        for (int i = 0; i < n; i++) {
            double a = Math.PI * 2 * i / n;
            double b = Math.PI * 2 * (i + 1) / n;
            int ca = color(time * 2 + a, 150);
            int cb = color(time * 2 + b, 150);
            quad(vc, m, tip, tip, circle(b, 0.68f, y), circle(a, 0.68f, y),
                    color(time * 2, 110), color(time * 2, 110), cb, ca);
            // bright rim
            quad(vc, m, circle(a, 0.68f, y), circle(b, 0.68f, y), circle(b, 0.73f, y - 0.01f),
                    circle(a, 0.73f, y - 0.01f), color(time * 2 + a, 255), color(time * 2 + b, 255),
                    color(time * 2 + b, 255), color(time * 2 + a, 255));
        }
    }

    /** A real 3D ring (torus). */
    private static void halo(VertexConsumer vc, Matrix4f m, float y, double time) {
        int n = 36;
        int sides = 8;
        for (int i = 0; i < n; i++) {
            double a = Math.PI * 2 * i / n;
            double b = Math.PI * 2 * (i + 1) / n;
            int c = color(time * 3 + a, 220);
            for (int j = 0; j < sides; j++) {
                double u = Math.PI * 2 * j / sides;
                double v = Math.PI * 2 * (j + 1) / sides;
                float r1 = 0.36f + (float) Math.cos(u) * 0.04f;
                float r2 = 0.36f + (float) Math.cos(v) * 0.04f;
                float y1 = y + (float) Math.sin(u) * 0.04f;
                float y2 = y + (float) Math.sin(v) * 0.04f;
                quad(vc, m, circle(a, r1, y1), circle(b, r1, y1), circle(b, r2, y2), circle(a, r2, y2), c, c, c, c);
            }
        }
    }

    private static void wings(VertexConsumer vc, Matrix4f m, float baseY, float yaw, double time) {
        float backX = (float) Math.sin(yaw);
        float backZ = (float) -Math.cos(yaw);
        float sideX = (float) Math.cos(yaw);
        float sideZ = (float) Math.sin(yaw);
        double flap = 0.45 + Math.sin(time * 3) * 0.3;
        for (int side = -1; side <= 1; side += 2) {
            float[][] pts = new float[WING.length][];
            for (int i = 0; i < WING.length; i++) {
                float out = WING[i][0];
                float across = (float) (0.08 + out * Math.cos(flap)) * side;
                float back = (float) (0.22 + out * Math.sin(flap));
                pts[i] = new float[]{sideX * across + backX * back, baseY + WING[i][1],
                        sideZ * across + backZ * back};
            }
            float[] root = {sideX * 0.08f * side + backX * 0.2f, baseY, sideZ * 0.08f * side + backZ * 0.2f};
            for (int i = 0; i + 1 < pts.length; i++) {
                int c1 = color(time + i * 0.5, 130);
                int c2 = color(time + (i + 1) * 0.5, 130);
                quad(vc, m, root, root, pts[i], pts[i + 1], color(time, 200), color(time, 200), c1, c2);
                // glowing edge
                float[] a = pts[i];
                float[] b = pts[i + 1];
                float[] a2 = {a[0], a[1] - 0.035f, a[2]};
                float[] b2 = {b[0], b[1] - 0.035f, b[2]};
                int edge = color(time + i * 0.5, 255);
                quad(vc, m, a, b, b2, a2, edge, edge, edge, edge);
            }
        }
    }

    /** Spinning octahedron. */
    private static void crystal(VertexConsumer vc, Matrix4f m, float x, float y, float z, double spin) {
        float[] top = {x, y + 0.17f, z};
        float[] bottom = {x, y - 0.17f, z};
        float[][] ring = new float[4][];
        for (int i = 0; i < 4; i++) {
            double a = spin * 2 + Math.PI / 2 * i;
            ring[i] = new float[]{x + (float) Math.cos(a) * 0.09f, y, z + (float) Math.sin(a) * 0.09f};
        }
        for (int i = 0; i < 4; i++) {
            float[] a = ring[i];
            float[] b = ring[(i + 1) % 4];
            int light = color(spin + i * 0.7, 230);
            int dark = color(spin + i * 0.7 + 2, 160);
            quad(vc, m, top, top, a, b, light, light, light, light);
            quad(vc, m, bottom, bottom, b, a, dark, dark, dark, dark);
        }
    }
}
