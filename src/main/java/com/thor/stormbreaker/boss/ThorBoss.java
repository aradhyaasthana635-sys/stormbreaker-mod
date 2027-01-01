package com.thor.stormbreaker.boss;

import com.mojang.serialization.Codec;
import com.thor.stormbreaker.StormbreakerMod;
import com.thor.stormbreaker.registry.ModItems;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.core.Holder;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Thanos: a giant, boss-bar enemy summoned with the Titan Beacon. */
public final class ThorBoss {
    private static final AttachmentType<Boolean> THANOS = AttachmentRegistry.create(
            StormbreakerMod.id("thanos"), builder -> builder.persistent(Codec.BOOL));

    private static final Map<Mob, ServerBossEvent> BOSSES = new LinkedHashMap<>();

    private ThorBoss() {
    }

    public static boolean summon(ServerLevel level, ServerPlayer player) {
        Mob boss = EntityType.WITHER_SKELETON.create(level, EntitySpawnReason.MOB_SUMMONED);
        if (boss == null) {
            return false;
        }
        double angle = Math.toRadians(player.getYRot());
        boss.snapTo(player.getX() - Math.sin(angle) * 6.0, player.getY() + 1.0, player.getZ() + Math.cos(angle) * 6.0);
        boss.setCustomName(Component.translatable("entity.stormbreaker.thanos"));
        boss.setPersistenceRequired();
        boss.setAttached(THANOS, true);
        set(boss, Attributes.MAX_HEALTH, 600.0);
        set(boss, Attributes.ATTACK_DAMAGE, 14.0);
        set(boss, Attributes.SCALE, 1.8);
        set(boss, Attributes.KNOCKBACK_RESISTANCE, 1.0);
        set(boss, Attributes.MOVEMENT_SPEED, 0.3);
        set(boss, Attributes.FOLLOW_RANGE, 64.0);
        boss.setHealth(boss.getMaxHealth());
        wear(boss, EquipmentSlot.HEAD, Items.GOLDEN_HELMET);
        wear(boss, EquipmentSlot.CHEST, Items.NETHERITE_CHESTPLATE);
        wear(boss, EquipmentSlot.LEGS, Items.NETHERITE_LEGGINGS);
        wear(boss, EquipmentSlot.MAINHAND, Items.GOLDEN_SWORD);
        boss.setTarget(player);
        return level.addFreshEntity(boss);
    }

    private static void set(Mob boss, Holder<Attribute> attribute, double value) {
        AttributeInstance instance = boss.getAttribute(attribute);
        if (instance != null) {
            instance.setBaseValue(value);
        }
    }

    private static void wear(Mob boss, EquipmentSlot slot, net.minecraft.world.item.Item item) {
        boss.setItemSlot(slot, new ItemStack(item));
        boss.setDropChance(slot, 0.0F);
    }

    public static void register() {
        // Also picks the boss back up after a reload.
        ServerEntityEvents.ENTITY_LOAD.register((entity, level) -> {
            if (entity instanceof Mob mob && mob.getAttachedOrElse(THANOS, false)) {
                BOSSES.computeIfAbsent(mob, key -> new ServerBossEvent(mob.getDisplayName(),
                        BossEvent.BossBarColor.PURPLE, BossEvent.BossBarOverlay.PROGRESS));
            }
        });
        ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
            if (entity instanceof Mob mob && mob.getAttachedOrElse(THANOS, false)) {
                loot(mob);
            }
        });
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            List<Mob> gone = new ArrayList<>();
            BOSSES.forEach((boss, bar) -> {
                if (boss.isRemoved() || !boss.isAlive() || !(boss.level() instanceof ServerLevel level)) {
                    bar.removeAllPlayers();
                    gone.add(boss);
                    return;
                }
                bar.setProgress(Math.max(0.0F, boss.getHealth() / boss.getMaxHealth()));
                for (ServerPlayer player : server.getPlayerList().getPlayers()) {
                    if (player.level() == level && player.distanceTo(boss) < 64.0F) {
                        bar.addPlayer(player);
                    } else {
                        bar.removePlayer(player);
                    }
                }
                if (boss.tickCount % 100 == 99) {
                    specialAttack(level, boss);
                }
            });
            gone.forEach(BOSSES::remove);
        });
    }

    private static void specialAttack(ServerLevel level, Mob boss) {
        LivingEntity target = boss.getTarget();
        if (target == null || !target.isAlive()) {
            return;
        }
        level.sendParticles(ParticleTypes.PORTAL, boss.getX(), boss.getY() + 2.0, boss.getZ(),
                80, 1.0, 1.5, 1.0, 0.5);
        level.playSound(null, boss.getX(), boss.getY(), boss.getZ(),
                SoundEvents.BEACON_ACTIVATE, SoundSource.HOSTILE, 2.0F, 0.5F);
        if (boss.distanceTo(target) > 10.0F) {
            // Space Stone: step right next to the target.
            boss.teleportTo(target.getX() + 2.0, target.getY(), target.getZ());
        } else {
            // Power Stone: a blast that hurts but leaves blocks alone.
            level.explode(boss, target.getX(), target.getY(), target.getZ(), 3.0F, Level.ExplosionInteraction.NONE);
        }
    }

    private static void loot(Mob boss) {
        if (!(boss.level() instanceof ServerLevel level)) {
            return;
        }
        ItemStack[] drops = {
                new ItemStack(ModItems.URU_BLOCK_ITEM, 4), new ItemStack(Items.NETHER_STAR, 2),
                new ItemStack(Items.ENCHANTED_GOLDEN_APPLE, 4), new ItemStack(Items.TOTEM_OF_UNDYING),
                new ItemStack(Items.NETHERITE_INGOT, 6)
        };
        for (ItemStack stack : drops) {
            ItemEntity item = new ItemEntity(level, boss.getX(), boss.getY() + 1.0, boss.getZ(), stack);
            item.setUnlimitedLifetime();
            level.addFreshEntity(item);
        }
        level.getServer().getPlayerList().broadcastSystemMessage(
                Component.translatable("message.stormbreaker.thanos_dead"), false);
    }
}
