package dev.neonix;

import net.minecraft.client.Minecraft;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;

import java.util.concurrent.ThreadLocalRandom;

/** Effects that play when a hit is confirmed (target really took damage). */
public final class Combat {
    public static long hitTime;

    private Combat() {}

    public static void onConfirmedHit(Minecraft mc, LivingEntity target) {
        hitTime = System.currentTimeMillis();

        if (Modules.HITMARKERS.enabled && mc.player != null) {
            mc.player.playSound(SoundEvents.EXPERIENCE_ORB_PICKUP, 0.35f, 1.85f);
        }

        if (Modules.HITBURST.enabled) {
            Fx.burst(target.getX(), target.getY() + target.getBbHeight() * 0.55, target.getZ());
        }

        if (Modules.HITPARTICLES.enabled && mc.level != null) {
            ThreadLocalRandom rnd = ThreadLocalRandom.current();
            double cx = target.getX();
            double cy = target.getY() + target.getBbHeight() * 0.55;
            double cz = target.getZ();
            for (int i = 0; i < 10; i++) {
                double vx = (rnd.nextDouble() - 0.5) * 0.5;
                double vy = rnd.nextDouble() * 0.35;
                double vz = (rnd.nextDouble() - 0.5) * 0.5;
                Module style = Modules.HITPARTICLES;
                mc.level.addParticle(Styles.get(style.modes[style.mode], i * 0.6, 1f), cx, cy, cz, vx, vy, vz);
            }
        }
    }
}
