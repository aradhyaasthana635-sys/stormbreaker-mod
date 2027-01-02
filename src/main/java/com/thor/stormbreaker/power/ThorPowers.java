package com.thor.stormbreaker.power;

import com.thor.stormbreaker.registry.ModItems;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.item.v1.EnchantmentEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.util.TriState;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantments;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public final class ThorPowers {
    private static final Set<UUID> GRANTED_FLIGHT = new HashSet<>();
    private static final Map<UUID, Integer> WEAPON_IN_AIR_UNTIL = new HashMap<>();
    private static final Map<UUID, Integer> CASTER_SAFE_UNTIL = new HashMap<>();

    private ThorPowers() {
    }

    public static void register() {
        ServerTickEvents.END_SERVER_TICK.register(ThorPowers::tick);

        // A Stormbreaker smash knocks the shield down before the damage lands.
        AttackEntityCallback.EVENT.register((attacker, level, hand, entity, hit) -> {
            if (attacker instanceof ServerPlayer player && player.getMainHandItem().is(ModItems.STORMBREAKER)
                    && player.fallDistance > 1.5 && entity instanceof LivingEntity target && target.isBlocking()) {
                ItemStack shield = target.getUseItem().copy();
                target.stopUsingItem();
                if (target instanceof ServerPlayer blocked) {
                    blocked.getCooldowns().addCooldown(shield, 100);
                }
            }
            return InteractionResult.PASS;
        });

        ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) ->
                !(entity instanceof ServerPlayer player && isImmune(player, source)));

        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> revokeFlight(handler.player));

        // Lightning would otherwise destroy a dropped weapon.
        ServerEntityEvents.ENTITY_LOAD.register((entity, level) -> {
            if (entity instanceof ItemEntity item && isThorGear(item.getItem())) {
                item.setInvulnerable(true);
            }
        });

        // Thor's armor can never receive Blast Protection.
        EnchantmentEvents.ALLOW_ENCHANTING.register((enchantment, target, context) ->
                isThorArmor(target) && enchantment.is(Enchantments.BLAST_PROTECTION)
                        ? TriState.FALSE : TriState.DEFAULT);
    }

    public static boolean isWeapon(ItemStack stack) {
        return stack.is(ModItems.STORMBREAKER) || stack.is(ModItems.MJOLNIR);
    }

    private static boolean isThorArmor(ItemStack stack) {
        return stack.is(ModItems.THOR_HELMET) || stack.is(ModItems.THOR_CHESTPLATE)
                || stack.is(ModItems.THOR_LEGGINGS) || stack.is(ModItems.THOR_BOOTS);
    }

    private static boolean isThorGear(ItemStack stack) {
        return isWeapon(stack) || isThorArmor(stack);
    }

    public static boolean isHoldingWeapon(ServerPlayer player) {
        return isWeapon(player.getMainHandItem()) || isWeapon(player.getOffhandItem());
    }

    private static boolean hasFullSet(ServerPlayer player) {
        return player.getItemBySlot(EquipmentSlot.HEAD).is(ModItems.THOR_HELMET)
                && player.getItemBySlot(EquipmentSlot.CHEST).is(ModItems.THOR_CHESTPLATE)
                && player.getItemBySlot(EquipmentSlot.LEGS).is(ModItems.THOR_LEGGINGS)
                && player.getItemBySlot(EquipmentSlot.FEET).is(ModItems.THOR_BOOTS);
    }

    private static int now(ServerPlayer player) {
        return player.level().getServer().getTickCount();
    }

    public static void protectCaster(ServerPlayer player) {
        CASTER_SAFE_UNTIL.put(player.getUUID(), now(player) + 100);
    }

    public static void keepFlight(ServerPlayer player) {
        WEAPON_IN_AIR_UNTIL.put(player.getUUID(), now(player) + 2);
    }

    public static boolean recentlyCast(ServerPlayer player) {
        return CASTER_SAFE_UNTIL.getOrDefault(player.getUUID(), 0) > now(player);
    }

    private static boolean isImmune(ServerPlayer player, DamageSource source) {
        boolean lightning = source.is(DamageTypeTags.IS_LIGHTNING);
        boolean fire = source.is(DamageTypeTags.IS_FIRE);
        if (!lightning && !fire) {
            return false;
        }
        if (hasFullSet(player) || recentlyCast(player)) {
            return true;
        }
        return lightning && isHoldingWeapon(player);
    }

    private static void tick(MinecraftServer server) {
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (hasFullSet(player) || recentlyCast(player)) {
                player.clearFire();
            }

            boolean holding = isHoldingWeapon(player);
            if (holding && player.getAbilities().flying && player.isSprinting() && server.getTickCount() % 3 == 0) {
                ServerLevel world = (ServerLevel) player.level();
                world.sendParticles(ParticleTypes.END_ROD, player.getX(), player.getY() + 0.8, player.getZ(),
                        8, 0.4, 0.4, 0.4, 0.02);
                world.sendParticles(ParticleTypes.CLOUD, player.getX(), player.getY() + 0.8, player.getZ(),
                        4, 0.2, 0.2, 0.2, 0.05);
            }
            boolean weaponInAir = WEAPON_IN_AIR_UNTIL.getOrDefault(player.getUUID(), 0) > now(player);

            if (holding && server.getTickCount() % 10 == 0) {
                player.addEffect(new MobEffectInstance(MobEffects.STRENGTH, 30, 1, true, false, true));
                player.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 30, 1, true, false, true));
                player.addEffect(new MobEffectInstance(MobEffects.SPEED, 30, 1, true, false, true));
            }

            if (holding && player.getAbilities().flying && server.getTickCount() % 2 == 0) {
                ((ServerLevel) player.level()).sendParticles(ParticleTypes.ELECTRIC_SPARK,
                        player.getX(), player.getY() + 0.3, player.getZ(), 4, 0.25, 0.2, 0.25, 0.05);
            }

            if (holding || weaponInAir) {
                grantFlight(player);
            } else if (GRANTED_FLIGHT.contains(player.getUUID())) {
                boolean wasFlying = player.getAbilities().flying;
                revokeFlight(player);
                if (wasFlying) {
                    player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 100, 0));
                }
            }
        }
    }

    private static void grantFlight(ServerPlayer player) {
        if (player.isCreative() || player.isSpectator() || player.getAbilities().mayfly) {
            return;
        }
        player.getAbilities().mayfly = true;
        player.getAbilities().setFlyingSpeed(0.11F);
        player.onUpdateAbilities();
        GRANTED_FLIGHT.add(player.getUUID());
    }

    private static void revokeFlight(ServerPlayer player) {
        if (!GRANTED_FLIGHT.remove(player.getUUID()) || player.isCreative() || player.isSpectator()) {
            return;
        }
        player.getAbilities().mayfly = false;
        player.getAbilities().setFlyingSpeed(0.05F);
        player.getAbilities().flying = false;
        player.onUpdateAbilities();
    }
}
