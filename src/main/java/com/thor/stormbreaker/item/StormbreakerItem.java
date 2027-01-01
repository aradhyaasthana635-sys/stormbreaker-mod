package com.thor.stormbreaker.item;

import com.thor.stormbreaker.progression.ThorUpgrades;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ToolMaterial;
import net.minecraft.world.level.Level;

public class StormbreakerItem extends AxeItem {
    public StormbreakerItem(ToolMaterial material, float attackDamage, float attackSpeed, Properties properties) {
        super(material, attackDamage, attackSpeed, properties);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        return WeaponMechanics.throwWeapon(level, player, hand);
    }

    @Override
    public float getAttackDamageBonus(Entity target, float damage, DamageSource source) {
        return WeaponMechanics.smashBonus(target, source) + ThorUpgrades.bonus(source);
    }

    @Override
    public void hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        WeaponMechanics.onHit(target, attacker);
    }

    @Override
    public void postHurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        WeaponMechanics.afterHit(attacker);
    }
}
