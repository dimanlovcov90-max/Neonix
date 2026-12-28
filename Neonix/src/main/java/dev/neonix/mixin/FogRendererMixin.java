package dev.neonix.mixin;

import dev.neonix.Modules;
import dev.neonix.World;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.fog.FogRenderer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.FogType;
import org.joml.Vector4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Paints the horizon haze in the sky color. Does not change the fog distance. */
@Mixin(FogRenderer.class)
public class FogRendererMixin {
    @Inject(method = "computeFogColor(Lnet/minecraft/client/Camera;FLnet/minecraft/client/multiplayer/ClientLevel;IF)Lorg/joml/Vector4f;",
            at = @At("RETURN"), require = 0)
    private void neonix$fogColor(Camera camera, float partialTick, ClientLevel level, int distance,
                                 float darken, CallbackInfoReturnable<Vector4f> cir) {
        FogType type = camera.getFluidInCamera();
        if (!Modules.SKY.enabled || !Modules.FOG.enabled || level.dimension() != Level.OVERWORLD
                || (type != FogType.NONE && type != FogType.ATMOSPHERIC)) {
            return;
        }
        int rgb = World.skyColor();
        Vector4f color = cir.getReturnValue();
        color.set((rgb >> 16 & 255) / 255f, (rgb >> 8 & 255) / 255f, (rgb & 255) / 255f, color.w);
    }
}
