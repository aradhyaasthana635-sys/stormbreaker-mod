package com.thor.stormbreaker.power;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.phys.Vec3;

public final class ThorLightning {
    private ThorLightning() {
    }

    /** A bolt that is only for show: no damage, no fire. */
    public static void visual(ServerLevel level, Vec3 pos) {
        LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(level, EntitySpawnReason.TRIGGERED);
        if (bolt != null) {
            bolt.setVisualOnly(true);
            bolt.snapTo(pos.x, pos.y, pos.z);
            level.addFreshEntity(bolt);
        }
    }

    /** Spawns a real vanilla lightning bolt: it burns, damages items and charges creepers. */
    public static void strike(ServerLevel level, Vec3 pos, ServerPlayer caster) {
        LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(level, EntitySpawnReason.TRIGGERED);
        if (bolt == null) {
            return;
        }
        ThorPowers.protectCaster(caster);
        bolt.snapTo(pos.x, pos.y, pos.z);
        bolt.setCause(caster);
        level.addFreshEntity(bolt);
    }
}
