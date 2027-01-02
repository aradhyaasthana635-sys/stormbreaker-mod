package com.thor.stormbreaker.power;

import com.thor.stormbreaker.StormbreakerMod;
import com.thor.stormbreaker.entity.ThrownWeaponEntity;
import com.thor.stormbreaker.network.AbilityPayload;
import com.thor.stormbreaker.network.CooldownPayload;
import com.thor.stormbreaker.registry.ModItems;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Charged God Blast, Thunderstorm mode, Awakened mode and the spinning shield. */
public final class ThorUltimates {
    private static final ResourceKey<DamageType> GOD_BLAST =
            ResourceKey.create(Registries.DAMAGE_TYPE, StormbreakerMod.id("god_blast"));

    private static final int FULL_CHARGE = 40;
    private static final Map<UUID, Integer> CHARGING = new HashMap<>();
    private static final Map<UUID, Integer> BLAST_READY = new HashMap<>();
    private static final Map<UUID, Integer> RELEASE_READY = new HashMap<>();
    private static final Map<UUID, Integer> STORM_UNTIL = new HashMap<>();
    private static final Map<UUID, Integer> AWAKE_UNTIL = new HashMap<>();
    private static final Map<UUID, Integer> AWAKE_READY = new HashMap<>();
    private static final Map<UUID, List<ThrownWeaponEntity>> SHIELDS = new HashMap<>();
    private static final Map<UUID, Integer> SHIELD_UNTIL = new HashMap<>();

    private ThorUltimates() {
    }

    public static void register() {
        ServerTickEvents.END_SERVER_TICK.register(ThorUltimates::tick);
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
            endShield(handler.player);
            CHARGING.remove(handler.player.getUUID());
        });
        // While the shield spins, no attack, arrow or explosion gets through.
        ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) -> {
            if (entity instanceof ServerPlayer player && SHIELDS.containsKey(player.getUUID())
                    && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)
                    && (source.getEntity() != null || source.is(DamageTypeTags.IS_PROJECTILE)
                    || source.is(DamageTypeTags.IS_EXPLOSION))) {
                if (source.getEntity() instanceof LivingEntity attacker && attacker != player
                        && attacker.distanceTo(player) < 48.0F) {
                    // Only answer once per half second, so two shields cannot loop.
                    if (attacker.invulnerableTime <= 10) {
                        Vec3 away = attacker.position().subtract(player.position()).normalize();
                        attacker.push(away.x * 1.5, 0.5, away.z * 1.5);
                        attacker.hurtMarked = true;
                        counter(player, attacker);
                    }
                }
                return false;
            }
            return true;
        });
    }

    /** Returns true if the ability id belongs to this class. */
    public static boolean use(ServerPlayer player, int ability) {
        if (ability < AbilityPayload.CHARGE_START || ability > AbilityPayload.RELEASE_BLAST) {
            return false;
        }
        if (!player.isAlive() || player.isSpectator()) {
            return true;
        }
        // A second press always turns the shield off, even though the weapons have left your hands.
        if (ability == AbilityPayload.SHIELD && SHIELDS.containsKey(player.getUUID())) {
            endShield(player);
            return true;
        }
        if (ability == AbilityPayload.CHARGE_RELEASE) {
            release(player);
            return true;
        }
        if (!ThorPowers.isHoldingWeapon(player)) {
            player.displayClientMessage(Component.translatable("message.stormbreaker.need_weapon"), true);
            return true;
        }
        switch (ability) {
            case AbilityPayload.CHARGE_START -> {
                if (now(player) >= BLAST_READY.getOrDefault(player.getUUID(), 0)) {
                    CHARGING.put(player.getUUID(), now(player));
                } else {
                    player.displayClientMessage(Component.translatable("message.stormbreaker.cooldown"), true);
                }
            }
            case AbilityPayload.RELEASE_BLAST -> {
                if (now(player) >= RELEASE_READY.getOrDefault(player.getUUID(), 0)) {
                    if (ThorCataclysm.dualWielding(player)) {
                        ThorCataclysm.cross(player);
                        cooldown(player, RELEASE_READY, AbilityPayload.RELEASE_BLAST, 400);
                    } else {
                        fireBeam(player, 24.0F, true);
                        cooldown(player, RELEASE_READY, AbilityPayload.RELEASE_BLAST, 160);
                    }
                } else {
                    player.displayClientMessage(Component.translatable("message.stormbreaker.cooldown"), true);
                }
            }
            case AbilityPayload.THUNDERSTORM -> toggleStorm(player);
            case AbilityPayload.AWAKEN -> awaken(player);
            default -> startShield(player);
        }
        return true;
    }

    private static int now(ServerPlayer player) {
        return player.level().getServer().getTickCount();
    }

    private static void cooldown(ServerPlayer player, Map<UUID, Integer> map, int ability, int ticks) {
        map.put(player.getUUID(), now(player) + ticks);
        ServerPlayNetworking.send(player, new CooldownPayload(ability, ticks));
    }

    private static boolean dualWielding(ServerPlayer player) {
        ItemStack main = player.getMainHandItem();
        ItemStack off = player.getOffhandItem();
        return (main.is(ModItems.STORMBREAKER) && off.is(ModItems.MJOLNIR))
                || (main.is(ModItems.MJOLNIR) && off.is(ModItems.STORMBREAKER));
    }

    private static boolean hostileTo(ServerPlayer player, LivingEntity entity) {
        if (entity == player || !entity.isAlive() || entity.isAlliedTo(player)) {
            return false;
        }
        return !(entity instanceof Player other)
                || (!other.isCreative() && !other.isSpectator() && player.canHarmPlayer(other));
    }

    // ---------------- God Blast ----------------

    private static void release(ServerPlayer player) {
        Integer started = CHARGING.remove(player.getUUID());
        if (started == null || !ThorPowers.isHoldingWeapon(player)) {
            return;
        }
        int charge = now(player) - started;
        if (charge < 10) {
            return;
        }
        boolean full = charge >= FULL_CHARGE && dualWielding(player);
        // Full dual charge is 12 hearts that armor cannot reduce, enough to pop a totem.
        float damage = full ? 24.0F : 6.0F + 8.0F * Math.min(charge, FULL_CHARGE) / FULL_CHARGE;
        Vec3 end = fireBeam(player, damage, full);
        ThorCataclysm.nuke(player, end, 15);
        cooldown(player, BLAST_READY, AbilityPayload.CHARGE_START, 200);
    }

    /** A lightning beam that hits everyone in a line. A piercing beam ignores armor. */
    private static Vec3 fireBeam(ServerPlayer player, float damage, boolean full) {
        ServerLevel level = (ServerLevel) player.level();
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle().normalize();
        Vec3 end = level.clip(new ClipContext(eye, eye.add(look.scale(64.0)),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player)).getLocation();

        DamageSource source = full
                ? new DamageSource(level.registryAccess().lookupOrThrow(Registries.DAMAGE_TYPE)
                        .getOrThrow(GOD_BLAST), player)
                : level.damageSources().playerAttack(player);

        // Everyone standing in the line of the beam is hit.
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, new AABB(eye, end).inflate(2.0),
                entity -> hostileTo(player, entity))) {
            AABB box = target.getBoundingBox().inflate(full ? 1.0 : 0.5);
            if (box.contains(eye) || box.clip(eye, end).isPresent()) {
                target.invulnerableTime = 0;
                target.hurtServer(level, source, damage);
                ThorLightning.visual(level, target.position());
            }
        }

        double length = eye.distanceTo(end);
        for (double d = 1.5; d < length; d += 0.4) {
            Vec3 point = eye.add(look.scale(d)).add(0.0, -0.3, 0.0);
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK, point.x, point.y, point.z,
                    full ? 12 : 5, 0.25, 0.25, 0.25, 0.05);
            level.sendParticles(ParticleTypes.END_ROD, point.x, point.y, point.z,
                    full ? 3 : 1, 0.1, 0.1, 0.1, 0.0);
        }
        ThorLightning.visual(level, end);
        level.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.PLAYERS, 3.0F, full ? 0.6F : 1.2F);
        return end;
    }

    // ---------------- Thunderstorm ----------------

    private static void toggleStorm(ServerPlayer player) {
        if (STORM_UNTIL.remove(player.getUUID()) != null) {
            if (STORM_UNTIL.isEmpty()) {
                clearWeather(player.level().getServer());
            }
            return;
        }
        STORM_UNTIL.put(player.getUUID(), now(player) + 600);
        player.level().getServer().overworld().setWeatherParameters(0, 700, true, true);
    }

    private static void clearWeather(MinecraftServer server) {
        server.overworld().setWeatherParameters(6000, 0, false, false);
    }

    private static void stormStrike(ServerPlayer player) {
        ServerLevel level = (ServerLevel) player.level();
        List<LivingEntity> enemies = level.getEntitiesOfClass(LivingEntity.class,
                player.getBoundingBox().inflate(24.0),
                entity -> hostileTo(player, entity)
                        && (entity.getType().getCategory() == MobCategory.MONSTER
                        || entity == player.getLastHurtByMob()));
        if (!enemies.isEmpty()) {
            LivingEntity target = enemies.get(player.getRandom().nextInt(enemies.size()));
            target.invulnerableTime = 0;
            target.hurtServer(level, level.damageSources().playerAttack(player), 10.0F);
            ThorLightning.strike(level, target.position(), player);
        }
    }

    // ---------------- Awakened ----------------

    private static void awaken(ServerPlayer player) {
        if (now(player) < AWAKE_READY.getOrDefault(player.getUUID(), 0)) {
            player.displayClientMessage(Component.translatable("message.stormbreaker.cooldown"), true);
            return;
        }
        AWAKE_UNTIL.put(player.getUUID(), now(player) + 600);
        player.addEffect(new MobEffectInstance(MobEffects.GLOWING, 600, 0, false, false, true));
        player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 600, 1, false, false, true));
        ThorLightning.visual((ServerLevel) player.level(), player.position());
        ThorAura.start(player, 600);
        cooldown(player, AWAKE_READY, AbilityPayload.AWAKEN, 1800);
    }

    private static void awakenedTick(ServerPlayer player) {
        // Stronger than the normal Strength II that holding a weapon gives.
        player.addEffect(new MobEffectInstance(MobEffects.STRENGTH, 30, 3, true, false, true));
        ServerLevel level = (ServerLevel) player.level();
        Vec3 look = player.getLookAngle();
        Vec3 side = new Vec3(-look.z, 0.0, look.x).normalize().scale(0.13);
        Vec3 front = player.getEyePosition().add(look.scale(0.32));
        DustParticleOptions glow = new DustParticleOptions(0x80E8FF, 0.35F);
        // Your own eyes are drawn by your client in third person, so they never block your view.
        for (ServerPlayer viewer : level.players()) {
            if (viewer != player) {
                for (Vec3 eye : new Vec3[]{front.add(side), front.subtract(side)}) {
                    level.sendParticles(viewer, glow, false, false, eye.x, eye.y, eye.z, 1, 0.0, 0.0, 0.0, 0.0);
                }
            }
        }
    }

    // ---------------- Spinning shield ----------------

    private static void startShield(ServerPlayer player) {
        ServerLevel level = (ServerLevel) player.level();
        List<ThrownWeaponEntity> weapons = new ArrayList<>();
        for (InteractionHand hand : InteractionHand.values()) {
            ItemStack stack = player.getItemInHand(hand);
            if (ThorPowers.isWeapon(stack)) {
                int slot = hand == InteractionHand.OFF_HAND ? 40 : player.getInventory().getSelectedSlot();
                ThrownWeaponEntity weapon = new ThrownWeaponEntity(level, player, stack.copy(), slot, false);
                weapon.startShield(stack.is(ModItems.MJOLNIR));
                level.addFreshEntity(weapon);
                player.setItemInHand(hand, ItemStack.EMPTY);
                weapons.add(weapon);
            }
        }
        SHIELDS.put(player.getUUID(), weapons);
        SHIELD_UNTIL.put(player.getUUID(), now(player) + 400);
    }

    private static void endShield(ServerPlayer player) {
        List<ThrownWeaponEntity> weapons = SHIELDS.remove(player.getUUID());
        SHIELD_UNTIL.remove(player.getUUID());
        if (weapons != null) {
            weapons.forEach(weapon -> weapon.returnNow(player));
        }
    }

    private static void counter(ServerPlayer player, LivingEntity shooter) {
        ServerLevel level = (ServerLevel) player.level();
        if (shooter.level() == level && hostileTo(player, shooter)) {
            shooter.hurtServer(level, level.damageSources().playerAttack(player), 12.0F);
            ThorLightning.strike(level, shooter.position(), player);
        }
    }

    private static void shieldTick(ServerPlayer player) {
        ServerLevel level = (ServerLevel) player.level();
        for (Projectile projectile : level.getEntitiesOfClass(Projectile.class,
                player.getBoundingBox().inflate(4.0),
                candidate -> candidate.isAlive() && candidate.getOwner() != player
                        && candidate.getDeltaMovement().lengthSqr() > 0.05)) {
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK, projectile.getX(), projectile.getY(),
                    projectile.getZ(), 20, 0.2, 0.2, 0.2, 0.2);
            level.playSound(null, projectile.getX(), projectile.getY(), projectile.getZ(),
                    SoundEvents.TRIDENT_RETURN, SoundSource.PLAYERS, 1.0F, 1.8F);
            if (projectile.getOwner() instanceof LivingEntity shooter) {
                counter(player, shooter);
            }
            projectile.discard();
        }
    }

    private static void tick(MinecraftServer server) {
        int now = server.getTickCount();
        boolean stormEnded = false;
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            UUID id = player.getUUID();

            Integer started = CHARGING.get(id);
            if (started != null) {
                int percent = Math.min(100, (now - started) * 100 / FULL_CHARGE);
                player.displayClientMessage(Component.translatable("message.stormbreaker.charging", percent), true);
                ((ServerLevel) player.level()).sendParticles(ParticleTypes.ELECTRIC_SPARK, player.getX(),
                        player.getY() + 1.0, player.getZ(), 2 + percent / 12, 0.4, 0.6, 0.4, 0.1);
            }

            Integer storm = STORM_UNTIL.get(id);
            if (storm != null) {
                if (storm <= now || !player.isAlive()) {
                    STORM_UNTIL.remove(id);
                    stormEnded = true;
                } else if (now % 30 == 0) {
                    stormStrike(player);
                }
            }

            if (AWAKE_UNTIL.getOrDefault(id, 0) > now && player.isAlive() && now % 4 == 0) {
                awakenedTick(player);
            }

            if (SHIELDS.containsKey(id)) {
                if (!player.isAlive()) {
                    SHIELDS.remove(id);
                } else if (SHIELD_UNTIL.getOrDefault(id, 0) <= now
                        || SHIELDS.get(id).stream().anyMatch(weapon -> weapon.level() != player.level()
                        || weapon.distanceTo(player) > 16.0F)) {
                    endShield(player);
                } else {
                    shieldTick(player);
                }
            }
        }
        if (stormEnded && STORM_UNTIL.isEmpty()) {
            clearWeather(server);
        }
    }
}
