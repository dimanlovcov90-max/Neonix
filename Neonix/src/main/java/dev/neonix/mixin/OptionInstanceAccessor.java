package dev.neonix.mixin;

import net.minecraft.client.OptionInstance;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * Lets us write an option value directly, bypassing the slider limits.
 * Used for fullbright (gamma above 1.0) and zoom (FOV below 30).
 */
@Mixin(OptionInstance.class)
public interface OptionInstanceAccessor<T> {
    @Accessor("value")
    void neonixSetValue(T value);
}
