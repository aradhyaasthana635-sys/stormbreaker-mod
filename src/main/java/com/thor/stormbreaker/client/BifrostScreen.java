package com.thor.stormbreaker.client;

import com.thor.stormbreaker.network.AbilityPayload;
import com.thor.stormbreaker.network.BifrostPayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/** Bifrost menu: drag and scroll the map, click to pick a place, and save waypoints. */
public class BifrostScreen extends Screen {
    private static final String[] NAMES = {"Overworld", "Nether", "End", "Asgard"};
    private static final String[] IDS = {"minecraft:overworld", "minecraft:the_nether",
            "minecraft:the_end", "stormbreaker:asgard"};
    private static final int CELLS = 80;
    private static final int CELL = 2;
    private static final int MAP = CELLS * CELL;
    private static final int[] SCALES = {1, 2, 4, 8, 16, 32, 64};
    private static final int WAYPOINTS = 4;

    private final Button[] dimensionButtons = new Button[4];
    private EditBox xBox;
    private EditBox yBox;
    private EditBox zBox;
    private int dimension = -1;
    private int zoom = 1;
    private double centerX;
    private double centerZ;
    private double dragged;
    private Component error = Component.empty();

    public BifrostScreen() {
        super(Component.literal("~ The Bifrost ~"));
    }

    private int left() {
        return this.width / 2 - 152;
    }

    private int top() {
        return this.height / 2 - 92;
    }

    private int mapLeft() {
        return left() + 144;
    }

    private int currentDimension() {
        String id = minecraft.level.dimension().identifier().toString();
        for (int i = 0; i < IDS.length; i++) {
            if (IDS[i].equals(id)) {
                return i;
            }
        }
        return BifrostPayload.OVERWORLD;
    }

    private static Path waypointFile() {
        return FabricLoader.getInstance().getConfigDir().resolve("stormbreaker_waypoints.txt");
    }

    /** One waypoint per line: dimension x z. */
    private static List<int[]> waypoints() {
        List<int[]> list = new ArrayList<>();
        try {
            for (String line : Files.readAllLines(waypointFile())) {
                String[] parts = line.trim().split(" ");
                if (parts.length == 3) {
                    list.add(new int[]{Integer.parseInt(parts[0]), Integer.parseInt(parts[1]),
                            Integer.parseInt(parts[2])});
                }
            }
        } catch (IOException | NumberFormatException exception) {
            // No saved waypoints yet.
        }
        return list;
    }

    private void saveWaypoint() {
        try {
            List<int[]> list = waypoints();
            list.add(0, new int[]{dimension, Integer.parseInt(xBox.getValue().trim()),
                    Integer.parseInt(zBox.getValue().trim())});
            List<String> lines = new ArrayList<>();
            for (int[] point : list.subList(0, Math.min(WAYPOINTS, list.size()))) {
                lines.add(point[0] + " " + point[1] + " " + point[2]);
            }
            Files.write(waypointFile(), lines);
            rebuildWidgets();
        } catch (IOException | NumberFormatException exception) {
            error = Component.literal("Could not save");
        }
    }

    @Override
    protected void init() {
        int left = left();
        int top = top();
        BifrostMap.scan(minecraft, 16);
        if (dimension < 0) {
            dimension = currentDimension();
            centerX = minecraft.player.getBlockX();
            centerZ = minecraft.player.getBlockZ();
        }
        String x = xBox == null ? String.valueOf((int) centerX) : xBox.getValue();
        String y = yBox == null ? "" : yBox.getValue();
        String z = zBox == null ? String.valueOf((int) centerZ) : zBox.getValue();

        for (int i = 0; i < 4; i++) {
            int choice = i;
            dimensionButtons[i] = addRenderableWidget(Button.builder(Component.literal(NAMES[i]), button -> {
                dimension = choice;
                if (choice == BifrostPayload.ASGARD) {
                    pick(0, 80);
                    centerX = 0;
                    centerZ = 40;
                }
                updateButtons();
            }).bounds(left + (i % 2) * 70, top + (i / 2) * 19, 68, 18).build());
        }
        updateButtons();

        xBox = box(left, top + 42, "X", x);
        yBox = box(left + 47, top + 42, "Y auto", y);
        zBox = box(left + 94, top + 42, "Z", z);

        addRenderableWidget(Button.builder(Component.literal(">> TRAVEL <<"), button -> travel())
                .bounds(left, top + 64, 138, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Jump where I look"), button -> {
            ClientPlayNetworking.send(new AbilityPayload(AbilityPayload.BIFROST));
            onClose();
        }).bounds(left, top + 86, 138, 18).build());
        addRenderableWidget(Button.builder(Component.literal("Save this place"), button -> saveWaypoint())
                .bounds(left, top + 106, 138, 18).build());

        List<int[]> saved = waypoints();
        for (int i = 0; i < Math.min(WAYPOINTS, saved.size()); i++) {
            int[] point = saved.get(i);
            if (point[0] < 0 || point[0] > 3) {
                continue;
            }
            String label = NAMES[point[0]].charAt(0) + " " + point[1] + ", " + point[2];
            addRenderableWidget(Button.builder(Component.literal(label), button -> {
                dimension = point[0];
                pick(point[1], point[2]);
                centerX = point[1];
                centerZ = point[2];
                updateButtons();
            }).bounds(left, top + 126 + i * 16, 138, 15).build());
        }

        String[] labels = {"+", "-", "Me", "Close"};
        for (int i = 0; i < labels.length; i++) {
            int action = i;
            addRenderableWidget(Button.builder(Component.literal(labels[i]), button -> mapButton(action))
                    .bounds(mapLeft() + i * 41, top + MAP + 4, 38, 18).build());
        }
    }

    private void mapButton(int action) {
        if (action == 0) {
            zoom = Math.max(0, zoom - 1);
        } else if (action == 1) {
            zoom = Math.min(SCALES.length - 1, zoom + 1);
        } else if (action == 2) {
            dimension = currentDimension();
            centerX = minecraft.player.getBlockX();
            centerZ = minecraft.player.getBlockZ();
            updateButtons();
        } else {
            onClose();
        }
    }

    private EditBox box(int x, int y, String hint, String value) {
        EditBox box = new EditBox(this.font, x, y, 44, 18, Component.literal(hint));
        box.setMaxLength(10);
        box.setHint(Component.literal(hint));
        box.setValue(value);
        return addRenderableWidget(box);
    }

    private void pick(int x, int z) {
        xBox.setValue(String.valueOf(x));
        zBox.setValue(String.valueOf(z));
        yBox.setValue("");
    }

    private void updateButtons() {
        for (int i = 0; i < 4; i++) {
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

    private boolean overMap(double mouseX, double mouseY) {
        return mouseX >= mapLeft() && mouseX < mapLeft() + MAP && mouseY >= top() && mouseY < top() + MAP;
    }

    private int worldX(double mouseX) {
        return (int) Math.floor(centerX + (mouseX - mapLeft() - MAP / 2.0) / CELL * SCALES[zoom]);
    }

    private int worldZ(double mouseY) {
        return (int) Math.floor(centerZ + (mouseY - top() - MAP / 2.0) / CELL * SCALES[zoom]);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (event.button() == 0 && overMap(event.x(), event.y())) {
            dragged = 0.0;
            if (doubleClick) {
                pick(worldX(event.x()), worldZ(event.y()));
                travel();
            }
            return true;
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dragX, double dragY) {
        if (overMap(event.x(), event.y())) {
            dragged += Math.abs(dragX) + Math.abs(dragY);
            centerX -= dragX / CELL * SCALES[zoom];
            centerZ -= dragY / CELL * SCALES[zoom];
            return true;
        }
        return super.mouseDragged(event, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        // A click that did not drag selects that spot.
        if (event.button() == 0 && overMap(event.x(), event.y()) && dragged < 3.0) {
            pick(worldX(event.x()), worldZ(event.y()));
        }
        return super.mouseReleased(event);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (overMap(mouseX, mouseY) && scrollY != 0) {
            mapButton(scrollY > 0 ? 0 : 1);
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    private void marker(GuiGraphics graphics, double worldX, double worldZ, int color) {
        int x = mapLeft() + MAP / 2 + (int) ((worldX - centerX) / SCALES[zoom] * CELL);
        int y = top() + MAP / 2 + (int) ((worldZ - centerZ) / SCALES[zoom] * CELL);
        if (overMap(x, y)) {
            graphics.fill(x - 3, y - 3, x + 4, y + 4, 0xFF000000);
            graphics.fill(x - 2, y - 2, x + 3, y + 3, color);
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        int top = top();
        int mapLeft = mapLeft();
        graphics.fill(left() - 8, top - 24, mapLeft + MAP + 8, top + MAP + 40, 0xD0081020);
        // A rainbow stripe across the top of the panel.
        int[] rainbow = {0xFFFF3030, 0xFFFF9A20, 0xFFFFEE30, 0xFF40E060, 0xFF30B0FF, 0xFF5050FF, 0xFFB050FF};
        for (int i = 0; i < rainbow.length; i++) {
            graphics.fill(left() - 8, top - 24 + i, mapLeft + MAP + 8, top - 23 + i, rainbow[i]);
        }
        super.render(graphics, mouseX, mouseY, partialTick);

        graphics.fill(mapLeft - 2, top - 2, mapLeft + MAP + 2, top + MAP + 2, 0xFFE0B840);
        graphics.fill(mapLeft, top, mapLeft + MAP, top + MAP, 0xFF101828);
        int scale = SCALES[zoom];
        for (int row = 0; row < CELLS; row++) {
            for (int column = 0; column < CELLS; column++) {
                int x = (int) Math.floor(centerX) + (column - CELLS / 2) * scale;
                int z = (int) Math.floor(centerZ) + (row - CELLS / 2) * scale;
                int color = BifrostMap.color(IDS[dimension], x, z);
                if (color == 0 && (column % 10 == 0 || row % 10 == 0)) {
                    color = 0xFF26334A;
                }
                if (color != 0) {
                    graphics.fill(mapLeft + column * CELL, top + row * CELL,
                            mapLeft + (column + 1) * CELL, top + (row + 1) * CELL, color);
                }
            }
        }
        for (int[] point : waypoints()) {
            if (point[0] == dimension) {
                marker(graphics, point[1], point[2], 0xFFFFD040);
            }
        }
        if (dimension == currentDimension()) {
            marker(graphics, minecraft.player.getX(), minecraft.player.getZ(), 0xFFFFFFFF);
        }
        try {
            marker(graphics, Integer.parseInt(xBox.getValue().trim()), Integer.parseInt(zBox.getValue().trim()),
                    0xFFFF4040);
        } catch (NumberFormatException exception) {
            // Nothing chosen yet.
        }
        graphics.drawString(this.font, "N", mapLeft + MAP / 2 - 2, top + 3, 0xFFFFFFFF);
        graphics.drawCenteredString(this.font, this.title, this.width / 2, top - 14, 0xFF80D0FF);
        String info = overMap(mouseX, mouseY)
                ? "X " + worldX(mouseX) + "  Z " + worldZ(mouseY)
                : "Drag, scroll, click. Zoom 1:" + scale;
        graphics.drawCenteredString(this.font, Component.literal(info), mapLeft + MAP / 2, top + MAP + 26, 0xFFFFFFFF);
        graphics.drawString(this.font, error, left(), top + MAP + 26, 0xFFFF6060);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
