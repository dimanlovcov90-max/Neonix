package dev.neonix;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;

import java.time.LocalTime;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

/** Jump circles, trail, kill effects, crosshair, clock and durability alert. */
public final class Extras {
    private static final long START = System.currentTimeMillis();
    private static boolean wasOnGround;
    private static double lastX, lastZ;
    /** Entities you hit recently and the time of the last hit. */
    private static final Map<LivingEntity, Long> HIT = new HashMap<>();
    private static float gap = 3;

    private Extras() {}

    public static void onAttack(LivingEntity entity) {
        if (entity.isAlive()) {
            HIT.put(entity, System.currentTimeMillis());
        }
    }

    /** Plays the effect once when something you just hit dies. */
    private static void checkKills(Minecraft mc) {
        long now = System.currentTimeMillis();
        Iterator<Map.Entry<LivingEntity, Long>> it = HIT.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<LivingEntity, Long> entry = it.next();
            LivingEntity victim = entry.getKey();
            if (victim.level() != mc.level || now - entry.getValue() > 2500) {
                it.remove();
            } else if (victim.isDeadOrDying()) {
                killEffect(mc, victim);
                it.remove();
            }
        }
    }

    private static void killEffect(Minecraft mc, LivingEntity victim) {
        double x = victim.getX();
        double y = victim.getY();
        double z = victim.getZ();
        ThreadLocalRandom rnd = ThreadLocalRandom.current();

        if (Modules.KILLBOLT.enabled) {
            Fx.bolt(x, y, z);
            mc.player.playSound(SoundEvents.LIGHTNING_BOLT_THUNDER, 0.3f, 1.4f);
        }
        if (Modules.KILLSOULS.enabled) {
            for (int i = 0; i < 30; i++) {
                double ox = rnd.nextDouble(-0.6, 0.6);
                double oz = rnd.nextDouble(-0.6, 0.6);
                mc.level.addParticle(ParticleTypes.SOUL, x + ox, y + rnd.nextDouble(1.5), z + oz,
                        0, rnd.nextDouble(0.03, 0.12), 0);
                mc.level.addParticle(ParticleTypes.SOUL_FIRE_FLAME, x, y + 1, z,
                        ox * 0.2, rnd.nextDouble(-0.05, 0.15), oz * 0.2);
            }
        }
        if (Modules.KILLWAVE.enabled) {
            Fx.ring(x, y + 0.1, z, 3.5f, 600, 0);
            Fx.ring(x, y + 1.0, z, 2.8f, 600, 80);
            Fx.ring(x, y + 1.9, z, 2.1f, 600, 160);
        }
    }

    public static void tick(Minecraft mc) {
        LocalPlayer p = mc.player;
        if (p == null || mc.level == null) {
            HIT.clear();
            return;
        }
        if (mc.isPaused()) {
            return;
        }
        checkKills(mc);
        boolean visible = !p.isSpectator() && !p.isInvisible();

        boolean onGround = p.onGround();
        if (Modules.JUMPCIRCLES.enabled && visible && wasOnGround && !onGround && p.getDeltaMovement().y > 0) {
            float radius = Modules.JUMPCIRCLES.mode == 1 ? 2.6f : 1.4f;
            Fx.ring(p.getX(), p.getY() + 0.03, p.getZ(), radius, 550, 0);
            if (Modules.JUMPCIRCLES.mode == 2) {
                Fx.ring(p.getX(), p.getY() + 0.03, p.getZ(), radius * 0.7f, 550, 140);
            }
        }
        wasOnGround = onGround;

        double dx = p.getX() - lastX;
        double dz = p.getZ() - lastZ;
        lastX = p.getX();
        lastZ = p.getZ();
        double moved = dx * dx + dz * dz;
        // a huge jump means teleport, not running
        if (Modules.TRAIL.enabled && !"Ribbon".equals(Modules.TRAIL.modes[Modules.TRAIL.mode]) && visible && moved > 0.005 && moved < 9) {
            ParticleOptions particle = Styles.get(Modules.TRAIL.modes[Modules.TRAIL.mode],
                    System.currentTimeMillis() / 600.0, 0.8f);
            for (int i = 0; i < 3; i++) {
                double t = i / 3.0;
                mc.level.addParticle(particle, p.getX() - dx * t, p.getY() + 0.15, p.getZ() - dz * t, 0, 0, 0);
            }
        }
    }

    public static void renderHud(GuiGraphics g, Minecraft mc, Font font, long now) {
        int sw = g.guiWidth();
        int sh = g.guiHeight();

        if (Modules.CLOCK.enabled) {
            LocalTime time = LocalTime.now();
            long s = (now - START) / 1000;
            String text = String.format("%02d:%02d  |  %d:%02d:%02d", time.getHour(), time.getMinute(),
                    s / 3600, s / 60 % 60, s % 60);
            int w = font.width(text) + 12;
            Layout.begin(g, "clock", sw / 2 - w / 2, 4, w, 15);
            Ui.card(g, sw / 2 - w / 2, 4, w, 15, now);
            g.drawString(font, text, sw / 2 - w / 2 + 6, 8, Ui.accent(now / 900.0), true);
            Layout.end(g);
        }

        if (Modules.DURABILITY.enabled) {
            EquipmentSlot[] slots = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS,
                    EquipmentSlot.FEET, EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND};
            int y = sh / 2 - 50;
            Layout.begin(g, "durability", sw / 2 - 70, sh / 2 - 61, 140, 21);
            if (Layout.editing()) {
                g.drawCenteredString(font, "Прочность: 12", sw / 2, sh / 2 - 54, 0xFFFF4D5E);
            }
            for (EquipmentSlot slot : slots) {
                ItemStack st = mc.player.getItemBySlot(slot);
                if (st.isEmpty() || !st.isDamageableItem()) {
                    continue;
                }
                int left = st.getMaxDamage() - st.getDamageValue();
                if (left * 10 >= st.getMaxDamage()) {
                    continue;
                }
                String text = st.getHoverName().getString() + ": " + left;
                g.drawCenteredString(font, text, sw / 2, y, Ui.withAlpha(0xFF4D5E,
                        170 + (int) (80 * Math.sin(now / 180.0))));
                y -= 11;
            }
            Layout.end(g);
        }
    }

    /** true if our crosshair replaced the vanilla one. */
    public static boolean renderCrosshair(GuiGraphics g) {
        Minecraft mc = Minecraft.getInstance();
        if (!Modules.CROSSHAIR.enabled || mc.player == null || mc.options.hideGui
                || mc.player.isSpectator() || !mc.options.getCameraType().isFirstPerson()) {
            return false;
        }
        boolean onMob = mc.crosshairPickEntity instanceof Mob;
        gap += ((onMob ? 6 : mc.player.isSprinting() ? 5 : 3) - gap) * 0.15f;
        int d = Math.round(gap);
        int cx = g.guiWidth() / 2;
        int cy = g.guiHeight() / 2;
        int color = onMob ? 0xFFFF4D5E : Ui.accent(System.currentTimeMillis() / 700.0);
        g.fill(cx - d - 4, cy, cx - d, cy + 1, color);
        g.fill(cx + d + 1, cy, cx + d + 5, cy + 1, color);
        g.fill(cx, cy - d - 4, cx + 1, cy - d, color);
        g.fill(cx, cy + d + 1, cx + 1, cy + d + 5, color);
        float charge = mc.player.getAttackStrengthScale(0);
        if (charge < 1) {
            g.fill(cx - 8, cy + 14, cx + 9, cy + 16, 0x88000000);
            g.fill(cx - 8, cy + 14, cx - 8 + (int) (17 * charge), cy + 16, color);
        }
        return true;
    }
}
