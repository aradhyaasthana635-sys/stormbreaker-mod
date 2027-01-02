package com.thor.stormbreaker.client;

import com.thor.stormbreaker.StormbreakerMod;
import com.thor.stormbreaker.network.AbilityPayload;
import com.thor.stormbreaker.network.CooldownPayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

import java.util.Map;
import java.util.TreeMap;

/** A bar for each power that is recharging, down the left side of the screen. */
public final class ThorHud {
    private record Timer(long start, long length) {
    }

    private static final Map<Integer, Timer> TIMERS = new TreeMap<>();

    private ThorHud() {
    }

    public static void register() {
        ClientPlayNetworking.registerGlobalReceiver(CooldownPayload.TYPE, (payload, context) ->
                TIMERS.put(payload.ability(), new Timer(System.currentTimeMillis(), payload.ticks() * 50L)));

        HudElementRegistry.addLast(StormbreakerMod.id("cooldowns"), (graphics, delta) -> draw(graphics));
    }

    private static String name(int ability) {
        return switch (ability) {
            case AbilityPayload.TARGETED_LIGHTNING -> "strike";
            case AbilityPayload.LIGHTNING_RING -> "ring";
            case AbilityPayload.BIFROST -> "travel";
            case AbilityPayload.GROUND_SMASH -> "ground_slam";
            case AbilityPayload.CALL -> "call";
            case AbilityPayload.BLAST -> "blast";
            case AbilityPayload.HUNT -> "hunt";
            case AbilityPayload.CHARGE_START -> "god_blast";
            case AbilityPayload.AWAKEN -> "awaken";
            case AbilityPayload.RELEASE_BLAST -> "release";
            case AbilityPayload.ICE_PRISON -> "ice";
            case AbilityPayload.VORTEX -> "vortex";
            case AbilityPayload.THUNDER_CLAP -> "clap";
            case AbilityPayload.CATACLYSM -> "cataclysm";
            default -> "guard";
        };
    }

    private static void draw(GuiGraphics graphics) {
        long now = System.currentTimeMillis();
        TIMERS.values().removeIf(timer -> now - timer.start() >= timer.length());
        Minecraft client = Minecraft.getInstance();
        int y = 40;
        for (Map.Entry<Integer, Timer> entry : TIMERS.entrySet()) {
            float done = (now - entry.getValue().start()) / (float) entry.getValue().length();
            graphics.fill(4, y, 106, y + 17, 0x90000000);
            graphics.drawString(client.font, Component.translatable("key.stormbreaker." + name(entry.getKey())),
                    7, y + 3, 0xFFFFFFFF);
            graphics.fill(7, y + 13, 103, y + 15, 0xFF303848);
            graphics.fill(7, y + 13, 7 + (int) (96 * done), y + 15, 0xFF50C8FF);
            y += 20;
        }
    }
}
