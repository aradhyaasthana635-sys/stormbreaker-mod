package com.thor.stormbreaker.mixin;

import com.thor.stormbreaker.client.FlightPose;
import com.thor.stormbreaker.network.AnimationPayload;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Thor's flying pose: weapon arm raised, legs trailing with a gentle sway. */
@Mixin(HumanoidModel.class)
public class HumanoidModelMixin {
    @Shadow @Final public ModelPart rightArm;
    @Shadow @Final public ModelPart leftArm;
    @Shadow @Final public ModelPart rightLeg;
    @Shadow @Final public ModelPart leftLeg;

    @Inject(method = "setupAnim(Lnet/minecraft/client/renderer/entity/state/HumanoidRenderState;)V",
            at = @At("TAIL"), require = 0)
    private void stormbreaker$flyingPose(HumanoidRenderState state, CallbackInfo info) {
        Integer animation = state.getData(FlightPose.ANIMATION);
        if (animation != null && animation != 0) {
            float shake = (float) Math.sin(state.ageInTicks * 2.0F) * 0.04F;
            if (animation == AnimationPayload.CROSS) {
                // Both weapons held out and crossed in front of the chest.
                rightArm.xRot = -1.55F + shake;
                rightArm.yRot = -0.65F;
                leftArm.xRot = -1.55F - shake;
                leftArm.yRot = 0.65F;
            } else if (animation == AnimationPayload.SPIN) {
                rightArm.xRot = shake;
                rightArm.zRot = 1.55F;
                leftArm.xRot = -shake;
                leftArm.zRot = -1.55F;
            } else {
                rightArm.xRot = -3.0F + shake;
                rightArm.zRot = 0.1F;
            }
            return;
        }
        if (!Boolean.TRUE.equals(state.getData(FlightPose.FLYING))) {
            return;
        }
        if (Boolean.TRUE.equals(state.getData(FlightPose.FAST))) {
            // Superman dive: weapon arm forward, body straight.
            rightArm.xRot = -3.14F;
            leftArm.xRot = 0.1F;
            leftArm.zRot = -0.1F;
            rightLeg.xRot = 0.05F;
            leftLeg.xRot = 0.05F;
            return;
        }
        float sway = (float) Math.sin(state.ageInTicks * 0.2F) * 0.08F;
        rightArm.xRot = -2.9F + sway;
        rightArm.yRot = 0.0F;
        rightArm.zRot = 0.05F;
        leftArm.xRot = 0.25F - sway;
        leftArm.zRot = -0.2F;
        rightLeg.xRot = 0.15F + sway;
        leftLeg.xRot = 0.4F - sway;
    }
}
