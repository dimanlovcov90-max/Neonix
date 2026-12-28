package dev.neonix;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.particles.ParticleTypes;

import java.util.concurrent.ThreadLocalRandom;

/** Client-side world look. Nothing here is sent to the server. */
public final class World {
    private static final long[] TIMES = {1000, 12500, 14000, 18000, 23000};

    private static ClientLevel weatherLevel;
    private static float oldRain;
    private static float oldThunder;
    private static int ticks;

    private static double meteorX, meteorY, meteorZ, meteorDx, meteorDz;
    private static int meteorLife;

    private World() {}

    public static void tick(Minecraft mc) {
        LocalPlayer p = mc.player;
        ClientLevel level = mc.level;
        if (p == null || level == null) {
            weatherLevel = null;
            meteorLife = 0;
            return;
        }
        if (mc.isPaused()) {
            return;
        }
        ticks++;
        time(level);
        weather(level);
        ambience(level, p);
        meteors(level, p);
    }

    private static void time(ClientLevel level) {
        if (!Modules.TIME.enabled) {
            return; // the server sends the real time again within a second
        }
        if (level.getLevelData() instanceof ClientLevel.ClientLevelData data) {
            int mode = Modules.TIME.mode;
            data.setDayTime(mode < TIMES.length ? TIMES[mode] : (ticks * 40L) % 24000L);
        }
    }

    private static void weather(ClientLevel level) {
        if (Modules.WEATHER.enabled) {
            if (weatherLevel != level) {
                weatherLevel = level;
                oldRain = level.getRainLevel(1f);
                oldThunder = level.getThunderLevel(1f);
            }
            level.setRainLevel(Modules.WEATHER.mode == 0 ? 0f : 1f);
            level.setThunderLevel(0f);
        } else if (weatherLevel != null) {
            if (weatherLevel == level) {
                level.setRainLevel(oldRain);
                level.setThunderLevel(oldThunder);
            }
            weatherLevel = null;
        }
    }

    private static void ambience(ClientLevel level, LocalPlayer p) {
        if (!Modules.AMBIENCE.enabled) {
            return;
        }
        ThreadLocalRandom rnd = ThreadLocalRandom.current();
        String style = Modules.AMBIENCE.modes[Modules.AMBIENCE.mode];
        boolean falling = style.equals("Snow") || style.equals("Cherry");
        for (int i = 0; i < 4; i++) {
            double x = p.getX() + rnd.nextDouble(-12, 12);
            double y = p.getY() + (falling ? rnd.nextDouble(3, 9) : rnd.nextDouble(0, 5));
            double z = p.getZ() + rnd.nextDouble(-12, 12);
            double vy = falling ? -0.05 : rnd.nextDouble(-0.01, 0.03);
            level.addParticle(Styles.get(style, rnd.nextDouble(6), 0.7f), x, y, z, 0, vy, 0);
        }
    }

    private static void meteors(ClientLevel level, LocalPlayer p) {
        if (!Modules.METEORS.enabled) {
            meteorLife = 0;
            return;
        }
        ThreadLocalRandom rnd = ThreadLocalRandom.current();
        if (meteorLife <= 0) {
            if (rnd.nextInt(40) != 0) {
                return;
            }
            meteorX = p.getX() + rnd.nextDouble(-18, 18);
            meteorY = p.getY() + rnd.nextDouble(16, 22);
            meteorZ = p.getZ() + rnd.nextDouble(-18, 18);
            meteorDx = rnd.nextDouble(-1, 1);
            meteorDz = rnd.nextDouble(-1, 1);
            meteorLife = 18;
        }
        for (int i = 0; i < 4; i++) {
            meteorX += meteorDx / 4;
            meteorY -= 0.1;
            meteorZ += meteorDz / 4;
            level.addParticle(ParticleTypes.END_ROD, meteorX, meteorY, meteorZ, 0, 0, 0);
        }
        meteorLife--;
    }

    /** RGB of the custom sky. */
    public static int skyColor() {
        double t = System.currentTimeMillis() / 1000.0;
        return switch (Modules.SKY.modes[Modules.SKY.mode]) {
            case "Aurora" -> Ui.lerp(0xFF0B3D4A, 0xFF5B2A86, (float) (0.5 + 0.5 * Math.sin(t / 3))) & 0xFFFFFF;
            case "Rainbow" -> java.awt.Color.HSBtoRGB((float) (t / 20 % 1), 0.6f, 0.85f) & 0xFFFFFF;
            case "Sakura" -> 0xE89AC7;
            case "Sunset" -> 0xD9662B;
            case "Midnight" -> 0x0A0E2A;
            case "Matrix" -> 0x04281A;
            case "Blood" -> 0x4A0710;
            default -> Ui.accent(t) & 0xFFFFFF;
        };
    }
}
