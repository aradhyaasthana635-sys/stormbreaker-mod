package com.thor.stormbreaker.network;

import com.thor.stormbreaker.StormbreakerMod;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Asks clients to play a body animation on one player. */
public record AnimationPayload(int entityId, int animation, int ticks) implements CustomPacketPayload {
    public static final int CROSS = 1;
    public static final int SPIN = 2;
    public static final int RAISE = 3;

    public static final CustomPacketPayload.Type<AnimationPayload> TYPE =
            new CustomPacketPayload.Type<>(StormbreakerMod.id("animation"));

    public static final StreamCodec<RegistryFriendlyByteBuf, AnimationPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, AnimationPayload::entityId,
            ByteBufCodecs.VAR_INT, AnimationPayload::animation,
            ByteBufCodecs.VAR_INT, AnimationPayload::ticks,
            AnimationPayload::new);

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
