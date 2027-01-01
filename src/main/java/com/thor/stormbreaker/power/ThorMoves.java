package com.thor.stormbreaker.power;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.Comparator;
import java.util.List;

/** The chain lightning blast. */
public final class ThorMoves {
    private ThorMoves() {
    }

    /** A burst from the player that arcs to up to four nearby enemies, closest first. */
    public static void blast(ServerPlayer player) {
        ServerLevel level = (ServerLevel) player.level();
        List<LivingEntity> targets = level.getEntitiesOfClass(LivingEntity.class,
                        player.getBoundingBox().inflate(20.0), entity -> isEnemy(player, entity)).stream()
                .sorted(Comparator.comparingDouble(entity -> entity.distanceToSqr(player)))
                .limit(4)
                .toList();
        if (targets.isEmpty()) {
            player.displayClientMessage(Component.translatable("message.stormbreaker.no_enemy"), true);
            return;
        }
        ThorAura.start(player, 30);
        level.sendParticles(ParticleTypes.GUST_EMITTER_SMALL, player.getX(), player.getY() + 1.0, player.getZ(),
                1, 0.0, 0.0, 0.0, 0.0);
        level.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.PLAYERS, 2.0F, 1.5F);
        Vec3 from = player.position().add(0.0, 1.2, 0.0);
        for (LivingEntity target : targets) {
            Vec3 to = target.position().add(0.0, target.getBbHeight() * 0.5, 0.0);
            arc(level, from, to);
            target.invulnerableTime = 0;
            target.hurtServer(level, level.damageSources().playerAttack(player), 16.0F);
            Vec3 away = target.position().subtract(player.position()).normalize();
            target.push(away.x * 1.2, 0.5, away.z * 1.2);
            target.hurtMarked = true;
            ThorLightning.strike(level, target.position(), player);
            from = to;
        }
    }

    private static boolean isEnemy(ServerPlayer player, LivingEntity entity) {
        if (entity == player || !entity.isAlive() || entity.isAlliedTo(player)) {
            return false;
        }
        if (entity instanceof Player other) {
            return !other.isCreative() && !other.isSpectator() && player.canHarmPlayer(other);
        }
        return !(entity instanceof ArmorStand) && !ThorGoat.isGoat(entity);
    }

    private static void arc(ServerLevel level, Vec3 from, Vec3 to) {
        Vec3 path = to.subtract(from);
        int steps = Math.max(1, (int) (path.length() * 4.0));
        for (int i = 0; i <= steps; i++) {
            Vec3 point = from.add(path.scale(i / (double) steps));
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK, point.x, point.y, point.z,
                    3, 0.12, 0.12, 0.12, 0.0);
        }
    }
}
