package com.thor.stormbreaker.client;

import com.thor.stormbreaker.network.AbilityPayload;
import com.thor.stormbreaker.network.BifrostPayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.Level;

/** Menu for choosing a dimension and coordinates. */
public class BifrostScreen extends Screen {
    private static final String[] DIMENSIONS = {"Overworld", "Nether", "The End"};

    private final Button[] dimensionButtons = new Button[3];
    private EditBox xBox;
    private EditBox yBox;
    private EditBox zBox;
    private int dimension = -1;
    private Component error = Component.empty();

    public BifrostScreen() {
        super(Component.literal("Bifrost"));
    }

    @Override
    protected void init() {
        int left = this.width / 2 - 100;
        int top = this.height / 2 - 70;
        // Keep what was typed when the window is resized.
        String x = xBox == null ? String.valueOf(minecraft.player.getBlockX()) : xBox.getValue();
        String y = yBox == null ? "" : yBox.getValue();
        String z = zBox == null ? String.valueOf(minecraft.player.getBlockZ()) : zBox.getValue();
        if (dimension < 0) {
            dimension = minecraft.level.dimension() == Level.NETHER ? BifrostPayload.NETHER
                    : minecraft.level.dimension() == Level.END ? BifrostPayload.END : BifrostPayload.OVERWORLD;
        }

        for (int i = 0; i < 3; i++) {
            int choice = i;
            dimensionButtons[i] = addRenderableWidget(Button.builder(Component.literal(DIMENSIONS[i]), button -> {
                dimension = choice;
                updateButtons();
            }).bounds(left + i * 68, top, 64, 20).build());
        }
        updateButtons();

        xBox = box(left, top + 44, "X", x);
        yBox = box(left + 68, top + 44, "Y (auto)", y);
        zBox = box(left + 136, top + 44, "Z", z);

        addRenderableWidget(Button.builder(Component.literal("Travel"), button -> travel())
                .bounds(left, top + 74, 200, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Jump where I'm looking"), button -> {
            ClientPlayNetworking.send(new AbilityPayload(AbilityPayload.BIFROST));
            onClose();
        }).bounds(left, top + 98, 200, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Cancel"), button -> onClose())
                .bounds(left, top + 122, 200, 20).build());
    }

    private EditBox box(int x, int y, String hint, String value) {
        EditBox box = new EditBox(this.font, x, y, 64, 20, Component.literal(hint));
        box.setMaxLength(10);
        box.setHint(Component.literal(hint));
        box.setValue(value);
        return addRenderableWidget(box);
    }

    private void updateButtons() {
        for (int i = 0; i < 3; i++) {
            // The selected dimension is shown greyed out.
            dimensionButtons[i].active = i != dimension;
        }
    }

    private void travel() {
        try {
            int x = Integer.parseInt(xBox.getValue().trim());
            int z = Integer.parseInt(zBox.getValue().trim());
            String height = yBox.getValue().trim();
            int y = height.isEmpty() ? 0 : Integer.parseInt(height);
            ClientPlayNetworking.send(new BifrostPayload(dimension, x, y, z, height.isEmpty()));
            onClose();
        } catch (NumberFormatException exception) {
            error = Component.literal("Type whole numbers only");
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        int top = this.height / 2 - 70;
        graphics.drawCenteredString(this.font, this.title, this.width / 2, top - 18, 0xFF80D0FF);
        graphics.drawCenteredString(this.font, Component.literal("X        Y        Z"),
                this.width / 2, top + 30, 0xFFFFFFFF);
        graphics.drawCenteredString(this.font, error, this.width / 2, top + 148, 0xFFFF6060);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
