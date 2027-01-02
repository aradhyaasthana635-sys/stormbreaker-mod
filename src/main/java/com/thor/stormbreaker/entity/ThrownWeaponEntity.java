package com.thor.stormbreaker.entity;

import com.thor.stormbreaker.power.ThorAura;
import com.thor.stormbreaker.power.ThorCataclysm;
import com.thor.stormbreaker.power.ThorLightning;
import com.thor.stormbreaker.power.ThorPowers;
import com.thor.stormbreaker.registry.ModEntities;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public class ThrownWeaponEntity extends Entity {
    private static final EntityDataAccessor<ItemStack> ITEM =
            SynchedEntityData.defineId(ThrownWeaponEntity.class, EntityDataSerializers.ITEM_STACK);
    private static final double SPEED = 1.8;
    private static final double RANGE = 40.0;
    private static final float DAMAGE = 14.0F;

    private final Set<UUID> hitEntities = new HashSet<>();
    private String ownerId = "";
    private int returnSlot;
    private boolean piercing;
    private boolean returning;
    private double travelled;
    private Vec3 direction = Vec3.ZERO;
    private boolean guard;
    private boolean harmless;
    private boolean summoned;
    private boolean hunting;
    private boolean shielding;
    private boolean spinInHand;
    private final Deque<LivingEntity> quarry = new ArrayDeque<>();
    private double orbitAngle;
    private int flightTicks;
    private int hits;
    private LivingEntity guardTarget;

    public ThrownWeaponEntity(EntityType<? extends ThrownWeaponEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    public ThrownWeaponEntity(ServerLevel level, Player owner, ItemStack stack, int slot, boolean piercing) {
        this(ModEntities.THROWN_WEAPON, level);
        this.ownerId = owner.getUUID().toString();
        this.returnSlot = slot;
        this.piercing = piercing;
        this.direction = owner.getLookAngle().normalize();
        this.entityData.set(ITEM, stack);
        this.setPos(owner.getX(), owner.getEyeY() - 0.4, owner.getZ());
        this.setYRot(owner.getYRot());
    }

    public ItemStack getItem() {
        return this.entityData.get(ITEM);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(ITEM, ItemStack.EMPTY);
    }

    @Override
    public void tick() {
        super.tick();
        if (!(this.level() instanceof ServerLevel level)) {
            return;
        }
        ServerPlayer owner = findOwner(level);
        if (owner == null || !owner.isAlive()) {
            dropAsItem(level);
            return;
        }
        if (owner.level() != level || (!guard && !shielding && ++flightTicks > (hunting ? 400 : 200))) {
            giveBack((ServerLevel) owner.level(), owner);
            return;
        }
        ThorPowers.keepFlight(owner);
        if (shielding) {
            shieldTick(owner);
            return;
        }
        if (hunting) {
            huntTick(level, owner);
            return;
        }
        if (guard) {
            guardTick(level, owner);
            return;
        }

        Vec3 from = this.position();
        Vec3 to;
        if (returning) {
            Vec3 target = owner.position().add(0.0, owner.getBbHeight() * 0.6, 0.0);
            Vec3 offset = target.subtract(from);
            if (offset.length() <= SPEED) {
                giveBack(level, owner);
                return;
            }
            to = from.add(offset.normalize().scale(SPEED));
        } else {
            to = from.add(direction.scale(SPEED));
            HitResult block = level.clip(new ClipContext(from, to,
                    ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
            if (block.getType() != HitResult.Type.MISS) {
                to = block.getLocation();
                returning = true;
            }
            travelled += SPEED;
            if (travelled >= RANGE) {
                returning = true;
            }
        }

        if (!harmless) {
            hitAlong(level, owner, from, to);
        }
        this.setPos(to.x, to.y, to.z);
    }

    private void hitAlong(ServerLevel level, ServerPlayer owner, Vec3 from, Vec3 to) {
        // The normal throw stops at its first target and hits nothing on the way home.
        if (returning && !piercing && !hitEntities.isEmpty()) {
            return;
        }
        AABB sweep = new AABB(from, to).inflate(1.0);
        List<LivingEntity> targets = new ArrayList<>(level.getEntitiesOfClass(LivingEntity.class, sweep,
                entity -> canHit(owner, entity, from, to)));
        targets.sort(Comparator.comparingDouble(entity -> entity.distanceToSqr(from)));

        for (LivingEntity target : targets) {
            hitEntities.add(target.getUUID());
            DamageSource source = level.damageSources().thrown(this, owner);
            float damage = EnchantmentHelper.modifyDamage(level, getItem(), target, source, DAMAGE);
            target.hurtServer(level, source, damage);
            target.invulnerableTime = 0;
            ThorLightning.strike(level, target.position(), owner);
            if (!piercing) {
                returning = true;
                break;
            }
        }
    }

    public void startGuard(double angle) {
        this.guard = true;
        this.orbitAngle = angle;
    }

    public void setGuardTarget(LivingEntity target) {
        this.guardTarget = target;
    }

    public boolean isAttacking() {
        return guardTarget != null && guardTarget.isAlive() && !guardTarget.isRemoved();
    }

    /** Stops circling or attacking and flies home without hitting anything. */
    public void recall() {
        this.guard = false;
        this.guardTarget = null;
        this.hunting = false;
        this.shielding = false;
        this.quarry.clear();
        this.returning = true;
        this.harmless = true;
        this.flightTicks = 0;
    }

    public void returnNow(ServerPlayer owner) {
        if (!isRemoved()) {
            giveBack((ServerLevel) owner.level(), owner);
        }
    }

    /** Called from the ground: fly home, then greet the owner with lightning. */
    public void summon() {
        recall();
        this.summoned = true;
    }

    /** Mjolnir spins in front of the owner; Stormbreaker circles around them. */
    public void startShield(boolean inHand) {
        this.shielding = true;
        this.spinInHand = inHand;
    }

    private void shieldTick(ServerPlayer owner) {
        Vec3 goal;
        if (spinInHand) {
            goal = owner.getEyePosition().add(owner.getLookAngle().scale(1.3)).add(0.0, -0.6, 0.0);
            setYRot(owner.getYRot() + 90.0F);
        } else {
            orbitAngle += 0.55;
            goal = owner.position().add(Math.cos(orbitAngle) * 1.8, 0.8, Math.sin(orbitAngle) * 1.8);
            setYRot((float) Math.toDegrees(-orbitAngle));
        }
        setPos(goal.x, goal.y, goal.z);
    }

    public void startHunt(List<LivingEntity> targets) {
        this.guard = false;
        this.guardTarget = null;
        this.returning = false;
        this.hunting = true;
        this.flightTicks = 0;
        this.quarry.clear();
        this.quarry.addAll(targets);
    }

    private void huntTick(ServerLevel level, ServerPlayer owner) {
        while (!quarry.isEmpty() && (!quarry.peek().isAlive() || quarry.peek().isRemoved()
                || quarry.peek().level() != level || quarry.peek().distanceTo(owner) > 32.0F)) {
            quarry.poll();
        }
        LivingEntity target = quarry.peek();
        if (target == null) {
            recall();
            return;
        }
        Vec3 from = position();
        Vec3 goal = target.position().add(0.0, target.getBbHeight() * 0.6, 0.0);
        Vec3 offset = goal.subtract(from);
        boolean arrived = offset.length() <= 3.0;
        Vec3 next = arrived ? goal : from.add(offset.normalize().scale(3.0));
        setPos(next.x, next.y, next.z);
        level.sendParticles(ParticleTypes.ELECTRIC_SPARK, next.x, next.y, next.z, 8, 0.2, 0.2, 0.2, 0.05);
        if (arrived) {
            quarry.poll();
            target.invulnerableTime = 0;
            DamageSource source = level.damageSources().thrown(this, owner);
            target.hurtServer(level, source,
                    EnchantmentHelper.modifyDamage(level, getItem(), target, source, 18.0F));
            target.invulnerableTime = 0;
            ThorCataclysm.nuke(owner, target.position(), 15);
        }
    }

    private void guardTick(ServerLevel level, ServerPlayer owner) {
        if (!isAttacking() || guardTarget.level() != level || guardTarget.distanceTo(owner) > 40.0F) {
            guardTarget = null;
        }
        orbitAngle += 0.12;
        Vec3 goal = guardTarget != null
                ? guardTarget.position().add(0.0, guardTarget.getBbHeight() * 0.6, 0.0)
                : owner.position().add(Math.cos(orbitAngle) * 2.5, 1.2, Math.sin(orbitAngle) * 2.5);
        Vec3 offset = goal.subtract(position());
        Vec3 next = offset.length() <= SPEED ? goal : position().add(offset.normalize().scale(SPEED));
        setPos(next.x, next.y, next.z);
        setYRot((float) Math.toDegrees(-orbitAngle));

        if (guardTarget != null && tickCount % 10 == 0 && position().distanceTo(goal) < 1.5) {
            guardTarget.invulnerableTime = 0;
            DamageSource source = level.damageSources().thrown(this, owner);
            guardTarget.hurtServer(level, source,
                    EnchantmentHelper.modifyDamage(level, getItem(), guardTarget, source, DAMAGE));
            if (++hits % 3 == 0) {
                guardTarget.invulnerableTime = 0;
                ThorLightning.strike(level, guardTarget.position(), owner);
            }
        }
    }

    private boolean canHit(ServerPlayer owner, LivingEntity entity, Vec3 from, Vec3 to) {
        if (entity == owner || !entity.isAlive() || entity instanceof ArmorStand
                || hitEntities.contains(entity.getUUID()) || owner.isAlliedTo(entity)) {
            return false;
        }
        if (entity instanceof Player player && (player.isSpectator() || !owner.canHarmPlayer(player))) {
            return false;
        }
        AABB box = entity.getBoundingBox().inflate(0.4);
        return box.contains(from) || box.clip(from, to).isPresent();
    }

    private ServerPlayer findOwner(ServerLevel level) {
        if (ownerId.isEmpty()) {
            return null;
        }
        return level.getServer().getPlayerList().getPlayer(UUID.fromString(ownerId));
    }

    private void giveBack(ServerLevel level, ServerPlayer owner) {
        ItemStack stack = getItem().copy();
        if (summoned) {
            ThorLightning.visual(level, owner.position());
            ThorAura.start(owner, 100);
        }
        if (owner.getInventory().getItem(returnSlot).isEmpty()) {
            owner.getInventory().setItem(returnSlot, stack);
        } else if (!owner.getInventory().add(stack)) {
            owner.drop(stack, false);
        }
        level.playSound(null, owner.getX(), owner.getY(), owner.getZ(),
                SoundEvents.TRIDENT_RETURN, SoundSource.PLAYERS, 1.0F, 1.0F);
        this.discard();
    }

    private void dropAsItem(ServerLevel level) {
        ItemStack stack = getItem().copy();
        if (!stack.isEmpty()) {
            ItemEntity item = new ItemEntity(level, getX(), getY(), getZ(), stack);
            item.setUnlimitedLifetime();
            level.addFreshEntity(item);
        }
        this.discard();
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        return false;
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        this.entityData.set(ITEM, input.read("Item", ItemStack.CODEC).orElse(ItemStack.EMPTY));
        this.ownerId = input.getStringOr("Owner", "");
        this.returnSlot = input.getIntOr("Slot", 0);
        this.returning = true;
        this.harmless = true;
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        if (!getItem().isEmpty()) {
            output.store("Item", ItemStack.CODEC, getItem());
        }
        output.putString("Owner", ownerId);
        output.putInt("Slot", returnSlot);
    }
}
