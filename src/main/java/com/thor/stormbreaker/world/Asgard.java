package com.thor.stormbreaker.world;

import com.thor.stormbreaker.StormbreakerMod;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/** The floating realm. The palace and rainbow bridge are built on the first visit. */
public final class Asgard {
    public static final ResourceKey<Level> KEY =
            ResourceKey.create(Registries.DIMENSION, StormbreakerMod.id("asgard"));

    private Asgard() {
    }

    public static void buildIfMissing(ServerLevel level) {
        // The gold block at the heart of the palace marks it as already built.
        if (!level.getBlockState(new BlockPos(0, 100, 0)).is(Blocks.GOLD_BLOCK)) {
            buildPalace(level);
        }
        // A second marker under the first, so older worlds get the new districts too.
        if (!level.getBlockState(new BlockPos(0, 99, 0)).is(Blocks.EMERALD_BLOCK)) {
            AsgardDistricts.build(level);
            set(level, 0, 99, 0, Blocks.EMERALD_BLOCK);
        }
    }

    private static void buildPalace(ServerLevel level) {
        // Floating island.
        for (int x = -30; x <= 30; x++) {
            for (int z = -30; z <= 30; z++) {
                double r = Math.sqrt(x * x + z * z);
                if (r > 30.0) {
                    continue;
                }
                for (int y = 100 - (int) ((30.0 - r) / 3.0) - 1; y < 100; y++) {
                    set(level, x, y, z, Blocks.STONE);
                }
                set(level, x, 100, z, r < 20.0 ? Blocks.SMOOTH_QUARTZ : Blocks.GRASS_BLOCK);
            }
        }
        // Palace hall with a doorway facing the bridge.
        for (int x = -12; x <= 12; x++) {
            for (int z = -12; z <= 12; z++) {
                boolean wall = Math.abs(x) == 12 || Math.abs(z) == 12;
                for (int y = 101; y <= 109; y++) {
                    if (wall && !(z == 12 && Math.abs(x) <= 2 && y <= 105)) {
                        set(level, x, y, z, y % 4 == 0 ? Blocks.GOLD_BLOCK : Blocks.QUARTZ_BRICKS);
                    }
                }
                set(level, x, 110, z, Blocks.CUT_COPPER);
            }
        }
        // Golden towers, tallest in the middle.
        for (int[] tower : new int[][]{{0, -6, 34}, {-12, -12, 20}, {12, -12, 20}, {-12, 12, 16}, {12, 12, 16}}) {
            for (int y = 101; y <= 110 + tower[2]; y++) {
                int width = y > 106 + tower[2] ? 0 : 1;
                for (int x = -width; x <= width; x++) {
                    for (int z = -width; z <= width; z++) {
                        set(level, tower[0] + x, y, tower[1] + z, Blocks.GOLD_BLOCK);
                    }
                }
            }
        }
        // Throne and lamps.
        for (int y = 101; y <= 104; y++) {
            set(level, 0, y, -10, Blocks.GOLD_BLOCK);
        }
        set(level, 0, 101, -9, Blocks.GOLD_BLOCK);
        for (int x = -8; x <= 8; x += 8) {
            for (int z = -8; z <= 8; z += 8) {
                set(level, x, 109, z, Blocks.SEA_LANTERN);
            }
        }
        // Rainbow bridge.
        Block[] rainbow = {Blocks.RED_STAINED_GLASS, Blocks.ORANGE_STAINED_GLASS, Blocks.YELLOW_STAINED_GLASS,
                Blocks.LIME_STAINED_GLASS, Blocks.LIGHT_BLUE_STAINED_GLASS, Blocks.BLUE_STAINED_GLASS,
                Blocks.PURPLE_STAINED_GLASS};
        for (int z = 31; z <= 90; z++) {
            for (int x = -3; x <= 3; x++) {
                set(level, x, 100, z, rainbow[x + 3]);
            }
        }
        set(level, 0, 100, 0, Blocks.GOLD_BLOCK);
    }

    static void set(ServerLevel level, int x, int y, int z, Block block) {
        level.setBlock(new BlockPos(x, y, z), block.defaultBlockState(), Block.UPDATE_CLIENTS);
    }
}
