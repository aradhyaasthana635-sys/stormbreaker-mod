package com.thor.stormbreaker.item;

import com.thor.stormbreaker.boss.ThorBoss;
import com.thor.stormbreaker.power.ThorGoat;
import com.thor.stormbreaker.power.ThorLightning;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;

/** Snap: every mob within 48 blocks turns to dust. Bosses, pets and players are spared. */
public class InfinityGauntletItem extends Item {
    public InfinityGauntletItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (level instanceof ServerLevel serverLevel && player instanceof ServerPlayer snapper) {
            for (Mob mob : serverLevel.getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(48.0),
                    mob -> mob.isAlive() && !ThorBoss.isBoss(mob) && !ThorGoat.isGoat(mob)
                            && !(mob instanceof OwnableEntity pet && pet.getOwner() == snapper))) {
                serverLevel.sendParticles(ParticleTypes.ASH, mob.getX(), mob.getY() + 1.0, mob.getZ(),
                        60, 0.4, 0.8, 0.4, 0.02);
                mob.hurtServer(serverLevel, serverLevel.damageSources().playerAttack(snapper), 100000.0F);
            }
            ThorLightning.visual(serverLevel, player.position());
            serverLevel.playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.PLAYERS, 3.0F, 0.5F);
            player.getCooldowns().addCooldown(player.getItemInHand(hand), 1200);
        }
        return InteractionResult.SUCCESS;
    }
}
