package com.thor.stormbreaker.network;

import com.thor.stormbreaker.StormbreakerMod;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record AbilityPayload(int ability) implements CustomPacketPayload {
    public static final int TARGETED_LIGHTNING = 0;
    public static final int LIGHTNING_RING = 1;
    public static final int BIFROST = 2;
    public static final int GROUND_SMASH = 3;
    public static final int GUARD_TOGGLE = 4;
    public static final int GUARD_ATTACK = 5;
    public static final int CALL = 6;
    public static final int BLAST = 7;
    public static final int HUNT = 8;
    public static final int CHARGE_START = 9;
    public static final int CHARGE_RELEASE = 10;
    public static final int THUNDERSTORM = 11;
    public static final int AWAKEN = 12;
    public static final int SHIELD = 13;
    public static final int RELEASE_BLAST = 14;
    public static final int ICE_PRISON = 15;
    public static final int VORTEX = 16;
    public static final int THUNDER_CLAP = 17;
    public static final int CATACLYSM = 18;

    public static final CustomPacketPayload.Type<AbilityPayload> TYPE =
            new CustomPacketPayload.Type<>(StormbreakerMod.id("ability"));

    public static final StreamCodec<RegistryFriendlyByteBuf, AbilityPayload> CODEC =
            StreamCodec.composite(ByteBufCodecs.VAR_INT, AbilityPayload::ability, AbilityPayload::new);

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
