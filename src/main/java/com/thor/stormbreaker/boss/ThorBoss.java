package com.thor.stormbreaker.boss;

import com.mojang.serialization.Codec;
import com.thor.stormbreaker.StormbreakerMod;
import com.thor.stormbreaker.registry.ModItems;
import com.thor.stormbreaker.world.ThroneQuest;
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
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.core.Holder;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Thanos, Hela, Loki and Surtur: boss-bar enemies summoned with their own items. */
public final class ThorBoss {
    private static final AttachmentType<String> KIND = AttachmentRegistry.create(
            StormbreakerMod.id("boss"), builder -> builder.persistent(Codec.STRING));

    private static final List<Mob> CLONES = new ArrayList<>();

    private static final Map<Mob, ServerBossEvent> BOSSES = new LinkedHashMap<>();

    private ThorBoss() {
    }

    public static boolean isBoss(LivingEntity entity) {
        return entity.getAttachedOrElse(KIND, null) != null;
    }

    public static boolean summon(ServerLevel level, ServerPlayer player, String kind) {
        Mob boss = create(level, kind);
        if (boss == null) {
            return false;
        }
        double angle = Math.toRadians(player.getYRot());
        boss.snapTo(player.getX() - Math.sin(angle) * 6.0, player.getY() + 1.0, player.getZ() + Math.cos(angle) * 6.0);
        boss.setCustomName(Component.translatable("entity.stormbreaker." + kind));
        boss.setPersistenceRequired();
        boss.setAttached(KIND, kind);
        switch (kind) {
            case "hela" -> {
                stats(boss, 450.0, 12.0, 1.3, 0.33);
                wear(boss, EquipmentSlot.MAINHAND, Items.NETHERITE_SWORD);
                wear(boss, EquipmentSlot.HEAD, Items.NETHERITE_HELMET);
            }
            case "loki" -> {
                stats(boss, 350.0, 10.0, 1.1, 0.38);
                wear(boss, EquipmentSlot.MAINHAND, Items.GOLDEN_SWORD);
                wear(boss, EquipmentSlot.HEAD, Items.GOLDEN_HELMET);
            }
            case "surtur" -> {
                stats(boss, 800.0, 18.0, 3.0, 0.26);
                wear(boss, EquipmentSlot.MAINHAND, Items.NETHERITE_SWORD);
            }
            default -> {
                stats(boss, 600.0, 14.0, 1.8, 0.3);
                wear(boss, EquipmentSlot.HEAD, Items.GOLDEN_HELMET);
                wear(boss, EquipmentSlot.CHEST, Items.NETHERITE_CHESTPLATE);
                wear(boss, EquipmentSlot.LEGS, Items.NETHERITE_LEGGINGS);
                wear(boss, EquipmentSlot.MAINHAND, Items.GOLDEN_SWORD);
            }
        }
        boss.setTarget(player);
        return level.addFreshEntity(boss);
    }

    private static Mob create(ServerLevel level, String kind) {
        if (kind.equals("loki")) {
            return EntityType.VINDICATOR.create(level, EntitySpawnReason.MOB_SUMMONED);
        }
        return EntityType.WITHER_SKELETON.create(level, EntitySpawnReason.MOB_SUMMONED);
    }

    private static void stats(Mob boss, double health, double damage, double scale, double speed) {
        set(boss, Attributes.MAX_HEALTH, health);
        set(boss, Attributes.ATTACK_DAMAGE, damage);
        set(boss, Attributes.SCALE, scale);
        set(boss, Attributes.KNOCKBACK_RESISTANCE, 1.0);
        set(boss, Attributes.MOVEMENT_SPEED, speed);
        set(boss, Attributes.FOLLOW_RANGE, 64.0);
        boss.setHealth(boss.getMaxHealth());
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
            if (entity instanceof Mob mob && isBoss(mob)) {
                BOSSES.computeIfAbsent(mob, key -> new ServerBossEvent(mob.getDisplayName(),
                        BossEvent.BossBarColor.PURPLE, BossEvent.BossBarOverlay.PROGRESS));
            }
        });
        ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
            if (entity instanceof Mob mob && isBoss(mob)) {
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
            // Loki's illusions fade after ten seconds.
            CLONES.removeIf(clone -> {
                if (clone.tickCount > 200) {
                    clone.discard();
                }
                return clone.isRemoved();
            });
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
        switch (boss.getAttachedOrElse(KIND, "thanos")) {
            case "hela" -> swordRain(level, boss, target);
            case "loki" -> illusions(level, boss, target);
            case "surtur" -> {
                target.igniteForSeconds(6.0F);
                level.sendParticles(ParticleTypes.FLAME, target.getX(), target.getY() + 1.0, target.getZ(),
                        120, 2.0, 1.0, 2.0, 0.05);
                level.explode(boss, target.getX(), target.getY(), target.getZ(), 3.5F, Level.ExplosionInteraction.NONE);
            }
            default -> {
                if (boss.distanceTo(target) > 10.0F) {
                    // Space Stone: step right next to the target.
                    boss.teleportTo(target.getX() + 2.0, target.getY(), target.getZ());
                } else {
                    // Power Stone: a blast that hurts but leaves blocks alone.
                    level.explode(boss, target.getX(), target.getY(), target.getZ(), 3.0F,
                            Level.ExplosionInteraction.NONE);
                }
            }
        }
    }

    private static void swordRain(ServerLevel level, Mob boss, LivingEntity target) {
        for (int i = 0; i < 24; i++) {
            Projectile blade = EntityType.ARROW.create(level, EntitySpawnReason.TRIGGERED);
            if (blade == null) {
                return;
            }
            blade.setOwner(boss);
            blade.snapTo(target.getX() + level.random.nextDouble() * 8.0 - 4.0, target.getY() + 12.0,
                    target.getZ() + level.random.nextDouble() * 8.0 - 4.0);
            blade.setDeltaMovement(0.0, -1.6, 0.0);
            level.addFreshEntity(blade);
        }
    }

    private static void illusions(ServerLevel level, Mob boss, LivingEntity target) {
        for (int i = 0; i < 4; i++) {
            Mob clone = create(level, "loki");
            if (clone == null) {
                return;
            }
            double angle = Math.PI / 2.0 * i;
            clone.snapTo(target.getX() + Math.cos(angle) * 4.0, target.getY(), target.getZ() + Math.sin(angle) * 4.0);
            clone.setCustomName(boss.getCustomName());
            set(clone, Attributes.MAX_HEALTH, 1.0);
            clone.setHealth(1.0F);
            wear(clone, EquipmentSlot.MAINHAND, Items.GOLDEN_SWORD);
            wear(clone, EquipmentSlot.HEAD, Items.GOLDEN_HELMET);
            clone.setTarget(target);
            level.addFreshEntity(clone);
            CLONES.add(clone);
        }
    }

    private static void loot(Mob boss) {
        if (!(boss.level() instanceof ServerLevel level)) {
            return;
        }
        String kind = boss.getAttachedOrElse(KIND, "thanos");
        ThroneQuest.bossKilled(level, boss.blockPosition(), kind);
        List<ItemStack> drops = new ArrayList<>(List.of(
                new ItemStack(ModItems.URU_BLOCK_ITEM, 4), new ItemStack(Items.NETHER_STAR, 2),
                new ItemStack(Items.ENCHANTED_GOLDEN_APPLE, 4), new ItemStack(Items.TOTEM_OF_UNDYING),
                new ItemStack(Items.NETHERITE_INGOT, 6)));
        if (kind.equals("thanos")) {
            drops.add(new ItemStack(ModItems.INFINITY_GAUNTLET));
        }
        for (ItemStack stack : drops) {
            ItemEntity item = new ItemEntity(level, boss.getX(), boss.getY() + 1.0, boss.getZ(), stack);
            item.setUnlimitedLifetime();
            level.addFreshEntity(item);
        }
        level.getServer().getPlayerList().broadcastSystemMessage(
                Component.translatable("message.stormbreaker.boss_dead", boss.getDisplayName()), false);
    }
}
