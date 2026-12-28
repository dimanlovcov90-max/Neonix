package dev.neonix;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * Duel Tracker: counts confirmed hits dealt and taken, the current combo,
 * the best combo and the distance of the last hit.
 * A hit counts only after the target actually plays its hurt animation.
 */
public final class Duel {
    public static int dealt;
    public static int taken;
    public static int combo;
    public static int best;
    public static double reach = -1;
    public static long lastHitMs;
    public static long lastTakenMs;

    private static LivingEntity pending;
    private static int pendingTick;
    private static double pendingReach;
    private static int tickCounter;
    private static int prevHurt;

    private Duel() {}

    public static void reset() {
        dealt = 0;
        taken = 0;
        combo = 0;
        best = 0;
        reach = -1;
        pending = null;
    }

    public static void onAttack(LocalPlayer player, LivingEntity target) {
        TargetHud.setTarget(target);
        if (target.hurtTime > 0) {
            return; // target is still invulnerable, this swing cannot land
        }
        pending = target;
        pendingTick = tickCounter;
        pendingReach = reachTo(player, target);
    }

    private static double reachTo(LocalPlayer player, LivingEntity target) {
        Vec3 eye = player.getEyePosition();
        Vec3 end = eye.add(player.getViewVector(1.0F).scale(6.0));
        return target.getBoundingBox()
                .clip(eye, end)
                .map(eye::distanceTo)
                .orElse(eye.distanceTo(target.getBoundingBox().getCenter()));
    }

    public static void tick(Minecraft mc) {
        tickCounter++;
        LocalPlayer player = mc.player;
        if (player == null) {
            reset();
            prevHurt = 0;
            return;
        }
        long now = System.currentTimeMillis();

        if (pending != null) {
            if (pending.hurtTime > 0) {
                dealt++;
                combo++;
                best = Math.max(best, combo);
                reach = pendingReach;
                lastHitMs = now;
                Combat.onConfirmedHit(mc, pending);
                pending = null;
            } else if (tickCounter - pendingTick >= 4) {
                pending = null; // missed
            }
        }

        int hurt = player.hurtTime;
        if (hurt > 0 && prevHurt == 0) {
            taken++;
            combo = 0;
            lastTakenMs = now;
        }
        prevHurt = hurt;

        if (combo > 0 && now - lastHitMs > 4000) {
            combo = 0;
        }
    }
}
