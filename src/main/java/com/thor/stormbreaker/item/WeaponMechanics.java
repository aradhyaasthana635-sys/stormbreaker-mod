package com.thor.stormbreaker.item;

import com.thor.stormbreaker.entity.ThrownWeaponEntity;
import com.thor.stormbreaker.power.ThorLightning;
import com.thor.stormbreaker.registry.ModItems;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Behaviour shared by Stormbreaker and Mjolnir. */
public final class WeaponMechanics {
    private WeaponMechanics() {
    }

    public static InteractionResult throwWeapon(Level level, Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        ServerLevel serverLevel = (ServerLevel) level;
        int slot = hand == InteractionHand.OFF_HAND ? 40 : player.getInventory().getSelectedSlot();
        ThrownWeaponEntity thrown = new ThrownWeaponEntity(serverLevel, player, held.copy(), slot,
                player.isShiftKeyDown());
        serverLevel.addFreshEntity(thrown);
        player.setItemInHand(hand, ItemStack.EMPTY);
        serverLevel.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.TRIDENT_RETURN, SoundSource.PLAYERS, 1.0F, 0.6F);
        return InteractionResult.SUCCESS;
    }

    private static boolean canSmash(LivingEntity attacker) {
        return attacker.fallDistance > 1.5 && !attacker.isFallFlying();
    }

    /** Same fall-damage curve as the vanilla Mace, including Density. */
    public static float smashBonus(Entity target, DamageSource source) {
        if (!(source.getDirectEntity() instanceof LivingEntity attacker) || !canSmash(attacker)) {
            return 0.0F;
        }
        double fall = attacker.fallDistance;
        double bonus;
        if (fall <= 3.0) {
            bonus = 4.0 * fall;
        } else if (fall <= 8.0) {
            bonus = 12.0 + 2.0 * (fall - 3.0);
        } else {
            bonus = 22.0 + fall - 8.0;
        }
        if (attacker.level() instanceof ServerLevel level) {
            bonus += EnchantmentHelper.modifyFallBasedDamage(
                    level, attacker.getWeaponItem(), target, source, 0.0F) * fall;
        }
        return (float) bonus;
    }

    /** Runs after damage is dealt but before fall distance is cleared. */
    public static void onHit(LivingEntity target, LivingEntity attacker) {
        if (!(attacker.level() instanceof ServerLevel level)) {
            return;
        }
        if (canSmash(attacker)) {
            smashImpact(level, target, attacker);
            if (attacker.getWeaponItem().is(ModItems.STORMBREAKER)) {
                target.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 60, 6));
                target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 60, 1));
            }
        }
        if (attacker instanceof ServerPlayer player) {
            // Melee grants invulnerability frames which would otherwise swallow the bolt.
            target.invulnerableTime = 0;
            ThorLightning.strike(level, target.position(), player);
        }
    }

    private static void smashImpact(ServerLevel level, LivingEntity target, LivingEntity attacker) {
        boolean heavy = attacker.fallDistance > 5.0;
        level.playSound(null, target.getX(), target.getY(), target.getZ(),
                heavy ? SoundEvents.MACE_SMASH_GROUND_HEAVY : SoundEvents.MACE_SMASH_GROUND,
                SoundSource.PLAYERS, 1.0F, 1.0F);
        for (LivingEntity nearby : level.getEntitiesOfClass(LivingEntity.class,
                target.getBoundingBox().inflate(3.5),
                entity -> entity != attacker && entity != target && entity.isAlive()
                        && !attacker.isAlliedTo(entity))) {
            Vec3 away = nearby.position().subtract(target.position()).normalize();
            nearby.push(away.x * 0.9, 0.6, away.z * 0.9);
            nearby.hurtMarked = true;
        }
        Vec3 motion = attacker.getDeltaMovement();
        attacker.setDeltaMovement(motion.x, 0.01, motion.z);
        attacker.hurtMarked = true;
    }

    public static void afterHit(LivingEntity attacker) {
        if (canSmash(attacker)) {
            attacker.resetFallDistance();
        }
    }
}
