package com.thor.stormbreaker.network;

import com.thor.stormbreaker.StormbreakerMod;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Tells the client to show a cooldown bar for one power. */
public record CooldownPayload(int ability, int ticks) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<CooldownPayload> TYPE =
            new CustomPacketPayload.Type<>(StormbreakerMod.id("cooldown"));

    public static final StreamCodec<RegistryFriendlyByteBuf, CooldownPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, CooldownPayload::ability,
            ByteBufCodecs.VAR_INT, CooldownPayload::ticks,
            CooldownPayload::new);

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
