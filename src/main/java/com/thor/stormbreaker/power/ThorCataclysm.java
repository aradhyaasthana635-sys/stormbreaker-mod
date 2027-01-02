package com.thor.stormbreaker.power;

import com.thor.stormbreaker.StormbreakerMod;
import com.thor.stormbreaker.network.AnimationPayload;
import com.thor.stormbreaker.registry.ModItems;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/** The heavy moves: blast clusters, crossed beam, rotating beam, ice prison, vortex and thunder clap. */
public final class ThorCataclysm {
    private static final ResourceKey<DamageType> GOD_BLAST =
            ResourceKey.create(Registries.DAMAGE_TYPE, StormbreakerMod.id("god_blast"));
    private static final int BLASTS_PER_TICK = 2;

    private record Boom(ServerPlayer player, ServerLevel level, Vec3 pos, float power) {
    }

    private static final class Beam {
        private final ServerPlayer player;
        private final boolean spinning;
        private final Set<UUID> hit = new HashSet<>();
        private int age;

        private Beam(ServerPlayer player, boolean spinning) {
            this.player = player;
            this.spinning = spinning;
        }
    }

    private static final class Prison {
        private LivingEntity victim;
        private ServerLevel level;
        private Vec3 spot;
        private final List<BlockPos> ice = new ArrayList<>();
        private int ticks = 300;
    }

    private static final class Vortex {
        private ServerPlayer player;
        private Vec3 center;
        private int ticks = 40;
    }

    private static final Deque<Boom> BOOMS = new ArrayDeque<>();
    private static final List<Beam> BEAMS = new ArrayList<>();
    private static final List<Prison> PRISONS = new ArrayList<>();
    private static final List<Vortex> VORTEXES = new ArrayList<>();

    private ThorCataclysm() {
    }

    public static void register() {
        ServerTickEvents.END_SERVER_TICK.register(ThorCataclysm::tick);
        // Never leave prison ice behind in the world.
        ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
            PRISONS.forEach(ThorCataclysm::melt);
            PRISONS.clear();
            BOOMS.clear();
            BEAMS.clear();
            VORTEXES.clear();
        });
    }

    private static boolean victim(ServerPlayer player, LivingEntity entity) {
        if (entity == player || !entity.isAlive() || entity instanceof ArmorStand || ThorGoat.isGoat(entity)
                || entity.isAlliedTo(player)) {
            return false;
        }
        return !(entity instanceof Player other)
                || (!other.isCreative() && !other.isSpectator() && player.canHarmPlayer(other));
    }

    private static void sound(ServerLevel level, Vec3 pos, SoundEvent sound, float pitch) {
        level.playSound(null, pos.x, pos.y, pos.z, sound, SoundSource.PLAYERS, 3.0F, pitch);
    }

    private static void particle(ServerLevel level, ParticleOptions type, Vec3 pos, int count, double spread) {
        level.sendParticles(type, true, true, pos.x, pos.y, pos.z, count, spread, spread, spread, 0.02);
    }

    private static void animate(ServerPlayer player, int animation, int ticks) {
        AnimationPayload payload = new AnimationPayload(player.getId(), animation, ticks);
        ServerPlayNetworking.send(player, payload);
        for (ServerPlayer viewer : PlayerLookup.tracking(player)) {
            if (viewer != player) {
                ServerPlayNetworking.send(viewer, payload);
            }
        }
        player.swing(InteractionHand.MAIN_HAND, true);
    }

    /**
     * A blast worth roughly the given number of TNT minecarts. The damage lands at once; the block
     * damage is a few large explosions spread over ticks so the game does not freeze.
     */
    public static void nuke(ServerPlayer player, Vec3 pos, int carts) {
        ServerLevel level = (ServerLevel) player.level();
        double radius = 6.0 + carts / 6.0;
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class,
                new AABB(pos, pos).inflate(radius), entity -> victim(player, entity))) {
            target.invulnerableTime = 0;
            target.hurtServer(level, level.damageSources().playerAttack(player), carts * 5.0F);
        }
        int blasts = Math.max(3, carts / 5);
        for (int i = 0; i < blasts; i++) {
            double angle = Math.PI * 2.0 * i / blasts;
            double spread = i == 0 ? 0.0 : 3.5;
            BOOMS.add(new Boom(player, level,
                    pos.add(Math.cos(angle) * spread, 0.0, Math.sin(angle) * spread), 7.0F));
        }
        particle(level, ParticleTypes.EXPLOSION_EMITTER, pos, 4, 2.0);
        particle(level, ParticleTypes.ELECTRIC_SPARK, pos.add(0.0, 1.0, 0.0), 200, radius / 3.0);
        for (int y = 0; y < 40; y += 2) {
            particle(level, ParticleTypes.END_ROD, pos.add(0.0, y, 0.0), 3, 0.3);
        }
        ThorLightning.strike(level, pos, player);
        for (int i = 0; i < 5; i++) {
            double angle = Math.PI * 0.4 * i;
            ThorLightning.strike(level, pos.add(Math.cos(angle) * 4.0, 0.0, Math.sin(angle) * 4.0), player);
        }
    }

    public static boolean dualWielding(ServerPlayer player) {
        ItemStack main = player.getMainHandItem();
        ItemStack off = player.getOffhandItem();
        return (main.is(ModItems.STORMBREAKER) && off.is(ModItems.MJOLNIR))
                || (main.is(ModItems.MJOLNIR) && off.is(ModItems.STORMBREAKER));
    }

    // ---------------- Beams ----------------

    /** X with both weapons: cross them, charge for a moment, then fire. */
    public static void cross(ServerPlayer player) {
        BEAMS.add(new Beam(player, false));
        animate(player, AnimationPayload.CROSS, 70);
        sound((ServerLevel) player.level(), player.position(), SoundEvents.BEACON_ACTIVATE, 0.6F);
    }

    public static void cataclysm(ServerPlayer player) {
        if (!dualWielding(player)) {
            player.displayClientMessage(Component.translatable("message.stormbreaker.need_both"), true);
            return;
        }
        BEAMS.add(new Beam(player, true));
        animate(player, AnimationPayload.SPIN, 100);
        sound((ServerLevel) player.level(), player.position(), SoundEvents.BEACON_ACTIVATE, 0.5F);
    }

    /** Returns false when the beam is finished. */
    private static boolean beamTick(Beam beam) {
        ServerPlayer player = beam.player;
        if (!player.isAlive() || player.hasDisconnected() || !dualWielding(player)) {
            return false;
        }
        ServerLevel level = (ServerLevel) player.level();
        int age = beam.age++;
        Vec3 chest = player.position().add(0.0, 1.3, 0.0);
        if (age < 30) {
            // Energy spirals inward while charging.
            for (int i = 0; i < 6; i++) {
                double angle = age * 0.4 + i * Math.PI / 3.0;
                double radius = 3.0 * (1.0 - age / 30.0) + 0.3;
                particle(level, ParticleTypes.ELECTRIC_SPARK,
                        chest.add(Math.cos(angle) * radius, Math.sin(angle * 2.0) * 0.6, Math.sin(angle) * radius),
                        4, 0.05);
            }
            if (age % 10 == 0) {
                ThorLightning.visual(level, player.position());
            }
            return true;
        }
        int step = age - 30;
        if (beam.spinning) {
            double turn = Math.PI * 2.0 * step / 60.0;
            Vec3 direction = new Vec3(Math.cos(turn), 0.0, Math.sin(turn));
            ray(beam, level, chest, direction, 32.0, 250.0F);
            if (step % 4 == 0) {
                Vec3 spot = chest.add(direction.scale(18.0)).add(0.0, -1.3, 0.0);
                BOOMS.add(new Boom(player, level, spot, 8.0F));
                ThorLightning.strike(level, spot, player);
                sound(level, spot, SoundEvents.LIGHTNING_BOLT_THUNDER, 0.8F);
            }
            return step < 60;
        }
        Vec3 look = player.getLookAngle().normalize();
        Vec3 end = ray(beam, level, chest, look, 96.0, 150.0F);
        if (step == 0) {
            sound(level, chest, SoundEvents.LIGHTNING_BOLT_THUNDER, 0.5F);
        }
        if (step == 10) {
            nuke(player, end, 30);
        }
        return step < 20;
    }

    private static Vec3 ray(Beam beam, ServerLevel level, Vec3 from, Vec3 direction, double length, float damage) {
        ServerPlayer player = beam.player;
        // The beam stops at the first solid block, except while spinning, when it sweeps through.
        Vec3 end = from.add(direction.scale(length));
        if (!beam.spinning) {
            end = level.clip(new ClipContext(from, end, ClipContext.Block.COLLIDER,
                    ClipContext.Fluid.NONE, player)).getLocation();
        }
        DamageSource source = new DamageSource(level.registryAccess()
                .lookupOrThrow(Registries.DAMAGE_TYPE).getOrThrow(GOD_BLAST), player);
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, new AABB(from, end).inflate(3.0),
                entity -> victim(player, entity) && !beam.hit.contains(entity.getUUID()))) {
            AABB box = target.getBoundingBox().inflate(2.0);
            if (box.contains(from) || box.clip(from, end).isPresent()) {
                beam.hit.add(target.getUUID());
                shatterArmor(target);
                target.invulnerableTime = 0;
                target.hurtServer(level, source, damage);
                ThorLightning.visual(level, target.position());
            }
        }
        double distance = from.distanceTo(end);
        DustParticleOptions blue = new DustParticleOptions(0x50C8FF, 2.5F);
        DustParticleOptions white = new DustParticleOptions(0xFFFFFF, 1.5F);
        for (double d = 1.5; d < distance; d += 0.8) {
            Vec3 point = from.add(direction.scale(d));
            particle(level, blue, point, 4, 0.35);
            particle(level, white, point, 2, 0.1);
            double twist = d * 1.3 + beam.age * 0.8;
            particle(level, ParticleTypes.ELECTRIC_SPARK,
                    point.add(Math.cos(twist) * 0.9, Math.sin(twist) * 0.9, 0.0), 2, 0.05);
        }
        return end;
    }

    private static void shatterArmor(LivingEntity target) {
        for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST,
                EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
            target.getItemBySlot(slot).hurtAndBreak(2500, target, slot);
        }
    }

    // ---------------- Ice prison, vortex, clap ----------------

    public static void icePrison(ServerPlayer player) {
        ServerLevel level = (ServerLevel) player.level();
        Vec3 eye = player.getEyePosition();
        Vec3 end = eye.add(player.getLookAngle().scale(32.0));
        LivingEntity chosen = null;
        double best = Double.MAX_VALUE;
        for (LivingEntity entity : level.getEntitiesOfClass(LivingEntity.class, new AABB(eye, end).inflate(2.0),
                entity -> victim(player, entity))) {
            double distance = entity.distanceToSqr(eye);
            if (entity.getBoundingBox().inflate(1.0).clip(eye, end).isPresent() && distance < best) {
                best = distance;
                chosen = entity;
            }
        }
        if (chosen == null) {
            player.displayClientMessage(Component.translatable("message.stormbreaker.aim_at_target"), true);
            return;
        }
        Prison prison = new Prison();
        prison.victim = chosen;
        prison.level = level;
        prison.spot = chosen.position();
        // A shell of ice around the body, so the victim is caged without suffocating.
        AABB body = chosen.getBoundingBox();
        for (BlockPos pos : BlockPos.betweenClosed(
                BlockPos.containing(body.minX - 1.0, body.minY - 1.0, body.minZ - 1.0),
                BlockPos.containing(body.maxX + 1.0, body.maxY + 1.0, body.maxZ + 1.0))) {
            if (!new AABB(pos).intersects(body) && level.getBlockState(pos).canBeReplaced()) {
                level.setBlock(pos, Blocks.PACKED_ICE.defaultBlockState(), Block.UPDATE_ALL);
                prison.ice.add(pos.immutable());
            }
        }
        chosen.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 300, 9));
        chosen.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 300, 9));
        chosen.addEffect(new MobEffectInstance(MobEffects.MINING_FATIGUE, 300, 9));
        animate(player, AnimationPayload.RAISE, 20);
        particle(level, ParticleTypes.SNOWFLAKE, chosen.position().add(0.0, 1.0, 0.0), 150, 1.0);
        sound(level, chosen.position(), SoundEvents.GLASS_BREAK, 0.5F);
        PRISONS.add(prison);
    }

    private static void melt(Prison prison) {
        for (BlockPos pos : prison.ice) {
            if (prison.level.getBlockState(pos).is(Blocks.PACKED_ICE)) {
                prison.level.removeBlock(pos, false);
            }
        }
    }

    public static void vortex(ServerPlayer player) {
        Vortex vortex = new Vortex();
        vortex.player = player;
        vortex.center = player.pick(32.0, 1.0F, false).getLocation().add(0.0, 2.0, 0.0);
        VORTEXES.add(vortex);
        animate(player, AnimationPayload.RAISE, 40);
    }

    private static boolean vortexTick(Vortex vortex) {
        ServerPlayer player = vortex.player;
        ServerLevel level = (ServerLevel) player.level();
        boolean last = --vortex.ticks <= 0;
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class,
                new AABB(vortex.center, vortex.center).inflate(14.0), entity -> victim(player, entity))) {
            Vec3 pull = vortex.center.subtract(target.position()).normalize().scale(0.6);
            target.setDeltaMovement(pull.x, pull.y + 0.08, pull.z);
            target.hurtMarked = true;
            if (last) {
                target.invulnerableTime = 0;
                target.hurtServer(level, level.damageSources().playerAttack(player), 40.0F);
                ThorLightning.strike(level, target.position(), player);
            }
        }
        for (int i = 0; i < 5; i++) {
            double angle = vortex.ticks * 0.5 + i * Math.PI * 0.4;
            double radius = 1.0 + i;
            particle(level, ParticleTypes.CLOUD,
                    vortex.center.add(Math.cos(angle) * radius, i * 0.5 - 1.0, Math.sin(angle) * radius), 3, 0.2);
        }
        return !last;
    }

    public static void thunderClap(ServerPlayer player) {
        ServerLevel level = (ServerLevel) player.level();
        Vec3 look = player.getLookAngle().normalize();
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class,
                player.getBoundingBox().inflate(16.0), entity -> victim(player, entity))) {
            Vec3 to = target.position().subtract(player.position()).normalize();
            if (to.dot(look) > 0.5) {
                target.invulnerableTime = 0;
                target.hurtServer(level, level.damageSources().playerAttack(player), 30.0F);
                target.push(to.x * 3.0, 1.0, to.z * 3.0);
                target.hurtMarked = true;
                ThorLightning.strike(level, target.position(), player);
            }
        }
        for (int d = 2; d <= 14; d += 3) {
            particle(level, ParticleTypes.SONIC_BOOM, player.getEyePosition().add(look.scale(d)), 1, 0.0);
        }
        animate(player, AnimationPayload.RAISE, 12);
        sound(level, player.position(), SoundEvents.LIGHTNING_BOLT_THUNDER, 1.6F);
    }

    private static void tick(MinecraftServer server) {
        for (int i = 0; i < BLASTS_PER_TICK && !BOOMS.isEmpty(); i++) {
            Boom boom = BOOMS.poll();
            // The caster is the source, so their own blast does not hurt them.
            boom.level().explode(boom.player(), boom.pos().x, boom.pos().y, boom.pos().z, boom.power(),
                    Level.ExplosionInteraction.TNT);
        }
        BEAMS.removeIf(beam -> !beamTick(beam));
        VORTEXES.removeIf(vortex -> !vortexTick(vortex));
        for (Iterator<Prison> iterator = PRISONS.iterator(); iterator.hasNext(); ) {
            Prison prison = iterator.next();
            LivingEntity victim = prison.victim;
            if (--prison.ticks <= 0 || !victim.isAlive() || victim.isRemoved() || victim.level() != prison.level) {
                melt(prison);
                iterator.remove();
                continue;
            }
            if (victim.position().distanceToSqr(prison.spot) > 0.04) {
                victim.teleportTo(prison.spot.x, prison.spot.y, prison.spot.z);
            }
            victim.setDeltaMovement(Vec3.ZERO);
            victim.setTicksFrozen(Math.min(victim.getTicksRequiredToFreeze(), 130));
        }
    }
}
