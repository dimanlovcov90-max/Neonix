package dev.neonix.mixin;

import dev.neonix.Modules;
import dev.neonix.World;
import net.minecraft.client.renderer.SkyRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Replaces the color of the sky. */
@Mixin(SkyRenderer.class)
public class SkyRendererMixin {
    @ModifyVariable(method = "renderSkyDisc(I)V", at = @At("HEAD"), argsOnly = true, require = 0)
    private int neonix$skyColor(int color) {
        return Modules.SKY.enabled ? (color & 0xFF000000) | World.skyColor() : color;
    }
}
