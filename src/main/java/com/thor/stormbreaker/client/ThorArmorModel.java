package com.thor.stormbreaker.client;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.world.entity.EquipmentSlot;

/**
 * Custom armor geometry. Each slot gets its own model containing only its own cubes.
 * Texture atlas is 64x64: silver (0,0), dark leather (0,32), red (32,0), gold (32,32).
 */
public final class ThorArmorModel {
    private ThorArmorModel() {
    }

    public static HumanoidModel<HumanoidRenderState> create(EquipmentSlot slot) {
        MeshDefinition mesh = HumanoidModel.createMesh(CubeDeformation.NONE, 0.0F);
        PartDefinition root = mesh.getRoot();

        CubeListBuilder head = CubeListBuilder.create();
        CubeListBuilder body = CubeListBuilder.create();
        CubeListBuilder rightArm = CubeListBuilder.create();
        CubeListBuilder leftArm = CubeListBuilder.create();
        CubeListBuilder rightLeg = CubeListBuilder.create();
        CubeListBuilder leftLeg = CubeListBuilder.create();

        if (slot == EquipmentSlot.HEAD) {
            // Skull cap, brow band, cheek guards, neck guard and crest.
            head.texOffs(0, 0).addBox(-4.5F, -9.0F, -4.5F, 9.0F, 4.0F, 9.0F)
                    .texOffs(32, 32).addBox(-4.75F, -6.0F, -4.75F, 9.5F, 1.0F, 1.0F)
                    .texOffs(0, 0).addBox(-4.6F, -5.0F, -2.0F, 1.0F, 4.0F, 5.0F)
                    .texOffs(0, 0).addBox(3.6F, -5.0F, -2.0F, 1.0F, 4.0F, 5.0F)
                    .texOffs(0, 0).addBox(-4.5F, -5.0F, 3.5F, 9.0F, 4.0F, 1.0F)
                    .texOffs(32, 32).addBox(-0.5F, -10.0F, -4.0F, 1.0F, 1.0F, 8.0F);
            // Three feathers per wing, sweeping up and back.
            for (int side = -1; side <= 1; side += 2) {
                float x = side < 0 ? -5.5F : 4.5F;
                head.texOffs(32, 32).addBox(x, -8.0F, -2.0F, 1.0F, 3.0F, 3.0F)
                        .texOffs(0, 0).addBox(x, -12.0F, -1.0F, 1.0F, 5.0F, 2.0F)
                        .texOffs(0, 0).addBox(x, -14.0F, 1.0F, 1.0F, 7.0F, 2.0F)
                        .texOffs(0, 0).addBox(x, -15.0F, 3.0F, 1.0F, 6.0F, 2.0F);
            }
        } else if (slot == EquipmentSlot.CHEST) {
            body.texOffs(0, 32).addBox(-4.5F, -0.25F, -2.6F, 9.0F, 11.0F, 5.2F);
            // Six raised discs on the chest.
            for (int row = 0; row < 3; row++) {
                body.texOffs(0, 0).addBox(-3.5F, 1.0F + row * 3.0F, -3.2F, 2.0F, 2.0F, 1.0F)
                        .texOffs(0, 0).addBox(1.5F, 1.0F + row * 3.0F, -3.2F, 2.0F, 2.0F, 1.0F);
            }
            // Cape clasps and cape.
            body.texOffs(32, 32).addBox(-4.5F, -0.5F, -3.0F, 2.0F, 2.0F, 1.0F)
                    .texOffs(32, 32).addBox(2.5F, -0.5F, -3.0F, 2.0F, 2.0F, 1.0F);
            rightArm.texOffs(0, 0).addBox(-4.0F, -3.0F, -2.75F, 5.5F, 4.0F, 5.5F)
                    .texOffs(0, 32).addBox(-3.35F, 5.0F, -2.35F, 4.7F, 5.0F, 4.7F)
                    .texOffs(32, 32).addBox(-3.5F, 5.0F, -2.5F, 5.0F, 1.0F, 5.0F);
            leftArm.texOffs(0, 0).addBox(-1.5F, -3.0F, -2.75F, 5.5F, 4.0F, 5.5F)
                    .texOffs(0, 32).addBox(-1.35F, 5.0F, -2.35F, 4.7F, 5.0F, 4.7F)
                    .texOffs(32, 32).addBox(-1.5F, 5.0F, -2.5F, 5.0F, 1.0F, 5.0F);
        } else if (slot == EquipmentSlot.LEGS) {
            body.texOffs(32, 32).addBox(-4.4F, 10.0F, -2.5F, 8.8F, 2.0F, 5.0F)
                    .texOffs(32, 0).addBox(-1.5F, 12.0F, -2.9F, 3.0F, 5.0F, 0.5F);
            rightLeg.texOffs(0, 32).addBox(-2.3F, 0.0F, -2.3F, 4.6F, 8.0F, 4.6F)
                    .texOffs(0, 0).addBox(-1.5F, 5.0F, -3.0F, 3.0F, 3.0F, 1.0F);
            leftLeg.texOffs(0, 32).addBox(-2.3F, 0.0F, -2.3F, 4.6F, 8.0F, 4.6F)
                    .texOffs(0, 0).addBox(-1.5F, 5.0F, -3.0F, 3.0F, 3.0F, 1.0F);
        } else if (slot == EquipmentSlot.FEET) {
            rightLeg.texOffs(0, 0).addBox(-2.5F, 7.0F, -2.5F, 5.0F, 5.25F, 5.0F)
                    .texOffs(32, 32).addBox(-2.75F, 7.0F, -2.75F, 5.5F, 1.0F, 5.5F)
                    .texOffs(0, 32).addBox(-2.5F, 10.5F, -3.5F, 5.0F, 1.75F, 1.0F);
            leftLeg.texOffs(0, 0).addBox(-2.5F, 7.0F, -2.5F, 5.0F, 5.25F, 5.0F)
                    .texOffs(32, 32).addBox(-2.75F, 7.0F, -2.75F, 5.5F, 1.0F, 5.5F)
                    .texOffs(0, 32).addBox(-2.5F, 10.5F, -3.5F, 5.0F, 1.75F, 1.0F);
        }

        PartDefinition headPart = root.addOrReplaceChild("head", head, PartPose.offset(0.0F, 0.0F, 0.0F));
        headPart.addOrReplaceChild("hat", CubeListBuilder.create(), PartPose.ZERO);
        PartDefinition bodyPart = root.addOrReplaceChild("body", body, PartPose.offset(0.0F, 0.0F, 0.0F));
        // The cape hangs from its own pivot at the shoulders so it can swing.
        CubeListBuilder cape = CubeListBuilder.create();
        if (slot == EquipmentSlot.CHEST) {
            cape.texOffs(32, 0).addBox(-4.5F, 0.0F, 0.0F, 9.0F, 21.0F, 0.5F);
        }
        bodyPart.addOrReplaceChild("cape", cape, PartPose.offset(0.0F, -0.25F, 2.7F));
        root.addOrReplaceChild("right_arm", rightArm, PartPose.offset(-5.0F, 2.0F, 0.0F));
        root.addOrReplaceChild("left_arm", leftArm, PartPose.offset(5.0F, 2.0F, 0.0F));
        root.addOrReplaceChild("right_leg", rightLeg, PartPose.offset(-1.9F, 12.0F, 0.0F));
        root.addOrReplaceChild("left_leg", leftLeg, PartPose.offset(1.9F, 12.0F, 0.0F));

        return new Caped(LayerDefinition.create(mesh, 64, 64).bakeRoot());
    }

    /** Swings the cape with walking, and streams it out behind while flying. */
    private static final class Caped extends HumanoidModel<HumanoidRenderState> {
        private final ModelPart cape;

        private Caped(ModelPart root) {
            super(root);
            this.cape = root.getChild("body").getChild("cape");
        }

        @Override
        public void setupAnim(HumanoidRenderState state) {
            super.setupAnim(state);
            float flutter = (float) Math.sin(state.ageInTicks * 0.3F) * 0.08F;
            if (Boolean.TRUE.equals(state.getData(FlightPose.FLYING))) {
                cape.xRot = 1.2F + flutter * 2.0F;
            } else {
                cape.xRot = 0.1F + Math.min(1.0F, state.walkAnimationSpeed) * 0.9F + flutter * 0.4F;
            }
        }
    }
}
