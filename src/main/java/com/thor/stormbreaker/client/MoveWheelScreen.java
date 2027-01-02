package com.thor.stormbreaker.client;

import com.thor.stormbreaker.network.AbilityPayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** A ring of buttons, one for each move. */
public class MoveWheelScreen extends Screen {
    private static final String[] NAMES = {"strike", "ring", "ground_slam", "blast", "release", "hunt",
            "guard", "call", "thunderstorm", "awaken", "shield", "ice", "vortex", "clap", "cataclysm"};
    private static final int[] MOVES = {AbilityPayload.TARGETED_LIGHTNING, AbilityPayload.LIGHTNING_RING,
            AbilityPayload.GROUND_SMASH, AbilityPayload.BLAST, AbilityPayload.RELEASE_BLAST, AbilityPayload.HUNT,
            AbilityPayload.GUARD_TOGGLE, AbilityPayload.CALL, AbilityPayload.THUNDERSTORM, AbilityPayload.AWAKEN,
            AbilityPayload.SHIELD, AbilityPayload.ICE_PRISON, AbilityPayload.VORTEX,
            AbilityPayload.THUNDER_CLAP, AbilityPayload.CATACLYSM};

    public MoveWheelScreen() {
        super(Component.literal("Thor's Moves"));
    }

    @Override
    protected void init() {
        for (int i = 0; i < MOVES.length; i++) {
            int move = MOVES[i];
            double angle = Math.PI * 2.0 * i / MOVES.length - Math.PI / 2.0;
            int x = this.width / 2 + (int) (Math.cos(angle) * 140.0) - 50;
            int y = this.height / 2 + (int) (Math.sin(angle) * 105.0) - 10;
            addRenderableWidget(Button.builder(Component.translatable("key.stormbreaker." + NAMES[i]), button -> {
                onClose();
                ClientPlayNetworking.send(new AbilityPayload(move));
            }).bounds(x, y, 100, 20).build());
        }
        addRenderableWidget(Button.builder(Component.translatable("key.stormbreaker.travel"),
                        button -> minecraft.setScreen(new BifrostScreen()))
                .bounds(this.width / 2 - 50, this.height / 2 - 10, 100, 20).build());
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
