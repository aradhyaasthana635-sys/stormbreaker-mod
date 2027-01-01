package com.thor.stormbreaker.progression;

import com.mojang.serialization.Codec;
import com.thor.stormbreaker.StormbreakerMod;
import com.thor.stormbreaker.power.ThorPowers;
import com.thor.stormbreaker.registry.ModItems;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * The first time a player obtains Stormbreaker, they are also given Mjolnir.
 * Whenever they newly obtain either weapon, they are given any missing Thor armor.
 */
public final class ThorProgression {
    private static final AttachmentType<Boolean> MJOLNIR_GRANTED = AttachmentRegistry.create(
            StormbreakerMod.id("mjolnir_granted"),
            builder -> builder.persistent(Codec.BOOL).copyOnDeath());

    private static final Set<UUID> HAD_WEAPON = new HashSet<>();

    private ThorProgression() {
    }

    public static void register() {
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (server.getTickCount() % 20 != 0) {
                return;
            }
            for (ServerPlayer player : server.getPlayerList().getPlayers()) {
                addWindBurst(player);
                if (!player.getAttachedOrElse(MJOLNIR_GRANTED, false) && ThorWorthiness.isWorthy(player)
                        && hasStormbreaker(player)) {
                    grant(player);
                }
                if (!hasWeapon(player)) {
                    HAD_WEAPON.remove(player.getUUID());
                } else if (HAD_WEAPON.add(player.getUUID())) {
                    grantArmor(player);
                }
            }
        });
        ServerPlayConnectionEvents.DISCONNECT.register(
                (handler, server) -> HAD_WEAPON.remove(handler.player.getUUID()));
    }

    private static void addWindBurst(ServerPlayer player) {
        for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
            ItemStack stack = player.getInventory().getItem(slot);
            if (ThorPowers.isWeapon(stack)) {
                enchant(player, stack, Enchantments.WIND_BURST, 3);
            }
        }
    }

    private static boolean hasStormbreaker(ServerPlayer player) {
        for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
            if (player.getInventory().getItem(slot).is(ModItems.STORMBREAKER)) {
                return true;
            }
        }
        return false;
    }

    private static boolean hasWeapon(ServerPlayer player) {
        for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
            if (ThorPowers.isWeapon(player.getInventory().getItem(slot))) {
                return true;
            }
        }
        return false;
    }

    private static void grantArmor(ServerPlayer player) {
        ItemStack helmet = new ItemStack(ModItems.THOR_HELMET);
        enchant(player, helmet, Enchantments.RESPIRATION, 3);
        enchant(player, helmet, Enchantments.AQUA_AFFINITY, 1);

        ItemStack chestplate = new ItemStack(ModItems.THOR_CHESTPLATE);

        ItemStack leggings = new ItemStack(ModItems.THOR_LEGGINGS);
        enchant(player, leggings, Enchantments.SWIFT_SNEAK, 3);

        ItemStack boots = new ItemStack(ModItems.THOR_BOOTS);
        enchant(player, boots, Enchantments.FEATHER_FALLING, 4);
        enchant(player, boots, Enchantments.DEPTH_STRIDER, 3);
        enchant(player, boots, Enchantments.SOUL_SPEED, 3);

        equip(player, EquipmentSlot.HEAD, helmet);
        equip(player, EquipmentSlot.CHEST, chestplate);
        equip(player, EquipmentSlot.LEGS, leggings);
        equip(player, EquipmentSlot.FEET, boots);
    }

    private static void enchant(ServerPlayer player, ItemStack stack, ResourceKey<Enchantment> key, int level) {
        stack.enchant(player.level().registryAccess()
                .lookupOrThrow(Registries.ENCHANTMENT)
                .getOrThrow(key), level);
    }

    /** Gives a missing piece with the shared enchantments, and wears it in place of other armor. */
    private static void equip(ServerPlayer player, EquipmentSlot slot, ItemStack stack) {
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            if (player.getInventory().getItem(i).is(stack.getItem())) {
                return;
            }
        }
        if (player.getItemBySlot(slot).is(stack.getItem())) {
            return;
        }
        enchant(player, stack, Enchantments.PROTECTION, 4);
        enchant(player, stack, Enchantments.THORNS, 3);
        enchant(player, stack, Enchantments.UNBREAKING, 3);
        enchant(player, stack, Enchantments.MENDING, 1);
        ItemStack old = player.getItemBySlot(slot).copy();
        player.setItemSlot(slot, stack);
        if (!old.isEmpty() && !player.getInventory().add(old)) {
            player.drop(old, false);
        }
    }

    private static void grant(ServerPlayer player) {
        player.setAttached(MJOLNIR_GRANTED, true);
        ItemStack mjolnir = new ItemStack(ModItems.MJOLNIR);
        if (!player.getInventory().add(mjolnir)) {
            player.drop(mjolnir, false);
        }
        player.displayClientMessage(Component.translatable("message.stormbreaker.worthy"), false);
    }
}
