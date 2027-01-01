package com.thor.stormbreaker.power;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;

/** Press C: leap (if standing), dive, and hit the ground with a shockwave. */
public final class ThorGroundSmash {
    private static final Map<UUID, Smash> ACTIVE = new HashMap<>();

    private static final class Smash {
        private int ticks;
        private int leapTicks;
        private double highest;
    }

    private ThorGroundSmash() {
    }

    public static void register() {
        ServerTickEvents.END_SERVER_TICK.register(ThorGroundSmash::tick);
    }

    public static void start(ServerPlayer player) {
        if (ACTIVE.containsKey(player.getUUID()) || player.isPassenger() || player.isInWater()) {
            return;
        }
        Smash smash = new Smash();
        smash.highest = player.getY();
        if (player.getAbilities().flying) {
            player.getAbilities().flying = false;
            player.onUpdateAbilities();
        }
        if (player.onGround()) {
            smash.leapTicks = 10;
            push(player, 1.2);
        } else {
            push(player, -2.5);
        }
        ACTIVE.put(player.getUUID(), smash);
    }

    private static void push(ServerPlayer player, double vertical) {
        Vec3 motion = player.getDeltaMovement();
        player.setDeltaMovement(motion.x, vertical, motion.z);
        player.hurtMarked = true;
    }

    private static void tick(MinecraftServer server) {
        Iterator<Map.Entry<UUID, Smash>> iterator = ACTIVE.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<UUID, Smash> entry = iterator.next();
            ServerPlayer player = server.getPlayerList().getPlayer(entry.getKey());
            Smash smash = entry.getValue();
            smash.ticks++;
            if (player == null || !player.isAlive() || player.isInWater()
                    || player.getAbilities().flying || smash.ticks > 200) {
                iterator.remove();
                continue;
            }
            smash.highest = Math.max(smash.highest, player.getY());
            if (smash.ticks < smash.leapTicks) {
                continue;
            }
            if (smash.ticks == smash.leapTicks) {
                push(player, -2.5);
            } else if (smash.ticks > smash.leapTicks + 2 && player.onGround()) {
                impact(player, smash.highest - player.getY());
                windBurst((ServerLevel) player.level(), player);
                iterator.remove();
            }
        }
    }

    private static void impact(ServerPlayer player, double height) {
        ServerLevel level = (ServerLevel) player.level();
        float damage = (float) Math.min(40.0, 12.0 + height);
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class,
                player.getBoundingBox().inflate(7.0, 3.0, 7.0),
                entity -> canHit(player, entity))) {
            target.hurtServer(level, level.damageSources().playerAttack(player), damage);
            Vec3 away = target.position().subtract(player.position()).normalize();
            target.push(away.x * 1.2, 0.8, away.z * 1.2);
            target.hurtMarked = true;
        }
        for (int i = 0; i < 48; i++) {
            double angle = Math.PI * 2.0 * i / 48;
            for (double radius = 2.0; radius <= 6.0; radius += 2.0) {
                level.sendParticles(ParticleTypes.CLOUD,
                        player.getX() + Math.cos(angle) * radius, player.getY() + 0.2,
                        player.getZ() + Math.sin(angle) * radius, 1, 0.1, 0.1, 0.1, 0.02);
            }
        }
        level.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.MACE_SMASH_GROUND_HEAVY, SoundSource.PLAYERS, 2.0F, 0.8F);
        // Breaks blocks. The explosion's own source is never hurt by it.
        level.explode(player, player.getX(), player.getY(), player.getZ(), 7.0F, Level.ExplosionInteraction.TNT);
        ThorLightning.strike(level, player.position(), player);
        for (int i = 0; i < 8; i++) {
            double angle = Math.PI * 2.0 * i / 8;
            ThorLightning.strike(level,
                    player.position().add(Math.cos(angle) * 6.0, 0.0, Math.sin(angle) * 6.0), player);
        }
    }

    private static void windBurst(ServerLevel level, ServerPlayer player) {
        level.sendParticles(ParticleTypes.GUST_EMITTER_LARGE, player.getX(), player.getY() + 0.5, player.getZ(),
                1, 0.0, 0.0, 0.0, 0.0);
        level.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.WIND_CHARGE_BURST, SoundSource.PLAYERS, 2.0F, 1.0F);
        push(player, 1.4);
        player.resetFallDistance();
    }

    private static boolean canHit(ServerPlayer player, LivingEntity entity) {
        if (entity == player || !entity.isAlive() || entity instanceof ArmorStand || player.isAlliedTo(entity)) {
            return false;
        }
        return !(entity instanceof Player other) || player.canHarmPlayer(other);
    }
}
