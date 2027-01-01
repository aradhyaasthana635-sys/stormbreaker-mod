package com.thor.stormbreaker.power;

import com.thor.stormbreaker.entity.ThrownWeaponEntity;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** H: weapons circle the owner or come back. Y: attack whoever was announced, until it dies. */
public final class ThorGuard {
    private static final Map<UUID, List<ThrownWeaponEntity>> GUARDS = new HashMap<>();
    private static final Map<UUID, LivingEntity> SUGGESTED = new HashMap<>();

    private ThorGuard() {
    }

    public static void register() {
        ServerTickEvents.END_SERVER_TICK.register(ThorGuard::tick);
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> returnAll(handler.player));
    }

    public static void toggle(ServerPlayer player) {
        List<ThrownWeaponEntity> active = GUARDS.remove(player.getUUID());
        SUGGESTED.remove(player.getUUID());
        if (active != null && active.stream().anyMatch(weapon -> !weapon.isRemoved())) {
            active.forEach(ThrownWeaponEntity::recall);
            player.displayClientMessage(Component.translatable("message.stormbreaker.recalled"), true);
            return;
        }

        ServerLevel level = (ServerLevel) player.level();
        List<ThrownWeaponEntity> weapons = new ArrayList<>();
        List<ItemStack> taken = new ArrayList<>();
        for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
            ItemStack stack = player.getInventory().getItem(slot);
            if (!ThorPowers.isWeapon(stack) || taken.stream().anyMatch(other -> other.is(stack.getItem()))) {
                continue;
            }
            ItemStack copy = stack.copy();
            ThrownWeaponEntity weapon = new ThrownWeaponEntity(level, player, copy, slot, false);
            weapon.startGuard(Math.PI * weapons.size());
            level.addFreshEntity(weapon);
            player.getInventory().setItem(slot, ItemStack.EMPTY);
            taken.add(copy);
            weapons.add(weapon);
        }
        if (!weapons.isEmpty()) {
            GUARDS.put(player.getUUID(), weapons);
        }
    }

    public static void attack(ServerPlayer player) {
        List<ThrownWeaponEntity> weapons = GUARDS.get(player.getUUID());
        LivingEntity target = SUGGESTED.remove(player.getUUID());
        if (weapons == null || target == null || !target.isAlive() || target.level() != player.level()) {
            return;
        }
        weapons.forEach(weapon -> weapon.setGuardTarget(target));
    }

    /** Puts circling weapons straight back into the inventory. */
    public static void returnAll(ServerPlayer player) {
        List<ThrownWeaponEntity> weapons = GUARDS.remove(player.getUUID());
        SUGGESTED.remove(player.getUUID());
        if (weapons != null) {
            weapons.forEach(weapon -> weapon.returnNow(player));
        }
    }

    private static void tick(MinecraftServer server) {
        for (UUID id : new ArrayList<>(GUARDS.keySet())) {
            ServerPlayer player = server.getPlayerList().getPlayer(id);
            List<ThrownWeaponEntity> weapons = GUARDS.get(id);
            weapons.removeIf(ThrownWeaponEntity::isRemoved);
            if (player == null || weapons.isEmpty()) {
                GUARDS.remove(id);
                SUGGESTED.remove(id);
                continue;
            }
            // A weapon left behind in unloaded chunks would stop ticking, so bring it home.
            if (player.isAlive() && weapons.stream().anyMatch(
                    weapon -> weapon.level() != player.level() || weapon.distanceTo(player) > 48.0F)) {
                returnAll(player);
                continue;
            }
            if (server.getTickCount() % 20 == 0 && weapons.stream().noneMatch(ThrownWeaponEntity::isAttacking)) {
                suggest(player);
            }
        }
    }

    private static void suggest(ServerPlayer player) {
        ServerLevel level = (ServerLevel) player.level();
        LivingEntity nearest = level.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(8.0),
                        entity -> isTarget(player, entity)).stream()
                .min(Comparator.comparingDouble(entity -> entity.distanceToSqr(player)))
                .orElse(null);
        if (nearest == null) {
            SUGGESTED.remove(player.getUUID());
            return;
        }
        SUGGESTED.put(player.getUUID(), nearest);
        player.displayClientMessage(
                Component.translatable("message.stormbreaker.attack", nearest.getDisplayName()), true);
    }

    private static boolean isTarget(ServerPlayer player, LivingEntity entity) {
        if (entity == player || !entity.isAlive() || entity instanceof ArmorStand || entity.isAlliedTo(player)) {
            return false;
        }
        return !(entity instanceof Player other)
                || (!other.isCreative() && !other.isSpectator() && player.canHarmPlayer(other));
    }
}
