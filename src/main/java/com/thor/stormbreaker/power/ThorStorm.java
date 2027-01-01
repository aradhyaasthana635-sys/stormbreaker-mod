package com.thor.stormbreaker.power;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/** V: twenty TNT-cart sized blasts in two rings, each with a lightning bolt. */
public final class ThorStorm {
    private record Blast(ServerPlayer player, ServerLevel level, Vec3 pos, int when) {
    }

    private static final List<Blast> PENDING = new ArrayList<>();

    private ThorStorm() {
    }

    public static void start(ServerPlayer player) {
        // 8 blasts close in, then 12 further out a moment later.
        ring(player, 8, 8.0, 0);
        ring(player, 12, 15.0, 8);
    }

    private static void ring(ServerPlayer player, int count, double radius, int delay) {
        ServerLevel level = (ServerLevel) player.level();
        int when = level.getServer().getTickCount() + delay;
        for (int i = 0; i < count; i++) {
            double angle = Math.PI * 2.0 * i / count;
            Vec3 spot = player.position().add(Math.cos(angle) * radius, 0.0, Math.sin(angle) * radius);
            PENDING.add(new Blast(player, level, ground(level, spot), when));
        }
    }

    /** Looks downward for the ground, so the storm still lands when cast from the air. */
    private static Vec3 ground(ServerLevel level, Vec3 from) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        pos.set(from.x, from.y + 4.0, from.z);
        for (int i = 0; i < 48; i++) {
            if (level.getBlockState(pos).blocksMotion()) {
                return new Vec3(from.x, pos.getY() + 1.0, from.z);
            }
            pos.move(0, -1, 0);
        }
        return from;
    }

    public static void register() {
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            List<Blast> due = PENDING.stream().filter(blast -> blast.when() <= server.getTickCount()).toList();
            PENDING.removeAll(due);
            for (Blast blast : due) {
                Vec3 pos = blast.pos();
                // The caster is the source of the blast, so it does not hurt them.
                blast.level().explode(blast.player(), pos.x, pos.y, pos.z, 5.0F, Level.ExplosionInteraction.TNT);
                ThorLightning.strike(blast.level(), pos, blast.player());
            }
        });
    }
}
