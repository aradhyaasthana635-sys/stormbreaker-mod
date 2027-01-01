package com.thor.stormbreaker.progression;

import com.mojang.serialization.Codec;
import com.thor.stormbreaker.StormbreakerMod;
import com.thor.stormbreaker.power.ThorPowers;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.player.Player;

/** Every 25 enemies defeated raises the weapon level, up to 10. */
public final class ThorUpgrades {
    private static final AttachmentType<Integer> KILLS = AttachmentRegistry.create(
            StormbreakerMod.id("weapon_kills"),
            builder -> builder.persistent(Codec.INT).copyOnDeath());

    private ThorUpgrades() {
    }

    private static int level(ServerPlayer player) {
        return Math.min(10, player.getAttachedOrElse(KILLS, 0) / 25);
    }

    /** Extra melee damage: 1.5 per weapon level. */
    public static float bonus(DamageSource source) {
        return source.getEntity() instanceof ServerPlayer player ? level(player) * 1.5F : 0.0F;
    }

    public static void register() {
        ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
            if (source.getEntity() instanceof ServerPlayer player && ThorPowers.isHoldingWeapon(player)
                    && (entity.getType().getCategory() == MobCategory.MONSTER || entity instanceof Player)) {
                int before = level(player);
                player.setAttached(KILLS, player.getAttachedOrElse(KILLS, 0) + 1);
                if (level(player) > before) {
                    player.displayClientMessage(
                            Component.translatable("message.stormbreaker.level_up", level(player)), false);
                }
            }
        });
    }
}
