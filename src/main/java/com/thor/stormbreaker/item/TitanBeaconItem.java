package com.thor.stormbreaker.item;

import com.thor.stormbreaker.boss.ThorBoss;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;

/** Right-click to summon a boss. Used up unless you are in Creative. */
public class TitanBeaconItem extends Item {
    private final String boss;

    public TitanBeaconItem(String boss, Properties properties) {
        super(properties);
        this.boss = boss;
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (level instanceof ServerLevel serverLevel && player instanceof ServerPlayer serverPlayer
                && ThorBoss.summon(serverLevel, serverPlayer, boss) && !player.isCreative()) {
            player.getItemInHand(hand).shrink(1);
        }
        return InteractionResult.SUCCESS;
    }
}
