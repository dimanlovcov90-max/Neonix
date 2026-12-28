package dev.neonix.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.neonix.Modules;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Changes how your own hand and held item look in first person. */
@Mixin(ItemInHandRenderer.class)
public class ItemInHandRendererMixin {
    @Inject(method = "renderArmWithItem", at = @At("HEAD"), require = 0)
    private void neonix$before(AbstractClientPlayer player, float partialTick, float pitch, InteractionHand hand,
                               float swing, ItemStack stack, float equip, PoseStack pose,
                               SubmitNodeCollector collector, int light, CallbackInfo ci) {
        pose.pushPose();
        if (!Modules.HAND.enabled) {
            return;
        }
        HumanoidArm arm = hand == InteractionHand.MAIN_HAND ? player.getMainArm() : player.getMainArm().getOpposite();
        float side = arm == HumanoidArm.RIGHT ? 1f : -1f;
        // point around which the item is scaled and rotated
        float px = 0.56f * side;
        float py = -0.52f;
        float pz = -0.72f;
        switch (Modules.HAND.modes[Modules.HAND.mode]) {
            case "Low" -> pose.translate(0f, -0.18f, 0f);
            case "Far" -> pose.translate(0.12f * side, 0f, -0.35f);
            case "Small", "Big" -> {
                float size = Modules.HAND.modes[Modules.HAND.mode].equals("Small") ? 0.65f : 1.3f;
                pose.translate(px, py, pz);
                pose.scale(size, size, size);
                pose.translate(-px, -py, -pz);
            }
            default -> {
                float angle = Modules.HAND.modes[Modules.HAND.mode].equals("Spin")
                        ? (System.currentTimeMillis() % 3000L) / 3000f * 360f : 25f;
                pose.translate(px, py, pz);
                pose.mulPose(Axis.ZP.rotationDegrees(angle * side));
                pose.translate(-px, -py, -pz);
            }
        }
    }

    @Inject(method = "renderArmWithItem", at = @At("RETURN"), require = 0)
    private void neonix$after(AbstractClientPlayer player, float partialTick, float pitch, InteractionHand hand,
                              float swing, ItemStack stack, float equip, PoseStack pose,
                              SubmitNodeCollector collector, int light, CallbackInfo ci) {
        pose.popPose();
    }
}
