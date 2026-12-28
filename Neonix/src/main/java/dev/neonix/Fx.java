package dev.neonix;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.joml.Matrix4f;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/** 3D world effects: rings, lightning, hit bursts, ribbon trail, block outline and aurora. */
public final class Fx {
    private record Ring(double x, double y, double z, long start, float radius, int life) {
    }

    private record Bolt(double x, double y, double z, long start, float[][] points) {
    }

    private record Burst(double x, double y, double z, long start, float[][] directions) {
    }

    private static final List<Ring> RINGS = new ArrayList<>();
    private static final List<Bolt> BOLTS = new ArrayList<>();
    private static final List<Burst> BURSTS = new ArrayList<>();
    private static final ArrayDeque<Vec3> TRAIL = new ArrayDeque<>();
    private static ClientLevel lastLevel;

    private Fx() {}

    public static void ring(double x, double y, double z, float radius, int lifeMs, int delayMs) {
        RINGS.add(new Ring(x, y, z, System.currentTimeMillis() + delayMs, radius, lifeMs));
    }

    public static void bolt(double x, double y, double z) {
        ThreadLocalRandom rnd = ThreadLocalRandom.current();
        float[][] points = new float[14][];
        for (int i = 0; i < points.length; i++) {
            float wobble = i == 0 ? 0 : 0.6f;
            points[i] = new float[]{(rnd.nextFloat() - 0.5f) * wobble, i * 0.9f, (rnd.nextFloat() - 0.5f) * wobble};
        }
        BOLTS.add(new Bolt(x, y, z, System.currentTimeMillis(), points));
    }

    public static void burst(double x, double y, double z) {
        ThreadLocalRandom rnd = ThreadLocalRandom.current();
        float[][] directions = new float[14][];
        for (int i = 0; i < directions.length; i++) {
            double a = rnd.nextDouble(Math.PI * 2);
            double up = rnd.nextDouble(-0.6, 1.0);
            directions[i] = new float[]{(float) Math.cos(a), (float) up, (float) Math.sin(a)};
        }
        BURSTS.add(new Burst(x, y, z, System.currentTimeMillis(), directions));
    }

    public static void tick(Minecraft mc) {
        LocalPlayer p = mc.player;
        if (p == null || mc.level != lastLevel) {
            lastLevel = mc.level;
            RINGS.clear();
            BOLTS.clear();
            BURSTS.clear();
            TRAIL.clear();
            return;
        }
        if (mc.isPaused()) {
            return;
        }
        long now = System.currentTimeMillis();
        RINGS.removeIf(r -> now - r.start() > r.life());
        BOLTS.removeIf(b -> now - b.start() > 450);
        BURSTS.removeIf(b -> now - b.start() > 500);

        boolean ribbon = Modules.TRAIL.enabled && "Ribbon".equals(Modules.TRAIL.modes[Modules.TRAIL.mode])
                && !p.isInvisible() && !p.isSpectator();
        Vec3 pos = p.position();
        // teleport: do not stretch the ribbon across the map
        if (!ribbon || (!TRAIL.isEmpty() && TRAIL.peekLast().distanceToSqr(pos) > 9)) {
            TRAIL.clear();
        }
        if (ribbon) {
            TRAIL.addLast(pos);
            while (TRAIL.size() > 16) {
                TRAIL.pollFirst();
            }
        }
    }

    public static void render(WorldRenderContext context) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer p = mc.player;
        if (p == null || mc.level == null) {
            return;
        }
        Vec3 camera = context.worldState().cameraRenderState.pos;
        VertexConsumer vc = context.consumers().getBuffer(RenderTypes.debugFilledBox());
        Matrix4f m = context.matrices().last().pose();
        long now = System.currentTimeMillis();
        double time = now / 1000.0;
        float partial = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);

        rings(vc, m, camera, now, time);
        bolts(vc, m, camera, now, time);
        bursts(vc, m, camera, now, time);
        if (TRAIL.size() > 1) {
            trail(vc, m, camera, p.getPosition(partial), time);
        }
        if (Modules.OUTLINE.enabled && !mc.options.hideGui) {
            outline(mc, vc, m, camera, time);
        }
        if (Modules.AURORA.enabled && mc.level.dimension() == Level.OVERWORLD) {
            aurora(vc, m, p.getPosition(partial), camera, time);
        }
    }

    /** World position to camera space. Done in double so it does not shake far from spawn. */
    private static float[] rel(Vec3 camera, double x, double y, double z) {
        return new float[]{(float) (x - camera.x), (float) (y - camera.y), (float) (z - camera.z)};
    }

    /** Two crossed quads, so the line is visible from any side. */
    private static void beam(VertexConsumer vc, Matrix4f m, float[] a, float[] b, float w, int ca, int cb) {
        float[][] offsets = {{w, 0, 0}, {0, w, 0}, {0, 0, w}};
        for (float[] o : offsets) {
            Cosmetics.quad(vc, m,
                    new float[]{a[0] - o[0], a[1] - o[1], a[2] - o[2]}, new float[]{a[0] + o[0], a[1] + o[1], a[2] + o[2]},
                    new float[]{b[0] + o[0], b[1] + o[1], b[2] + o[2]}, new float[]{b[0] - o[0], b[1] - o[1], b[2] - o[2]},
                    ca, ca, cb, cb);
        }
    }

    private static void rings(VertexConsumer vc, Matrix4f m, Vec3 camera, long now, double time) {
        for (Ring ring : RINGS) {
            float t = (now - ring.start()) / (float) ring.life();
            if (t < 0 || t > 1) {
                continue;
            }
            float radius = 0.2f + ring.radius() * (1 - (1 - t) * (1 - t));
            int alpha = (int) (230 * (1 - t));
            int n = 48;
            for (int i = 0; i < n; i++) {
                double a = Math.PI * 2 * i / n;
                double b = Math.PI * 2 * (i + 1) / n;
                float inner = Math.max(0, radius - 0.3f);
                int ca = Cosmetics.color(time * 3 + a, alpha);
                int cb = Cosmetics.color(time * 3 + b, alpha);
                // soft glow inside, bright edge outside
                Cosmetics.quad(vc, m,
                        rel(camera, ring.x() + Math.cos(a) * inner, ring.y(), ring.z() + Math.sin(a) * inner),
                        rel(camera, ring.x() + Math.cos(b) * inner, ring.y(), ring.z() + Math.sin(b) * inner),
                        rel(camera, ring.x() + Math.cos(b) * radius, ring.y(), ring.z() + Math.sin(b) * radius),
                        rel(camera, ring.x() + Math.cos(a) * radius, ring.y(), ring.z() + Math.sin(a) * radius),
                        ca & 0x00FFFFFF, cb & 0x00FFFFFF, cb, ca);
            }
        }
    }

    private static void bolts(VertexConsumer vc, Matrix4f m, Vec3 camera, long now, double time) {
        for (Bolt bolt : BOLTS) {
            float t = Math.min(1f, (now - bolt.start()) / 450f);
            int core = Ui.withAlpha(0xFFFFFF, (int) (255 * (1 - t)));
            int glow = Cosmetics.color(time * 4, (int) (110 * (1 - t)));
            float[][] pts = bolt.points();
            for (int i = 0; i + 1 < pts.length; i++) {
                float[] a = rel(camera, bolt.x() + pts[i][0], bolt.y() + pts[i][1], bolt.z() + pts[i][2]);
                float[] b = rel(camera, bolt.x() + pts[i + 1][0], bolt.y() + pts[i + 1][1], bolt.z() + pts[i + 1][2]);
                beam(vc, m, a, b, 0.035f, core, core);
                beam(vc, m, a, b, 0.14f, glow, glow);
            }
        }
    }

    private static void bursts(VertexConsumer vc, Matrix4f m, Vec3 camera, long now, double time) {
        for (Burst burst : BURSTS) {
            float t = Math.min(1f, (now - burst.start()) / 500f);
            float far = 0.25f + 1.3f * (1 - (1 - t) * (1 - t));
            float near = far - 0.35f * (1 - t);
            int alpha = (int) (255 * (1 - t));
            for (int i = 0; i < burst.directions().length; i++) {
                float[] d = burst.directions()[i];
                float[] a = rel(camera, burst.x() + d[0] * near, burst.y() + d[1] * near, burst.z() + d[2] * near);
                float[] b = rel(camera, burst.x() + d[0] * far, burst.y() + d[1] * far, burst.z() + d[2] * far);
                beam(vc, m, a, b, 0.018f, Cosmetics.color(time * 3 + i, 0), Cosmetics.color(time * 3 + i, alpha));
            }
        }
    }

    private static void trail(VertexConsumer vc, Matrix4f m, Vec3 camera, Vec3 current, double time) {
        List<Vec3> points = new ArrayList<>(TRAIL);
        // the last stored point is ahead of the smoothed player position
        points.set(points.size() - 1, current);
        for (int i = 0; i + 1 < points.size(); i++) {
            Vec3 a = points.get(i);
            Vec3 b = points.get(i + 1);
            int ca = Cosmetics.color(time * 2 + i * 0.3, 160 * i / points.size());
            int cb = Cosmetics.color(time * 2 + (i + 1) * 0.3, 160 * (i + 1) / points.size());
            Cosmetics.quad(vc, m, rel(camera, a.x, a.y + 0.15, a.z), rel(camera, b.x, b.y + 0.15, b.z),
                    rel(camera, b.x, b.y + 0.85, b.z), rel(camera, a.x, a.y + 0.85, a.z), ca, cb, cb, ca);
        }
    }

    /** Colored edges of the block you look at. Hidden edges stay hidden. */
    private static void outline(Minecraft mc, VertexConsumer vc, Matrix4f m, Vec3 camera, double time) {
        if (!(mc.hitResult instanceof BlockHitResult hit) || hit.getType() != HitResult.Type.BLOCK) {
            return;
        }
        BlockPos pos = hit.getBlockPos();
        VoxelShape shape = mc.level.getBlockState(pos).getShape(mc.level, pos);
        if (shape.isEmpty()) {
            return;
        }
        AABB box = shape.bounds().inflate(0.003);
        double[] xs = {pos.getX() + box.minX, pos.getX() + box.maxX};
        double[] ys = {pos.getY() + box.minY, pos.getY() + box.maxY};
        double[] zs = {pos.getZ() + box.minZ, pos.getZ() + box.maxZ};
        for (int i = 0; i < 2; i++) {
            for (int j = 0; j < 2; j++) {
                int c1 = Cosmetics.color(time * 2 + i * 2 + j, 255);
                int c2 = Cosmetics.color(time * 2 + i * 2 + j + 1.5, 255);
                beam(vc, m, rel(camera, xs[0], ys[i], zs[j]), rel(camera, xs[1], ys[i], zs[j]), 0.006f, c1, c2);
                beam(vc, m, rel(camera, xs[i], ys[0], zs[j]), rel(camera, xs[i], ys[1], zs[j]), 0.006f, c1, c2);
                beam(vc, m, rel(camera, xs[i], ys[j], zs[0]), rel(camera, xs[i], ys[j], zs[1]), 0.006f, c1, c2);
            }
        }
    }

    /** Three waving curtains high above you. */
    private static void aurora(VertexConsumer vc, Matrix4f m, Vec3 center, Vec3 camera, double time) {
        for (int curtain = 0; curtain < 3; curtain++) {
            double radius = 45 + curtain * 9;
            float[] low = null;
            float[] high = null;
            int color = 0;
            int n = 64;
            for (int i = 0; i <= n; i++) {
                double f = i / (double) n;
                double a = curtain * 2.1 + f * Math.PI * 1.4 + time * 0.02;
                double r = radius + Math.sin(f * 19 + time * 0.7 + curtain) * 4;
                double y = center.y + 28 + curtain * 3 + Math.sin(f * 11 - time * 0.5) * 3;
                double x = center.x + Math.cos(a) * r;
                double z = center.z + Math.sin(a) * r;
                float[] nextLow = rel(camera, x, y, z);
                float[] nextHigh = rel(camera, x, y + 10 + Math.sin(f * 27 + time) * 3, z);
                // ends of a curtain fade out
                int alpha = (int) (110 * Math.sin(f * Math.PI) * (0.7 + 0.3 * Math.sin(f * 40 + time * 2)));
                int next = Cosmetics.color(time * 0.6 + f * 5 + curtain, Math.max(0, alpha));
                if (low != null) {
                    Cosmetics.quad(vc, m, low, nextLow, nextHigh, high,
                            color, next, next & 0x00FFFFFF, color & 0x00FFFFFF);
                }
                low = nextLow;
                high = nextHigh;
                color = next;
            }
        }
    }
}
