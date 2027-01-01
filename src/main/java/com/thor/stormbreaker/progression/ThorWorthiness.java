package com.thor.stormbreaker.progression;

import com.mojang.serialization.Codec;
import com.thor.stormbreaker.StormbreakerMod;
import com.thor.stormbreaker.power.ThorPowers;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.Level;

/** Killing a villager or a peaceful mob makes a player unworthy. */
public final class ThorWorthiness {
    private static final AttachmentType<Boolean> UNWORTHY = AttachmentRegistry.create(
            StormbreakerMod.id("unworthy"),
            builder -> builder.persistent(Codec.BOOL).copyOnDeath());

    private static final AttachmentType<Boolean> HERO_SEEN = AttachmentRegistry.create(
            StormbreakerMod.id("hero_seen"),
            builder -> builder.persistent(Codec.BOOL).copyOnDeath());

    private ThorWorthiness() {
    }

    public static boolean isWorthy(ServerPlayer player) {
        return !player.getAttachedOrElse(UNWORTHY, false);
    }

    private static void redeem(ServerPlayer player) {
        if (!isWorthy(player)) {
            player.setAttached(UNWORTHY, false);
            player.displayClientMessage(Component.translatable("message.stormbreaker.redeemed"), false);
        }
    }

    private static void checkRedemption(MinecraftServer server) {
        // A newly earned Hero of the Village counts once.
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            boolean hero = player.hasEffect(MobEffects.HERO_OF_THE_VILLAGE);
            if (hero != player.getAttachedOrElse(HERO_SEEN, false)) {
                player.setAttached(HERO_SEEN, hero);
                if (hero) {
                    redeem(player);
                }
            }
        }
        // The dragon does not die like other mobs, so watch its death animation.
        ServerLevel end = server.getLevel(Level.END);
        if (end != null && end.getDragons().stream().anyMatch(dragon -> dragon.dragonDeathTime > 0)) {
            end.players().forEach(ThorWorthiness::redeem);
        }
    }

    public static void register() {
        ServerTickEvents.END_SERVER_TICK.register(ThorWorthiness::checkRedemption);

        ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
            if (!isPeaceful(entity)) {
                return;
            }
            if (source.getEntity() instanceof ServerPlayer killer) {
                mark(killer);
            } else if (source.is(DamageTypeTags.IS_LIGHTNING) && entity.level() instanceof ServerLevel level) {
                // Lightning has no attacker, so blame whoever was just calling it nearby.
                for (ServerPlayer player : level.players()) {
                    if (ThorPowers.recentlyCast(player) && player.distanceTo(entity) < 64.0F) {
                        mark(player);
                    }
                }
            }
        });
    }

    public static boolean isPeaceful(LivingEntity entity) {
        EntityType<?> type = entity.getType();
        MobCategory category = type.getCategory();
        return type == EntityType.VILLAGER || type == EntityType.WANDERING_TRADER
                || category == MobCategory.CREATURE || category == MobCategory.AMBIENT
                || category == MobCategory.WATER_CREATURE || category == MobCategory.WATER_AMBIENT
                || category == MobCategory.UNDERGROUND_WATER_CREATURE || category == MobCategory.AXOLOTLS;
    }

    private static void mark(ServerPlayer player) {
        if (isWorthy(player)) {
            player.setAttached(UNWORTHY, true);
            player.displayClientMessage(Component.translatable("message.stormbreaker.unworthy"), false);
        }
    }
}
