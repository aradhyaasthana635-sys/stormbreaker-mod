package com.thor.stormbreaker.item;

import com.thor.stormbreaker.power.ThorGoat;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;

/** Right-click to call Toothgnasher. */
public class GoatWhistleItem extends Item {
    public GoatWhistleItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (level instanceof ServerLevel serverLevel && player instanceof ServerPlayer caller
                && ThorGoat.summon(serverLevel, caller)) {
            player.getCooldowns().addCooldown(player.getItemInHand(hand), 200);
        }
        return InteractionResult.SUCCESS;
    }
}
