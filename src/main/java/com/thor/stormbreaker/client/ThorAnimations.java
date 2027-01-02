package com.thor.stormbreaker.client;

import com.thor.stormbreaker.network.AnimationPayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

import java.util.HashMap;
import java.util.Map;

/** Remembers which players are in the middle of an animation. */
public final class ThorAnimations {
    private record Playing(int animation, long until) {
    }

    private static final Map<Integer, Playing> ACTIVE = new HashMap<>();

    private ThorAnimations() {
    }

    public static void register() {
        ClientPlayNetworking.registerGlobalReceiver(AnimationPayload.TYPE, (payload, context) ->
                ACTIVE.put(payload.entityId(),
                        new Playing(payload.animation(), System.currentTimeMillis() + payload.ticks() * 50L)));
    }

    /** Returns 0 when nothing is playing. */
    public static int current(int entityId) {
        Playing playing = ACTIVE.get(entityId);
        return playing != null && playing.until() > System.currentTimeMillis() ? playing.animation() : 0;
    }
}
