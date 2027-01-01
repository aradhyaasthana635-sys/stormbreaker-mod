package com.thor.stormbreaker.power;

import com.mojang.serialization.Codec;
import com.thor.stormbreaker.StormbreakerMod;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.phys.Vec3;

/** Toothgnasher, a goat you can ride and fly. */
public final class ThorGoat {
    private static final AttachmentType<Boolean> GOAT = AttachmentRegistry.create(
            StormbreakerMod.id("toothgnasher"), builder -> builder.persistent(Codec.BOOL));

    private ThorGoat() {
    }

    public static boolean isGoat(Entity entity) {
        return entity.getAttachedOrElse(GOAT, false);
    }

    public static boolean summon(ServerLevel level, ServerPlayer player) {
        Mob goat = EntityType.GOAT.create(level, EntitySpawnReason.MOB_SUMMONED);
        if (goat == null) {
            return false;
        }
        goat.snapTo(player.getX() + 1.5, player.getY(), player.getZ() + 1.5);
        goat.setCustomName(Component.translatable("entity.stormbreaker.toothgnasher"));
        goat.setPersistenceRequired();
        goat.setInvulnerable(true);
        goat.setAttached(GOAT, true);
        return level.addFreshEntity(goat);
    }

    public static void register() {
        UseEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
            if (!level.isClientSide() && isGoat(entity) && !player.isShiftKeyDown() && !player.isPassenger()) {
                player.startRiding(entity);
                return InteractionResult.SUCCESS;
            }
            return InteractionResult.PASS;
        });

        ServerTickEvents.END_SERVER_TICK.register(server -> {
            for (ServerPlayer player : server.getPlayerList().getPlayers()) {
                if (player.getVehicle() instanceof Mob goat && isGoat(goat)) {
                    fly(player, goat);
                }
            }
            // A goat with no rider goes back to normal and cannot be hurt by falling.
            if (server.getTickCount() % 20 == 0) {
                for (ServerLevel level : server.getAllLevels()) {
                    for (Entity entity : level.getAllEntities()) {
                        if (entity instanceof Mob goat && isGoat(goat) && !goat.isVehicle()) {
                            goat.setNoAi(false);
                            goat.setNoGravity(false);
                        }
                    }
                }
            }
        });
    }

    /** W flies where you look, Space climbs. */
    private static void fly(ServerPlayer rider, Mob goat) {
        goat.setNoAi(true);
        goat.setNoGravity(true);
        Input input = rider.getLastClientInput();
        Vec3 motion = Vec3.ZERO;
        if (input.forward()) {
            motion = rider.getLookAngle().scale(input.sprint() ? 1.4 : 0.8);
        } else if (input.backward()) {
            motion = rider.getLookAngle().scale(-0.4);
        }
        if (input.jump()) {
            motion = motion.add(0.0, 0.5, 0.0);
        }
        goat.setYRot(rider.getYRot());
        goat.setYBodyRot(rider.getYRot());
        goat.setYHeadRot(rider.getYRot());
        goat.move(MoverType.SELF, motion);
        goat.resetFallDistance();
        rider.resetFallDistance();
    }
}
