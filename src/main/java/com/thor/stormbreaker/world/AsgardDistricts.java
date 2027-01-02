package com.thor.stormbreaker.world;

import com.thor.stormbreaker.StormbreakerMod;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.storage.loot.LootTable;

import static com.thor.stormbreaker.world.Asgard.set;

/** The village island to the west and the treasure vault island to the east. */
final class AsgardDistricts {
    private static final ResourceKey<LootTable> VAULT =
            ResourceKey.create(Registries.LOOT_TABLE, StormbreakerMod.id("chests/asgard_vault"));

    private AsgardDistricts() {
    }

    static void build(ServerLevel level) {
        island(level, -60);
        island(level, 60);
        for (int x = 21; x <= 42; x++) {
            for (int z = -2; z <= 2; z++) {
                set(level, x, 100, z, Blocks.SMOOTH_QUARTZ);
                set(level, -x, 100, z, Blocks.SMOOTH_QUARTZ);
            }
        }
        for (int[] house : new int[][]{{-68, -10}, {-54, -12}, {-68, 8}, {-54, 10}}) {
            room(level, house[0], house[1], Blocks.OAK_PLANKS, Blocks.DARK_OAK_PLANKS);
            for (int i = 0; i < 2; i++) {
                Mob villager = EntityType.VILLAGER.create(level, EntitySpawnReason.STRUCTURE);
                if (villager != null) {
                    villager.snapTo(house[0] + 0.5 + i, 101.0, house[1] + 0.5);
                    villager.setPersistenceRequired();
                    level.addFreshEntity(villager);
                }
            }
        }
        for (int[] vault : new int[][]{{58, -12}, {70, 0}, {58, 12}}) {
            room(level, vault[0], vault[1], Blocks.QUARTZ_BRICKS, Blocks.GOLD_BLOCK);
            for (int i = -1; i <= 1; i += 2) {
                BlockPos pos = new BlockPos(vault[0] + i * 2, 101, vault[1] - 2);
                level.setBlock(pos, Blocks.CHEST.defaultBlockState(), Block.UPDATE_ALL);
                if (level.getBlockEntity(pos) instanceof RandomizableContainerBlockEntity chest) {
                    chest.setLootTable(VAULT);
                }
            }
        }
    }

    private static void island(ServerLevel level, int centerX) {
        for (int x = -20; x <= 20; x++) {
            for (int z = -20; z <= 20; z++) {
                double r = Math.sqrt(x * x + z * z);
                if (r > 20.0) {
                    continue;
                }
                for (int y = 99 - (int) ((20.0 - r) / 3.0); y < 100; y++) {
                    set(level, centerX + x, y, z, Blocks.STONE);
                }
                set(level, centerX + x, 100, z, Blocks.GRASS_BLOCK);
                // A rim wall keeps villagers from walking off, with a gap for the bridge.
                if (r > 19.0 && Math.abs(z) > 3) {
                    set(level, centerX + x, 101, z, Blocks.QUARTZ_BRICKS);
                    set(level, centerX + x, 102, z, Blocks.QUARTZ_SLAB);
                }
            }
        }
    }

    /** A 7 by 7 room with a doorway and a lamp. */
    private static void room(ServerLevel level, int x0, int z0, Block wall, Block roof) {
        for (int x = -3; x <= 3; x++) {
            for (int z = -3; z <= 3; z++) {
                set(level, x0 + x, 105, z0 + z, roof);
                boolean edge = Math.abs(x) == 3 || Math.abs(z) == 3;
                for (int y = 101; y <= 104; y++) {
                    if (edge && !(z == 3 && x == 0 && y <= 102)) {
                        set(level, x0 + x, y, z0 + z, wall);
                    }
                }
            }
        }
        set(level, x0, 105, z0, Blocks.SEA_LANTERN);
    }
}
