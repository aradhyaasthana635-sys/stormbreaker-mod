package com.thor.stormbreaker.block;

import com.thor.stormbreaker.boss.ThorBoss;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/** The heart of a boss arena. Right-click to wake the boss; the altar is used up. */
public class BossAltarBlock extends Block {
    private final String boss;

    public BossAltarBlock(String boss, Properties properties) {
        super(properties);
        this.boss = boss;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
                                               BlockHitResult hit) {
        if (level instanceof ServerLevel serverLevel && player instanceof ServerPlayer serverPlayer
                && ThorBoss.summon(serverLevel, serverPlayer, boss)) {
            serverLevel.removeBlock(pos, false);
        }
        return InteractionResult.SUCCESS;
    }
}
