package com.thor.stormbreaker.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.thor.stormbreaker.StormbreakerMod;
import com.thor.stormbreaker.network.AbilityPayload;
import com.thor.stormbreaker.network.BifrostPayload;
import com.thor.stormbreaker.registry.ModEntities;
import com.thor.stormbreaker.registry.ModItems;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.ArmorRenderer;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.client.KeyMapping;
import org.lwjgl.glfw.GLFW;

public class StormbreakerClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        EntityRendererRegistry.register(ModEntities.THROWN_WEAPON, ThrownWeaponRenderer::new);
        ArmorRenderer.register(new ThorArmorRenderer(),
                ModItems.THOR_HELMET, ModItems.THOR_CHESTPLATE,
                ModItems.THOR_LEGGINGS, ModItems.THOR_BOOTS);

        KeyMapping.Category category = KeyMapping.Category.register(StormbreakerMod.id("main"));
        KeyMapping lightning = key("strike", GLFW.GLFW_KEY_N, category);
        KeyMapping ring = key("ring", GLFW.GLFW_KEY_V, category);
        KeyMapping bifrost = key("bifrost_menu", GLFW.GLFW_KEY_M, category);

        KeyMapping smash = key("ground_slam", GLFW.GLFW_KEY_C, category);

        KeyMapping guard = key("guard", GLFW.GLFW_KEY_H, category);
        KeyMapping attack = key("attack", GLFW.GLFW_KEY_Y, category);

        KeyMapping call = key("call", GLFW.GLFW_KEY_K, category);

        KeyMapping blast = key("blast", GLFW.GLFW_KEY_J, category);

        KeyMapping hunt = key("hunt", GLFW.GLFW_KEY_B, category);

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            send(lightning, AbilityPayload.TARGETED_LIGHTNING);
            send(ring, AbilityPayload.LIGHTNING_RING);
            while (bifrost.consumeClick()) {
                if (client.screen == null && client.player != null
                        && ClientPlayNetworking.canSend(BifrostPayload.TYPE)) {
                    client.setScreen(new BifrostScreen());
                }
            }
            send(smash, AbilityPayload.GROUND_SMASH);
            send(guard, AbilityPayload.GUARD_TOGGLE);
            send(attack, AbilityPayload.GUARD_ATTACK);
            send(call, AbilityPayload.CALL);
            send(blast, AbilityPayload.BLAST);
            send(hunt, AbilityPayload.HUNT);
        });
    }

    private static KeyMapping key(String name, int code, KeyMapping.Category category) {
        return KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.stormbreaker." + name, InputConstants.Type.KEYSYM, code, category));
    }

    private static void send(KeyMapping key, int ability) {
        while (key.consumeClick()) {
            if (ClientPlayNetworking.canSend(AbilityPayload.TYPE)) {
                ClientPlayNetworking.send(new AbilityPayload(ability));
            }
        }
    }
}
