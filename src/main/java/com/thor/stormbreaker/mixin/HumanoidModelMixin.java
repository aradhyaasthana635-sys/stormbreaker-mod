package com.thor.stormbreaker.mixin;

import com.thor.stormbreaker.client.FlightPose;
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
        if (!Boolean.TRUE.equals(state.getData(FlightPose.FLYING))) {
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
