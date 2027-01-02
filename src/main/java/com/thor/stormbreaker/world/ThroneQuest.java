package com.thor.stormbreaker.world;

import com.mojang.serialization.Codec;
import com.thor.stormbreaker.StormbreakerMod;
import com.thor.stormbreaker.power.ThorLightning;
import com.thor.stormbreaker.registry.ModItems;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Right-click the throne: defeat Hela, Loki and Surtur, then return for the royal reward. */
public final class ThroneQuest {
    private static final int ACCEPTED = 1;
    private static final int HELA = 2;
    private static final int LOKI = 4;
    private static final int SURTUR = 8;
    private static final int DONE = 16;
    private static final int ALL_BOSSES = HELA | LOKI | SURTUR;

    private static final AttachmentType<Integer> PROGRESS = AttachmentRegistry.create(
            StormbreakerMod.id("throne_quest"), builder -> builder.persistent(Codec.INT).copyOnDeath());

    private ThroneQuest() {
    }

    private static boolean isThrone(BlockPos pos) {
        return pos.getX() == 0 && (pos.getZ() == -10 || pos.getZ() == -9) && pos.getY() >= 101 && pos.getY() <= 104;
    }

    public static void register() {
        UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
            if (hand != InteractionHand.MAIN_HAND || !level.dimension().equals(Asgard.KEY)
                    || !isThrone(hit.getBlockPos())) {
                return InteractionResult.PASS;
            }
            if (player instanceof ServerPlayer serverPlayer) {
                visit(serverPlayer);
            }
            return InteractionResult.SUCCESS;
        });
    }

    private static void visit(ServerPlayer player) {
        int progress = player.getAttachedOrElse(PROGRESS, 0);
        if ((progress & DONE) != 0) {
            tell(player, "message.stormbreaker.quest_done");
        } else if ((progress & ACCEPTED) == 0) {
            player.setAttached(PROGRESS, ACCEPTED);
            tell(player, "message.stormbreaker.quest_start");
            give(player, new ItemStack(ModItems.HEL_CROWN));
            give(player, new ItemStack(ModItems.LOKI_CHARM));
            give(player, new ItemStack(ModItems.SURTUR_EMBER));
        } else if ((progress & ALL_BOSSES) == ALL_BOSSES) {
            player.setAttached(PROGRESS, progress | DONE);
            tell(player, "message.stormbreaker.quest_reward");
            give(player, new ItemStack(ModItems.INFINITY_GAUNTLET));
            give(player, new ItemStack(Items.TOTEM_OF_UNDYING));
            give(player, new ItemStack(Items.TOTEM_OF_UNDYING));
            give(player, new ItemStack(Items.ENCHANTED_GOLDEN_APPLE, 16));
            give(player, new ItemStack(ModItems.URU_BLOCK_ITEM, 16));
            ThorLightning.visual((ServerLevel) player.level(), player.position());
        } else {
            player.displayClientMessage(Component.translatable("message.stormbreaker.quest_left",
                    (progress & HELA) == 0 ? "Hela" : "-", (progress & LOKI) == 0 ? "Loki" : "-",
                    (progress & SURTUR) == 0 ? "Surtur" : "-"), false);
        }
    }

    /** Credits everyone who was close when a boss fell. */
    public static void bossKilled(ServerLevel level, BlockPos where, String kind) {
        int bit = switch (kind) {
            case "hela" -> HELA;
            case "loki" -> LOKI;
            case "surtur" -> SURTUR;
            default -> 0;
        };
        for (ServerPlayer player : level.players()) {
            int progress = player.getAttachedOrElse(PROGRESS, 0);
            if (bit != 0 && (progress & ACCEPTED) != 0 && player.blockPosition().closerThan(where, 64.0)) {
                player.setAttached(PROGRESS, progress | bit);
            }
        }
    }

    private static void tell(ServerPlayer player, String key) {
        player.displayClientMessage(Component.translatable(key), false);
    }

    private static void give(ServerPlayer player, ItemStack stack) {
        if (!player.getInventory().add(stack)) {
            player.drop(stack, false);
        }
    }
}
