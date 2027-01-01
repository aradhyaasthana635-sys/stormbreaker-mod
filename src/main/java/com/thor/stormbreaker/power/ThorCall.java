package com.thor.stormbreaker.power;

import com.thor.stormbreaker.entity.ThrownWeaponEntity;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

import java.util.ArrayList;
import java.util.List;

/** K: dropped weapons that you last carried fly back to you. */
public final class ThorCall {
    private static final String OWNER = "thor_owner";

    private ThorCall() {
    }

    public static void register() {
        // Remember who last carried each weapon.
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (server.getTickCount() % 5 != 0) {
                return;
            }
            for (ServerPlayer player : server.getPlayerList().getPlayers()) {
                String id = player.getUUID().toString();
                for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
                    ItemStack stack = player.getInventory().getItem(slot);
                    if (ThorPowers.isWeapon(stack) && !id.equals(ownerOf(stack))) {
                        CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> tag.putString(OWNER, id));
                    }
                }
            }
        });
    }

    private static String ownerOf(ItemStack stack) {
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        return data == null ? "" : data.copyTag().getStringOr(OWNER, "");
    }

    public static void call(ServerPlayer player) {
        String id = player.getUUID().toString();
        ServerLevel here = (ServerLevel) player.level();
        List<ItemEntity> found = new ArrayList<>();
        for (ServerLevel level : here.getServer().getAllLevels()) {
            for (Entity entity : level.getAllEntities()) {
                if (entity instanceof ItemEntity item && item.isAlive()
                        && ThorPowers.isWeapon(item.getItem()) && id.equals(ownerOf(item.getItem()))) {
                    found.add(item);
                }
            }
        }
        if (found.isEmpty()) {
            player.displayClientMessage(Component.translatable("message.stormbreaker.no_answer"), true);
            return;
        }
        for (ItemEntity item : found) {
            ItemStack stack = item.getItem().copy();
            boolean near = item.level() == here && item.distanceTo(player) <= 40.0F;
            if (near) {
                ThrownWeaponEntity weapon = new ThrownWeaponEntity(here, player, stack,
                        player.getInventory().getSelectedSlot(), false);
                weapon.setPos(item.getX(), item.getY() + 0.5, item.getZ());
                weapon.summon();
                item.discard();
                here.addFreshEntity(weapon);
            } else {
                // Too far to animate, so it goes straight into the inventory.
                item.discard();
                ThorLightning.visual(here, player.position());
                ThorAura.start(player, 100);
                if (!player.getInventory().add(stack)) {
                    player.drop(stack, false);
                }
            }
        }
    }
}
