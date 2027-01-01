package com.thor.stormbreaker.progression;

import com.mojang.serialization.Codec;
import com.thor.stormbreaker.StormbreakerMod;
import com.thor.stormbreaker.power.ThorPowers;
import com.thor.stormbreaker.registry.ModItems;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;

/**
 * The first time a player obtains Stormbreaker, they are also given Mjolnir.
 * The first time they obtain either weapon, they are given Thor's enchanted armor.
 */
public final class ThorProgression {
    private static final AttachmentType<Boolean> MJOLNIR_GRANTED = AttachmentRegistry.create(
            StormbreakerMod.id("mjolnir_granted"),
            builder -> builder.persistent(Codec.BOOL).copyOnDeath());

    private static final AttachmentType<Boolean> ARMOR_GRANTED = AttachmentRegistry.create(
            StormbreakerMod.id("armor_granted"),
            builder -> builder.persistent(Codec.BOOL).copyOnDeath());

    private ThorProgression() {
    }

    public static void register() {
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (server.getTickCount() % 20 != 0) {
                return;
            }
            for (ServerPlayer player : server.getPlayerList().getPlayers()) {
                if (!player.getAttachedOrElse(MJOLNIR_GRANTED, false) && ThorWorthiness.isWorthy(player)
                        && hasStormbreaker(player)) {
                    grant(player);
                }
                if (!player.getAttachedOrElse(ARMOR_GRANTED, false) && hasWeapon(player)) {
                    grantArmor(player);
                }
            }
        });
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
        player.setAttached(ARMOR_GRANTED, true);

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

    /** Adds the enchantments every piece shares, then wears it or puts it in the inventory. */
    private static void equip(ServerPlayer player, EquipmentSlot slot, ItemStack stack) {
        enchant(player, stack, Enchantments.PROTECTION, 4);
        enchant(player, stack, Enchantments.THORNS, 3);
        enchant(player, stack, Enchantments.UNBREAKING, 3);
        enchant(player, stack, Enchantments.MENDING, 1);
        if (player.getItemBySlot(slot).isEmpty()) {
            player.setItemSlot(slot, stack);
        } else if (!player.getInventory().add(stack)) {
            player.drop(stack, false);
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
