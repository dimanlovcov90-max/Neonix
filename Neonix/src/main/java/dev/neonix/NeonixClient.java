package dev.neonix;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;

public class NeonixClient implements ClientModInitializer {
    public static final String MOD_ID = "neonix";

    public static KeyMapping menuKey;
    public static KeyMapping zoomKey;

    @Override
    public void onInitializeClient() {
        Modules.load();

        KeyMapping.Category category = KeyMapping.Category.register(
                Identifier.fromNamespaceAndPath(MOD_ID, "main"));

        menuKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.neonix.menu", InputConstants.Type.KEYSYM, InputConstants.KEY_RSHIFT, category));
        zoomKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.neonix.zoom", InputConstants.Type.KEYSYM, InputConstants.KEY_C, category));

        ClientTickEvents.END_CLIENT_TICK.register(NeonixClient::tick);

        ClientLifecycleEvents.CLIENT_STOPPING.register(client -> {
            Effects.restore(client);
            Modules.save();
        });

        HudElementRegistry.attachElementAfter(
                VanillaHudElements.CHAT,
                Identifier.fromNamespaceAndPath(MOD_ID, "hud"),
                Hud::render);

        HudElementRegistry.replaceElement(VanillaHudElements.CROSSHAIR, original -> (graphics, delta) -> {
            if (!Extras.renderCrosshair(graphics)) {
                original.render(graphics, delta);
            }
        });

        WorldRenderEvents.AFTER_ENTITIES.register(Cosmetics::render);
        WorldRenderEvents.AFTER_ENTITIES.register(Fx::render);

        // Fires on the client and, in singleplayer, also on the server thread:
        // only the local player's swings are counted.
        AttackEntityCallback.EVENT.register((player, world, hand, entity, hitResult) -> {
            if (player instanceof LocalPlayer local && entity instanceof LivingEntity living) {
                Duel.onAttack(local, living);
                Extras.onAttack(living);
            }
            return InteractionResult.PASS;
        });
    }

    private static void tick(Minecraft mc) {
        while (menuKey.consumeClick()) {
            mc.setScreen(new MenuScreen());
        }
        Effects.tick(mc);
        Duel.tick(mc);
        Extras.tick(mc);
        World.tick(mc);
        Gps.tick(mc);
        Fx.tick(mc);
    }
}
