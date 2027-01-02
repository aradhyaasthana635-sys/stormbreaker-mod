package com.thor.stormbreaker;

import com.thor.stormbreaker.network.AbilityPayload;
import com.thor.stormbreaker.network.AnimationPayload;
import com.thor.stormbreaker.network.BifrostPayload;
import com.thor.stormbreaker.network.CooldownPayload;
import com.thor.stormbreaker.power.ThorAbilities;
import com.thor.stormbreaker.power.ThorAura;
import com.thor.stormbreaker.power.ThorCataclysm;
import com.thor.stormbreaker.world.ThroneQuest;
import com.thor.stormbreaker.power.ThorCall;
import com.thor.stormbreaker.power.ThorGroundSmash;
import com.thor.stormbreaker.power.ThorGoat;
import com.thor.stormbreaker.power.ThorGuard;
import com.thor.stormbreaker.progression.ThorUpgrades;
import com.thor.stormbreaker.power.ThorPowers;
import com.thor.stormbreaker.power.ThorStorm;
import com.thor.stormbreaker.power.ThorUltimates;
import com.thor.stormbreaker.boss.ThorBoss;
import com.thor.stormbreaker.progression.ThorProgression;
import com.thor.stormbreaker.progression.ThorWorthiness;
import com.thor.stormbreaker.registry.ModEntities;
import com.thor.stormbreaker.registry.ModItems;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.resources.Identifier;

public class StormbreakerMod implements ModInitializer {
    public static final String MOD_ID = "stormbreaker";

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(MOD_ID, path);
    }

    @Override
    public void onInitialize() {
        ModItems.register();
        ModEntities.register();

        PayloadTypeRegistry.playC2S().register(AbilityPayload.TYPE, AbilityPayload.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(AbilityPayload.TYPE,
                (payload, context) -> {
                    if (!ThorUltimates.use(context.player(), payload.ability())) {
                        ThorAbilities.use(context.player(), payload.ability());
                    }
                });
        PayloadTypeRegistry.playS2C().register(CooldownPayload.TYPE, CooldownPayload.CODEC);
        PayloadTypeRegistry.playS2C().register(AnimationPayload.TYPE, AnimationPayload.CODEC);

        PayloadTypeRegistry.playC2S().register(BifrostPayload.TYPE, BifrostPayload.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(BifrostPayload.TYPE,
                (payload, context) -> ThorAbilities.travel(context.player(), payload));

        ThorPowers.register();
        ThorGroundSmash.register();
        ThorGuard.register();
        ThorCall.register();
        ThorAura.register();
        ThorStorm.register();
        ThorUltimates.register();
        ThorBoss.register();
        ThorCataclysm.register();
        ThroneQuest.register();
        ThorGoat.register();
        ThorUpgrades.register();
        ThorWorthiness.register();
        ThorProgression.register();
    }
}
