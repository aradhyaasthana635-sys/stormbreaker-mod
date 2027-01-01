package com.thor.stormbreaker.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.thor.stormbreaker.StormbreakerMod;
import net.fabricmc.fabric.api.client.rendering.v1.ArmorRenderer;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;

import java.util.EnumMap;
import java.util.Map;

public class ThorArmorRenderer implements ArmorRenderer {
    private static final Identifier TEXTURE = StormbreakerMod.id("textures/entity/thor_armor.png");

    private final Map<EquipmentSlot, HumanoidModel<HumanoidRenderState>> models = new EnumMap<>(EquipmentSlot.class);

    @Override
    public void render(PoseStack poseStack, SubmitNodeCollector collector, ItemStack stack,
                       HumanoidRenderState state, EquipmentSlot slot, int light,
                       HumanoidModel<HumanoidRenderState> contextModel) {
        HumanoidModel<HumanoidRenderState> model = models.computeIfAbsent(slot, ThorArmorModel::create);
        collector.submitModel(model, state, poseStack, RenderTypes.armorCutoutNoCull(TEXTURE),
                light, OverlayTexture.NO_OVERLAY, state.outlineColor, null);
    }
}
