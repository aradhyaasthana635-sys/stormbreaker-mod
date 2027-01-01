package com.thor.stormbreaker.network;

import com.thor.stormbreaker.StormbreakerMod;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** A Bifrost destination chosen in the menu. If autoY is set, the server finds the ground. */
public record BifrostPayload(int dimension, int x, int y, int z, boolean autoY) implements CustomPacketPayload {
    public static final int OVERWORLD = 0;
    public static final int NETHER = 1;
    public static final int END = 2;
    public static final int ASGARD = 3;

    public static final CustomPacketPayload.Type<BifrostPayload> TYPE =
            new CustomPacketPayload.Type<>(StormbreakerMod.id("bifrost_travel"));

    public static final StreamCodec<RegistryFriendlyByteBuf, BifrostPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, BifrostPayload::dimension,
            ByteBufCodecs.INT, BifrostPayload::x,
            ByteBufCodecs.INT, BifrostPayload::y,
            ByteBufCodecs.INT, BifrostPayload::z,
            ByteBufCodecs.BOOL, BifrostPayload::autoY,
            BifrostPayload::new);

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
