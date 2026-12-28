package dev.neonix;

import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;

/** Particle style by its name in the menu. */
public final class Styles {
    private Styles() {}

    public static ParticleOptions get(String name, double phase, float size) {
        return switch (name) {
            case "Crit" -> ParticleTypes.CRIT;
            case "Hearts" -> ParticleTypes.HEART;
            case "Flame" -> ParticleTypes.FLAME;
            case "Notes" -> ParticleTypes.NOTE;
            case "Stars" -> ParticleTypes.END_ROD;
            case "Cherry" -> ParticleTypes.CHERRY_LEAVES;
            case "Snow" -> ParticleTypes.SNOWFLAKE;
            case "Fireflies" -> ParticleTypes.FIREFLY;
            case "Souls" -> ParticleTypes.SOUL;
            default -> new DustParticleOptions(Ui.accent(phase) & 0xFFFFFF, size);
        };
    }
}
