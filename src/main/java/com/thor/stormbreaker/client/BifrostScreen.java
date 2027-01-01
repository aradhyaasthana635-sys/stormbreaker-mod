package com.thor.stormbreaker.client;

import com.thor.stormbreaker.network.AbilityPayload;
import com.thor.stormbreaker.network.BifrostPayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;

import java.util.Arrays;

/** Bifrost menu: type coordinates, or click a place on the map. */
public class BifrostScreen extends Screen {
    private static final String[] DIMENSIONS = {"Overworld", "Nether", "The End", "Asgard"};
    private static final int CELLS = 64;
    private static final int CELL = 2;
    private static final int MAP = CELLS * CELL;
    private static final int[] SCALES = {2, 8, 32, 128};

    private final Button[] dimensionButtons = new Button[4];
    private final int[] colors = new int[CELLS * CELLS];
    private EditBox xBox;
    private EditBox yBox;
    private EditBox zBox;
    private int dimension = -1;
    private int zoom;
    private int centerX;
    private int centerZ;
    private Component error = Component.empty();

    public BifrostScreen() {
        super(Component.literal("Bifrost"));
    }

    private int left() {
        return this.width / 2 - 140;
    }

    private int top() {
        return this.height / 2 - 80;
    }

    private int mapLeft() {
        return left() + 152;
    }

    private int currentDimension() {
        if (minecraft.level.dimension().identifier().getPath().equals("asgard")) {
            return BifrostPayload.ASGARD;
        }
        return minecraft.level.dimension() == Level.NETHER ? BifrostPayload.NETHER
                : minecraft.level.dimension() == Level.END ? BifrostPayload.END : BifrostPayload.OVERWORLD;
    }

    @Override
    protected void init() {
        int left = left();
        int top = top();
        if (dimension < 0) {
            dimension = currentDimension();
            centerX = minecraft.player.getBlockX();
            centerZ = minecraft.player.getBlockZ();
        }
        // Keep what was typed when the window is resized.
        String x = xBox == null ? String.valueOf(centerX) : xBox.getValue();
        String y = yBox == null ? "" : yBox.getValue();
        String z = zBox == null ? String.valueOf(centerZ) : zBox.getValue();

        for (int i = 0; i < 4; i++) {
            int choice = i;
            dimensionButtons[i] = addRenderableWidget(Button.builder(Component.literal(DIMENSIONS[i]), button -> {
                dimension = choice;
                if (choice == BifrostPayload.ASGARD) {
                    // The end of the rainbow bridge.
                    centerX = 0;
                    centerZ = 80;
                    xBox.setValue("0");
                    zBox.setValue("80");
                }
                refresh();
            }).bounds(left, top + i * 19, 140, 18).build());
        }

        xBox = box(left, top + 78, "X", x);
        yBox = box(left + 47, top + 78, "Y auto", y);
        zBox = box(left + 94, top + 78, "Z", z);

        addRenderableWidget(Button.builder(Component.literal("Travel"), button -> travel())
                .bounds(left, top + 102, 140, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Jump where I look"), button -> {
            ClientPlayNetworking.send(new AbilityPayload(AbilityPayload.BIFROST));
            onClose();
        }).bounds(left, top + 124, 140, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Cancel"), button -> onClose())
                .bounds(left, top + 146, 140, 20).build());

        int mapLeft = mapLeft();
        String[] labels = {"+", "-", "<", "^", "v", ">"};
        for (int i = 0; i < labels.length; i++) {
            int action = i;
            addRenderableWidget(Button.builder(Component.literal(labels[i]), button -> move(action))
                    .bounds(mapLeft + i * 22, top + MAP + 4, 20, 20).build());
        }
        refresh();
    }

    private void move(int action) {
        int step = SCALES[zoom] * CELLS / 4;
        switch (action) {
            case 0 -> zoom = Math.max(0, zoom - 1);
            case 1 -> zoom = Math.min(SCALES.length - 1, zoom + 1);
            case 2 -> centerX -= step;
            case 3 -> centerZ -= step;
            case 4 -> centerZ += step;
            default -> centerX += step;
        }
        refresh();
    }

    private EditBox box(int x, int y, String hint, String value) {
        EditBox box = new EditBox(this.font, x, y, 45, 20, Component.literal(hint));
        box.setMaxLength(10);
        box.setHint(Component.literal(hint));
        box.setValue(value);
        return addRenderableWidget(box);
    }

    private void refresh() {
        for (int i = 0; i < 4; i++) {
            // The selected dimension is shown greyed out.
            dimensionButtons[i].active = i != dimension;
        }
        sampleMap();
    }

    /** Colors the map from the terrain this client has loaded. Unloaded ground stays as a grid. */
    private void sampleMap() {
        Arrays.fill(colors, 0);
        if (dimension != currentDimension()) {
            return;
        }
        Level level = minecraft.level;
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        int scale = SCALES[zoom];
        for (int row = 0; row < CELLS; row++) {
            for (int column = 0; column < CELLS; column++) {
                int x = centerX + (column - CELLS / 2) * scale;
                int z = centerZ + (row - CELLS / 2) * scale;
                if (!level.hasChunk(x >> 4, z >> 4)) {
                    continue;
                }
                // The Nether has a roof, so start looking near the player instead.
                int y = dimension == BifrostPayload.NETHER ? minecraft.player.getBlockY() + 8
                        : level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z) - 1;
                pos.set(x, y, z);
                BlockState state = level.getBlockState(pos);
                while (state.isAir() && pos.getY() > level.getMinY()) {
                    pos.move(0, -1, 0);
                    state = level.getBlockState(pos);
                }
                int color = state.getMapColor(level, pos).col;
                if (color != 0) {
                    colors[row * CELLS + column] = 0xFF000000 | color;
                }
            }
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

    private boolean overMap(double mouseX, double mouseY) {
        return mouseX >= mapLeft() && mouseX < mapLeft() + MAP && mouseY >= top() && mouseY < top() + MAP;
    }

    private int worldX(double mouseX) {
        return centerX + ((int) (mouseX - mapLeft()) / CELL - CELLS / 2) * SCALES[zoom];
    }

    private int worldZ(double mouseY) {
        return centerZ + ((int) (mouseY - top()) / CELL - CELLS / 2) * SCALES[zoom];
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (event.button() == 0 && overMap(event.x(), event.y())) {
            ClientPlayNetworking.send(new BifrostPayload(dimension, worldX(event.x()), 0, worldZ(event.y()), true));
            onClose();
            return true;
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        int top = top();
        int mapLeft = mapLeft();
        graphics.fill(mapLeft - 2, top - 2, mapLeft + MAP + 2, top + MAP + 2, 0xFF80D0FF);
        graphics.fill(mapLeft, top, mapLeft + MAP, top + MAP, 0xFF101828);
        for (int line = 0; line < MAP; line += 16) {
            graphics.fill(mapLeft + line, top, mapLeft + line + 1, top + MAP, 0xFF26334A);
            graphics.fill(mapLeft, top + line, mapLeft + MAP, top + line + 1, 0xFF26334A);
        }
        for (int i = 0; i < colors.length; i++) {
            if (colors[i] != 0) {
                int x = mapLeft + (i % CELLS) * CELL;
                int y = top + (i / CELLS) * CELL;
                graphics.fill(x, y, x + CELL, y + CELL, colors[i]);
            }
        }
        // White dot marks the player.
        if (dimension == currentDimension()) {
            int x = mapLeft + MAP / 2 + (minecraft.player.getBlockX() - centerX) * CELL / SCALES[zoom];
            int y = top + MAP / 2 + (minecraft.player.getBlockZ() - centerZ) * CELL / SCALES[zoom];
            if (overMap(x, y)) {
                graphics.fill(x - 2, y - 2, x + 3, y + 3, 0xFFFFFFFF);
            }
        }
        graphics.drawCenteredString(this.font, this.title, this.width / 2, top - 16, 0xFF80D0FF);
        if (overMap(mouseX, mouseY)) {
            graphics.drawCenteredString(this.font,
                    Component.literal("Click: X " + worldX(mouseX) + "  Z " + worldZ(mouseY)),
                    mapLeft + MAP / 2, top + MAP + 28, 0xFFFFFFFF);
        }
        graphics.drawCenteredString(this.font, error, left() + 70, top + 170, 0xFFFF6060);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
