package com.thor.stormbreaker.registry;

import com.thor.stormbreaker.StormbreakerMod;
import com.thor.stormbreaker.entity.ThrownWeaponEntity;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;

public final class ModEntities {
    private static final ResourceKey<EntityType<?>> THROWN_WEAPON_KEY =
            ResourceKey.create(Registries.ENTITY_TYPE, StormbreakerMod.id("thrown_weapon"));

    public static final EntityType<ThrownWeaponEntity> THROWN_WEAPON = Registry.register(
            BuiltInRegistries.ENTITY_TYPE,
            THROWN_WEAPON_KEY,
            EntityType.Builder.<ThrownWeaponEntity>of(ThrownWeaponEntity::new, MobCategory.MISC)
                    .sized(0.8F, 0.8F)
                    .clientTrackingRange(8)
                    .updateInterval(1)
                    .noLootTable()
                    .fireImmune()
                    .build(THROWN_WEAPON_KEY));

    private ModEntities() {
    }

    public static void register() {
        // Calling this loads the class, which performs the registration above.
    }
}
