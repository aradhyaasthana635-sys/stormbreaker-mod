package com.thor.stormbreaker.client;

import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;

/** Marks render states of players who are flying with a weapon. */
public final class FlightPose {
    public static final RenderStateDataKey<Boolean> FLYING =
            RenderStateDataKey.create(() -> "stormbreaker:flying");

    public static final RenderStateDataKey<Boolean> FAST =
            RenderStateDataKey.create(() -> "stormbreaker:fast");
    public static final RenderStateDataKey<Integer> ANIMATION =
            RenderStateDataKey.create(() -> "stormbreaker:animation");

    private FlightPose() {
    }
}
