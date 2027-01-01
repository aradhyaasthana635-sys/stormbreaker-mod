package com.thor.stormbreaker.block;

import com.thor.stormbreaker.progression.ThorWorthiness;
import com.thor.stormbreaker.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Mjolnir stuck in the ground. Only the worthy can lift it. */
public class MjolnirRestBlock extends Block {
    private static final VoxelShape SHAPE = Block.box(1.0, 0.0, 4.0, 15.0, 16.0, 12.0);

    public MjolnirRestBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
                                               BlockHitResult hit) {
        if (!(level instanceof ServerLevel serverLevel) || !(player instanceof ServerPlayer serverPlayer)) {
            return InteractionResult.SUCCESS;
        }
        if (!ThorWorthiness.isWorthy(serverPlayer)) {
            serverPlayer.displayClientMessage(Component.translatable("message.stormbreaker.cannot_lift"), true);
            serverLevel.playSound(null, pos, SoundEvents.ANVIL_LAND, SoundSource.BLOCKS, 0.7F, 0.6F);
            return InteractionResult.SUCCESS;
        }
        serverLevel.removeBlock(pos, false);
        ItemStack mjolnir = new ItemStack(ModItems.MJOLNIR);
        if (!serverPlayer.getInventory().add(mjolnir)) {
            serverPlayer.drop(mjolnir, false);
        }
        serverPlayer.displayClientMessage(Component.translatable("message.stormbreaker.worthy"), false);
        serverLevel.playSound(null, pos, SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.BLOCKS, 2.0F, 1.0F);
        return InteractionResult.SUCCESS;
    }
}
