package com.thor.stormbreaker.power;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Crackling aura after an arrival or a power move. */
public final class ThorAura {
    private static final Map<UUID, Integer> UNTIL = new HashMap<>();

    private ThorAura() {
    }

    public static void start(ServerPlayer player, int ticks) {
        UNTIL.put(player.getUUID(), player.level().getServer().getTickCount() + ticks);
    }

    public static void register() {
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            for (ServerPlayer player : server.getPlayerList().getPlayers()) {
                ServerLevel level = (ServerLevel) player.level();
                if (UNTIL.getOrDefault(player.getUUID(), 0) > server.getTickCount()) {
                    level.sendParticles(ParticleTypes.ELECTRIC_SPARK, player.getX(), player.getY() + 1.0,
                            player.getZ(), 14, 0.5, 0.8, 0.5, 0.15);
                    double angle = server.getTickCount() * 0.6;
                    level.sendParticles(ParticleTypes.END_ROD, player.getX() + Math.cos(angle),
                            player.getY() + (server.getTickCount() % 20) * 0.1,
                            player.getZ() + Math.sin(angle), 1, 0.0, 0.0, 0.0, 0.0);
                }
            }
        });
    }
}
