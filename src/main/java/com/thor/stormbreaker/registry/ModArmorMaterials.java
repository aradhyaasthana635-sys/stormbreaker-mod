package com.thor.stormbreaker.registry;

import com.thor.stormbreaker.StormbreakerMod;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.equipment.ArmorMaterial;
import net.minecraft.world.item.equipment.ArmorType;
import net.minecraft.world.item.equipment.EquipmentAsset;
import net.minecraft.world.item.equipment.EquipmentAssets;

import java.util.Map;

public final class ModArmorMaterials {
    public static final TagKey<Item> URU_REPAIR =
            TagKey.create(Registries.ITEM, StormbreakerMod.id("uru_repair"));

    public static final ResourceKey<EquipmentAsset> THOR_ASSET =
            ResourceKey.create(EquipmentAssets.ROOT_ID, StormbreakerMod.id("thor"));

    // Netherite is 3/8/6/3 armor, 3 toughness, 0.1 knockback resistance.
    public static final ArmorMaterial THOR = new ArmorMaterial(
            50,
            Map.of(
                    ArmorType.HELMET, 4,
                    ArmorType.CHESTPLATE, 10,
                    ArmorType.LEGGINGS, 7,
                    ArmorType.BOOTS, 4,
                    ArmorType.BODY, 20
            ),
            22,
            SoundEvents.ARMOR_EQUIP_NETHERITE,
            4.0F,
            0.2F,
            URU_REPAIR,
            THOR_ASSET
    );

    private ModArmorMaterials() {
    }
}
