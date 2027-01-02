package com.thor.stormbreaker.power;

import com.thor.stormbreaker.network.AbilityPayload;
import com.thor.stormbreaker.network.BifrostPayload;
import com.thor.stormbreaker.network.CooldownPayload;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import com.thor.stormbreaker.progression.ThorWorthiness;
import com.thor.stormbreaker.world.Asgard;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/** The three keybind powers, validated on the server. */
public final class ThorAbilities {
    private static final int[] RAINBOW = {0xFF3030, 0xFF9A20, 0xFFEE30, 0x40E060, 0x30B0FF, 0x5050FF, 0xB050FF};
    private static final Map<String, Integer> COOLDOWNS = new HashMap<>();

    private ThorAbilities() {
    }

    public static void use(ServerPlayer player, int ability) {
        if (!player.isAlive() || player.isSpectator()) {
            return;
        }
        // The weapons are out of your hands while circling, so these two need no held weapon.
        if (ability == AbilityPayload.GUARD_TOGGLE) {
            if (ready(player, ability, 10)) {
                ThorGuard.toggle(player);
            }
            return;
        }
        if (ability == AbilityPayload.HUNT) {
            if (ready(player, ability, 40)) {
                ThorGuard.hunt(player);
            }
            return;
        }
        if (ability == AbilityPayload.CALL) {
            if (ready(player, ability, 20)) {
                ThorCall.call(player);
            }
            return;
        }
        if (ability == AbilityPayload.GUARD_ATTACK) {
            ThorGuard.attack(player);
            return;
        }
        if (!ThorPowers.isHoldingWeapon(player)) {
            needWeapon(player);
            return;
        }
        switch (ability) {
            case AbilityPayload.TARGETED_LIGHTNING -> {
                if (ready(player, ability, 100)) {
                    targetedLightning(player);
                }
            }
            case AbilityPayload.LIGHTNING_RING -> {
                if (ready(player, ability, 200)) {
                    lightningRing(player);
                }
            }
            case AbilityPayload.BIFROST -> {
                if (ready(player, ability, 60)) {
                    bifrost(player);
                }
            }
            case AbilityPayload.GROUND_SMASH -> {
                if (ready(player, ability, 60)) {
                    ThorGroundSmash.start(player);
                }
            }
            case AbilityPayload.BLAST -> {
                if (ready(player, ability, 60)) {
                    ThorMoves.blast(player);
                }
            }
            case AbilityPayload.ICE_PRISON -> {
                if (ready(player, ability, 400)) {
                    ThorCataclysm.icePrison(player);
                }
            }
            case AbilityPayload.VORTEX -> {
                if (ready(player, ability, 120)) {
                    ThorCataclysm.vortex(player);
                }
            }
            case AbilityPayload.THUNDER_CLAP -> {
                if (ready(player, ability, 80)) {
                    ThorCataclysm.thunderClap(player);
                }
            }
            case AbilityPayload.CATACLYSM -> {
                if (ready(player, ability, 600)) {
                    ThorCataclysm.cataclysm(player);
                }
            }
            default -> {
            }
        }
    }

    private static void needWeapon(ServerPlayer player) {
        player.displayClientMessage(Component.translatable("message.stormbreaker.need_weapon"), true);
    }

    private static boolean ready(ServerPlayer player, int ability, int cooldown) {
        UUID id = player.getUUID();
        String key = id + ":" + ability;
        int now = player.level().getServer().getTickCount();
        Integer until = COOLDOWNS.get(key);
        // The tick counter restarts with the server, so ignore stale far-future entries.
        if (until != null && until > now && until - now <= cooldown) {
            return false;
        }
        COOLDOWNS.put(key, now + cooldown);
        if (cooldown >= 20) {
            ServerPlayNetworking.send(player, new CooldownPayload(ability, cooldown));
        }
        return true;
    }

    private static void targetedLightning(ServerPlayer player) {
        ServerLevel level = (ServerLevel) player.level();
        Vec3 eye = player.getEyePosition();
        HitResult block = player.pick(128.0, 1.0F, false);
        Vec3 end = block.getLocation();
        Vec3 best = end;
        double bestDistance = eye.distanceToSqr(end);

        for (LivingEntity entity : level.getEntitiesOfClass(LivingEntity.class,
                new AABB(eye, end).inflate(1.0),
                candidate -> candidate != player && candidate.isAlive())) {
            Optional<Vec3> hit = entity.getBoundingBox().inflate(0.3).clip(eye, end);
            if (hit.isPresent() && eye.distanceToSqr(hit.get()) < bestDistance) {
                bestDistance = eye.distanceToSqr(hit.get());
                best = entity.position();
            }
        }
        ThorCataclysm.nuke(player, best, 15);
    }

    private static void lightningRing(ServerPlayer player) {
        ServerLevel level = (ServerLevel) player.level();
        // Direct storm damage. Villagers and peaceful mobs are left out of it.
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class,
                player.getBoundingBox().inflate(30.0, 12.0, 30.0),
                entity -> entity != player && entity.isAlive() && !(entity instanceof ArmorStand)
                        && !entity.isAlliedTo(player) && !ThorWorthiness.isPeaceful(entity)
                        && (!(entity instanceof Player other) || player.canHarmPlayer(other)))) {
            target.hurtServer(level, level.damageSources().playerAttack(player), 80.0F);
        }
        ThorStorm.start(player);
    }

    private static void bifrost(ServerPlayer player) {
        ServerLevel level = (ServerLevel) player.level();
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle().normalize();
        HitResult hit = level.clip(new ClipContext(eye, eye.add(look.scale(48.0)),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        double reach = eye.distanceTo(hit.getLocation());
        Vec3 start = player.position();

        for (double distance = reach; distance >= 2.0; distance -= 0.5) {
            Vec3 destination = start.add(look.scale(distance));
            AABB box = player.getBoundingBox().move(destination.subtract(start));
            if (!level.isLoaded(BlockPos.containing(destination)) || !level.noCollision(player, box)) {
                continue;
            }
            beam(level, start);
            trail(level, start.add(0.0, 1.0, 0.0), destination.add(0.0, 1.0, 0.0));
            player.stopRiding();
            player.teleportTo(destination.x, destination.y, destination.z);
            player.resetFallDistance();
            beam(level, destination);
            ThorLightning.visual(level, player.position());
            ThorAura.start(player, 100);
            thunder(level, start);
            thunder(level, destination);
            return;
        }
    }

    /** Teleports to coordinates picked in the Bifrost menu, in any of the three dimensions. */
    public static void travel(ServerPlayer player, BifrostPayload request) {
        if (player.isAlive() && !player.isSpectator() && !ThorPowers.isHoldingWeapon(player)) {
            needWeapon(player);
            return;
        }
        if (!player.isAlive() || player.isSpectator()
                || !ready(player, AbilityPayload.BIFROST, 60)) {
            return;
        }
        ServerLevel from = (ServerLevel) player.level();
        ServerLevel to = from.getServer().getLevel(switch (request.dimension()) {
            case BifrostPayload.NETHER -> Level.NETHER;
            case BifrostPayload.END -> Level.END;
            case BifrostPayload.ASGARD -> Asgard.KEY;
            default -> Level.OVERWORLD;
        });
        int x = Math.max(-29_000_000, Math.min(29_000_000, request.x()));
        int z = Math.max(-29_000_000, Math.min(29_000_000, request.z()));
        if (to == null) {
            return;
        }
        if (request.dimension() == BifrostPayload.ASGARD) {
            Asgard.buildIfMissing(to);
        }
        // Loads (and if needed generates) the destination chunk.
        to.getChunk(x >> 4, z >> 4);

        int min = to.getMinY() + 1;
        // Stay under the Nether roof unless a height was typed in.
        int top = request.dimension() == BifrostPayload.NETHER ? 120 : to.getMaxY() - 1;
        BlockPos spot = null;
        if (request.autoY()) {
            for (int y = top; y >= min && spot == null; y--) {
                BlockPos pos = new BlockPos(x, y, z);
                if (isFree(to, pos) && hasFloor(to, pos)) {
                    spot = pos;
                }
            }
        } else {
            int wanted = Math.max(min, Math.min(to.getMaxY() - 1, request.y()));
            for (int offset = 0; offset <= 64 && spot == null; offset++) {
                BlockPos above = new BlockPos(x, wanted + offset, z);
                BlockPos below = new BlockPos(x, wanted - offset, z);
                if (isFree(to, above)) {
                    spot = above;
                } else if (below.getY() >= min && isFree(to, below)) {
                    spot = below;
                }
            }
        }
        if (spot == null) {
            player.displayClientMessage(Component.translatable("message.stormbreaker.no_landing"), false);
            return;
        }

        Vec3 start = player.position();
        beam(from, start);
        thunder(from, start);
        player.stopRiding();
        player.teleportTo(to, x + 0.5, spot.getY(), z + 0.5, Set.of(), player.getYRot(), player.getXRot(), true);
        player.resetFallDistance();
        // Hover instead of dropping when there is nothing underneath.
        if (!hasFloor(to, spot) && player.getAbilities().mayfly) {
            player.getAbilities().flying = true;
            player.onUpdateAbilities();
        }
        beam(to, player.position());
        ThorLightning.visual(to, player.position());
        ThorAura.start(player, 100);
        thunder(to, player.position());
    }

    private static boolean isFree(ServerLevel level, BlockPos pos) {
        return isOpen(level, pos) && isOpen(level, pos.above());
    }

    private static boolean isOpen(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        return !state.blocksMotion() && state.getFluidState().isEmpty();
    }

    private static boolean hasFloor(ServerLevel level, BlockPos pos) {
        return level.getBlockState(pos.below()).blocksMotion();
    }

    private static void beam(ServerLevel level, Vec3 base) {
        for (int i = 0; i < 60; i++) {
            DustParticleOptions dust = new DustParticleOptions(RAINBOW[i % RAINBOW.length], 2.0F);
            level.sendParticles(dust, base.x, base.y + i * 0.4, base.z, 8, 0.35, 0.1, 0.35, 0.0);
            level.sendParticles(ParticleTypes.END_ROD, base.x, base.y + i * 0.4, base.z, 1, 0.1, 0.1, 0.1, 0.01);
        }
    }

    private static void trail(ServerLevel level, Vec3 from, Vec3 to) {
        Vec3 path = to.subtract(from);
        int steps = (int) (path.length() * 3.0);
        for (int i = 0; i <= steps; i++) {
            Vec3 point = from.add(path.scale(i / (double) Math.max(steps, 1)));
            DustParticleOptions dust = new DustParticleOptions(RAINBOW[i % RAINBOW.length], 1.5F);
            level.sendParticles(dust, point.x, point.y, point.z, 3, 0.15, 0.15, 0.15, 0.0);
        }
    }

    private static void thunder(ServerLevel level, Vec3 pos) {
        level.playSound(null, pos.x, pos.y, pos.z,
                SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.PLAYERS, 2.0F, 1.2F);
        level.playSound(null, pos.x, pos.y, pos.z,
                SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1.5F, 1.4F);
    }
}
