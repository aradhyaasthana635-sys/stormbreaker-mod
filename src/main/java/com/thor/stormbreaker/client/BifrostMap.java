package com.thor.stormbreaker.client;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;

import java.util.HashMap;
import java.util.Map;

/** Remembers the colors of terrain you have been near, so the map keeps explored places. */
public final class BifrostMap {
    private static final Map<String, Map<Long, int[]>> SEEN = new HashMap<>();
    private static Object world;

    private BifrostMap() {
    }

    /** Samples the loaded chunks around the player at 2-block detail. */
    public static void scan(Minecraft client, int radius) {
        if (client.level == null || client.player == null) {
            return;
        }
        if (world != client.getConnection()) {
            world = client.getConnection();
            SEEN.clear();
        }
        Level level = client.level;
        Map<Long, int[]> chunks = SEEN.computeIfAbsent(level.dimension().identifier().toString(),
                key -> new HashMap<>());
        int centerX = client.player.getBlockX() >> 4;
        int centerZ = client.player.getBlockZ() >> 4;
        boolean roofed = level.dimension() == Level.NETHER;
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int cx = centerX - radius; cx <= centerX + radius; cx++) {
            for (int cz = centerZ - radius; cz <= centerZ + radius; cz++) {
                if (!level.hasChunk(cx, cz)) {
                    continue;
                }
                int[] colors = new int[64];
                for (int i = 0; i < 64; i++) {
                    int x = (cx << 4) + (i % 8) * 2;
                    int z = (cz << 4) + (i / 8) * 2;
                    int y = roofed ? client.player.getBlockY() + 8
                            : level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z) - 1;
                    pos.set(x, y, z);
                    BlockState state = level.getBlockState(pos);
                    while (state.isAir() && pos.getY() > level.getMinY()) {
                        pos.move(0, -1, 0);
                        state = level.getBlockState(pos);
                    }
                    int color = state.getMapColor(level, pos).col;
                    if (color != 0) {
                        // Hills are lighter and valleys darker.
                        double light = Math.max(0.6, Math.min(1.35, 1.0 + (pos.getY() - 64) / 160.0));
                        int red = (int) Math.min(255, ((color >> 16) & 255) * light);
                        int green = (int) Math.min(255, ((color >> 8) & 255) * light);
                        int blue = (int) Math.min(255, (color & 255) * light);
                        colors[i] = 0xFF000000 | red << 16 | green << 8 | blue;
                    }
                }
                chunks.put(ChunkPos.asLong(cx, cz), colors);
            }
        }
    }

    public static int color(String dimension, int x, int z) {
        Map<Long, int[]> chunks = SEEN.get(dimension);
        if (chunks == null) {
            return 0;
        }
        int[] colors = chunks.get(ChunkPos.asLong(x >> 4, z >> 4));
        return colors == null ? 0 : colors[((z & 15) / 2) * 8 + (x & 15) / 2];
    }
}
