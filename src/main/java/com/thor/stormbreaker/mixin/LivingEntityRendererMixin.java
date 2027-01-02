package com.thor.stormbreaker.mixin;

import com.thor.stormbreaker.client.FlightPose;
import com.thor.stormbreaker.client.ThorAnimations;
import com.thor.stormbreaker.network.AnimationPayload;
import com.thor.stormbreaker.power.ThorPowers;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntityRenderer.class)
public class LivingEntityRendererMixin {
    @Inject(method = "extractRenderState(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;F)V",
            at = @At("TAIL"), require = 0)
    private void stormbreaker$markFlying(LivingEntity entity, LivingEntityRenderState state, float partialTick,
                                         CallbackInfo info) {
        boolean flying = entity instanceof Player player
                && (ThorPowers.isWeapon(player.getMainHandItem()) || ThorPowers.isWeapon(player.getOffhandItem()))
                && !player.onGround() && !player.isInWater() && !player.isPassenger()
                // Only your own client knows for sure whether you are flying or just jumping.
                && (!player.isLocalPlayer() || player.getAbilities().flying);
        state.setData(FlightPose.FLYING, flying);
        state.setData(FlightPose.FAST, flying && entity.isSprinting());
        int animation = entity instanceof Player ? ThorAnimations.current(entity.getId()) : 0;
        state.setData(FlightPose.ANIMATION, animation);
        if (animation == AnimationPayload.SPIN) {
            state.bodyRot = ((entity.tickCount + partialTick) * 36.0F) % 360.0F;
        }
    }
}
