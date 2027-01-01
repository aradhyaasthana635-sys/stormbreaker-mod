package com.thor.stormbreaker.progression;

import com.mojang.serialization.Codec;
import com.thor.stormbreaker.StormbreakerMod;
import com.thor.stormbreaker.registry.ModItems;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

/** The first time a player obtains Stormbreaker, they are also given Mjolnir. */
public final class ThorProgression {
    private static final AttachmentType<Boolean> MJOLNIR_GRANTED = AttachmentRegistry.create(
            StormbreakerMod.id("mjolnir_granted"),
            builder -> builder.persistent(Codec.BOOL).copyOnDeath());

    private ThorProgression() {
    }

    public static void register() {
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (server.getTickCount() % 20 != 0) {
                return;
            }
            for (ServerPlayer player : server.getPlayerList().getPlayers()) {
                if (!player.getAttachedOrElse(MJOLNIR_GRANTED, false) && hasStormbreaker(player)) {
                    grant(player);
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

    private static void grant(ServerPlayer player) {
        player.setAttached(MJOLNIR_GRANTED, true);
        ItemStack mjolnir = new ItemStack(ModItems.MJOLNIR);
        if (!player.getInventory().add(mjolnir)) {
            player.drop(mjolnir, false);
        }
        player.displayClientMessage(Component.translatable("message.stormbreaker.worthy"), false);
    }
}
