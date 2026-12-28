package dev.neonix;

import dev.neonix.mixin.OptionInstanceAccessor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.OptionInstance;
import net.minecraft.client.player.LocalPlayer;

/** Fullbright (gamma), smooth zoom (FOV) and AutoSprint. Options are restored on exit. */
public final class Effects {
    private static final double ZOOM_TARGET = 18.0;
    private static final double FULLBRIGHT_GAMMA = 16.0;

    private static Double savedGamma = null;
    private static Integer savedFov = null;
    private static double zoomFov = 70;
    private static long lastFrame = System.nanoTime();

    private Effects() {}

    @SuppressWarnings("unchecked")
    private static <T> void setRaw(OptionInstance<T> option, T value) {
        ((OptionInstanceAccessor<T>) (Object) option).neonixSetValue(value);
    }

    /** Called every client tick. */
    public static void tick(Minecraft mc) {
        OptionInstance<Double> gamma = mc.options.gamma();
        if (Modules.FULLBRIGHT.enabled) {
            if (savedGamma == null) {
                savedGamma = gamma.get();
            }
            setRaw(gamma, FULLBRIGHT_GAMMA);
        } else if (savedGamma != null) {
            setRaw(gamma, savedGamma);
            savedGamma = null;
        }

        autoSprint(mc);
        frame(mc);
    }

    private static void autoSprint(Minecraft mc) {
        LocalPlayer p = mc.player;
        if (!Modules.AUTOSPRINT.enabled || p == null || mc.screen != null) {
            return;
        }
        if (mc.options.keyUp.isDown()
                && !p.isShiftKeyDown()
                && !p.horizontalCollision
                && !p.isUsingItem()
                && p.getFoodData().getFoodLevel() > 6) {
            p.setSprinting(true);
        }
    }

    /** Called every rendered frame for a smooth zoom. */
    public static void frame(Minecraft mc) {
        OptionInstance<Integer> fov = mc.options.fov();
        // smooth zoom that does not depend on FPS
        long nanos = System.nanoTime();
        double step = 1.0 - Math.exp(-(nanos - lastFrame) / 60_000_000.0);
        lastFrame = nanos;
        boolean want = Modules.ZOOM.enabled
                && NeonixClient.zoomKey != null
                && NeonixClient.zoomKey.isDown()
                && mc.screen == null;

        if (want) {
            if (savedFov == null) {
                savedFov = fov.get();
                zoomFov = savedFov;
            }
            zoomFov += (ZOOM_TARGET - zoomFov) * step;
            setRaw(fov, (int) Math.round(zoomFov));
        } else if (savedFov != null) {
            zoomFov += (savedFov - zoomFov) * step;
            if (Math.abs(savedFov - zoomFov) < 1.0) {
                setRaw(fov, savedFov);
                savedFov = null;
            } else {
                setRaw(fov, (int) Math.round(zoomFov));
            }
        }
    }

    /** Put the real values back (on game exit) so options.txt stays clean. */
    public static void restore(Minecraft mc) {
        if (savedGamma != null) {
            setRaw(mc.options.gamma(), savedGamma);
            savedGamma = null;
        }
        if (savedFov != null) {
            setRaw(mc.options.fov(), savedFov);
            savedFov = null;
        }
    }
}
