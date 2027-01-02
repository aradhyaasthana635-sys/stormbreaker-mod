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
import net.minecraft.client.Minecraft;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.phys.Vec3;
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

        KeyMapping godBlast = key("god_blast", GLFW.GLFW_KEY_Z, category);
        KeyMapping thunderstorm = key("thunderstorm", GLFW.GLFW_KEY_U, category);
        KeyMapping awaken = key("awaken", GLFW.GLFW_KEY_I, category);
        KeyMapping shield = key("shield", GLFW.GLFW_KEY_O, category);
        boolean[] charging = {false};
        ThorHud.register();

        KeyMapping release = key("release", GLFW.GLFW_KEY_X, category);
        KeyMapping wheel = key("wheel", GLFW.GLFW_KEY_LEFT_ALT, category);

        KeyMapping ice = key("ice", GLFW.GLFW_KEY_P, category);
        KeyMapping vortex = key("vortex", GLFW.GLFW_KEY_COMMA, category);
        KeyMapping clap = key("clap", GLFW.GLFW_KEY_PERIOD, category);
        KeyMapping cataclysm = key("cataclysm", GLFW.GLFW_KEY_SEMICOLON, category);
        ThorAnimations.register();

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
            send(thunderstorm, AbilityPayload.THUNDERSTORM);
            send(awaken, AbilityPayload.AWAKEN);
            send(shield, AbilityPayload.SHIELD);
            send(release, AbilityPayload.RELEASE_BLAST);
            send(ice, AbilityPayload.ICE_PRISON);
            send(vortex, AbilityPayload.VORTEX);
            send(clap, AbilityPayload.THUNDER_CLAP);
            send(cataclysm, AbilityPayload.CATACLYSM);
            // Keep the Bifrost map up to date with where you have been.
            if (client.player != null && client.player.tickCount % 60 == 0) {
                BifrostMap.scan(client, 8);
            }
            while (wheel.consumeClick()) {
                if (client.screen == null && client.player != null
                        && ClientPlayNetworking.canSend(AbilityPayload.TYPE)) {
                    client.setScreen(new MoveWheelScreen());
                }
            }
            // Hold to charge, let go to fire.
            while (godBlast.consumeClick()) {
                // Presses are read from isDown below.
            }
            if (godBlast.isDown() != charging[0] && ClientPlayNetworking.canSend(AbilityPayload.TYPE)) {
                charging[0] = godBlast.isDown();
                ClientPlayNetworking.send(new AbilityPayload(
                        charging[0] ? AbilityPayload.CHARGE_START : AbilityPayload.CHARGE_RELEASE));
            }
            awakenedEyes(client);
        });
    }

    /** Glowing eyes on your own player, only while the camera is outside your head. */
    private static void awakenedEyes(Minecraft client) {
        if (client.player == null || client.level == null || client.options.getCameraType().isFirstPerson()
                || !client.player.hasEffect(MobEffects.GLOWING)) {
            return;
        }
        Vec3 look = client.player.getLookAngle();
        Vec3 side = new Vec3(-look.z, 0.0, look.x).normalize().scale(0.13);
        Vec3 front = client.player.getEyePosition().add(look.scale(0.32));
        DustParticleOptions glow = new DustParticleOptions(0x80E8FF, 0.35F);
        for (Vec3 eye : new Vec3[]{front.add(side), front.subtract(side)}) {
            client.level.addParticle(glow, eye.x, eye.y, eye.z, 0.0, 0.0, 0.0);
        }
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
