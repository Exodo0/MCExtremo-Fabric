package com.egologic.mcextremo.trial.revive;

import com.egologic.mcextremo.trial.visual.TrialArenaAtmosphere;
import net.minecraft.block.Blocks;
import net.minecraft.block.Block;
import net.minecraft.util.BlockRotation;
import net.minecraft.util.math.BlockBox;
import com.egologic.mcextremo.trial.structure.TrialStructureLibrary;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

class ReviveTrialArenaBuilder {
    void generateIsland(ServerWorld world, BlockPos center, int radius) {
        clearIsland(world, center, radius);
        for (int dx = -radius - 3; dx <= radius + 3; dx++) {
            for (int dz = -radius - 3; dz <= radius + 3; dz++) {
                double distance = Math.sqrt(dx * dx + dz * dz);
                // The entire combat disc and perimeter stand on continuous solid ground.
                if (distance > radius + 3) continue;

                int thickness = Math.max(4, (int) Math.round(10 - distance / 5.0));
                for (int dy = 0; dy < thickness; dy++) {
                    world.setBlockState(center.add(dx, -dy, dz), Blocks.END_STONE.getDefaultState(), Block.NOTIFY_LISTENERS | Block.SKIP_DROPS);
                }
                Block floor = distance > radius - 4 ? Blocks.POLISHED_DEEPSLATE
                        : Math.abs(distance - 20) < .6 ? Blocks.CRYING_OBSIDIAN
                        : Math.floorMod(dx * 17 + dz * 31, 13) == 0 ? Blocks.CRACKED_DEEPSLATE_TILES
                        : Blocks.DEEPSLATE_TILES;
                world.setBlockState(center.add(dx, 1, dz), TrialArenaAtmosphere.inlay(dx, dz, radius, false, floor)
                    .getDefaultState(), Block.NOTIFY_LISTENERS | Block.SKIP_DROPS);
                world.setBlockState(center.add(dx, -3, dz), Blocks.BEDROCK.getDefaultState(), Block.NOTIFY_LISTENERS | Block.SKIP_DROPS);
            }
        }

        world.setBlockState(center.down(4), Blocks.BEDROCK.getDefaultState(), Block.NOTIFY_LISTENERS | Block.SKIP_DROPS);
        buildOuterRim(world, center, radius);
        buildResonancePylons(world, center, radius);
        buildCombatPillars(world, center);
        buildCrackLines(world, center);
        buildCrossroads(world, center, radius);
        buildCentralAltar(world, center);
        buildAltarRunes(world, center);
        buildSafetyLedges(world, center, radius);
        buildBarrierWall(world, center, radius);
        buildRimLanterns(world, center, radius);
    }

    private void buildRimLanterns(ServerWorld world, BlockPos center, int radius) {
        int flags = Block.NOTIFY_LISTENERS | Block.SKIP_DROPS;
        for (int i = 0; i < 12; i++) {
            double angle = (i + .5) * Math.PI / 6;
            BlockPos pos = center.add((int) Math.round(Math.cos(angle) * (radius - 4)), 4,
                (int) Math.round(Math.sin(angle) * (radius - 4)));
            world.setBlockState(pos, Blocks.CHISELED_DEEPSLATE.getDefaultState(), flags);
            world.setBlockState(pos.up(), Blocks.PEARLESCENT_FROGLIGHT.getDefaultState(), flags);
            world.setBlockState(pos.up(2), Blocks.POLISHED_DEEPSLATE_SLAB.getDefaultState(), flags);
        }
    }

    private void buildOuterRim(ServerWorld world, BlockPos center, int radius) {
        int inner = Math.max(8, radius - 8);
        int outer = Math.max(inner + 1, radius - 2);
        for (int dx = -outer; dx <= outer; dx++) {
            for (int dz = -outer; dz <= outer; dz++) {
                double distance = Math.sqrt(dx * dx + dz * dz);
                if (distance < inner || distance > outer) continue;
                if (Math.abs(dx) <= 3 || Math.abs(dz) <= 3) continue;

                BlockPos base = center.add(dx, 2, dz);
                world.setBlockState(base, Blocks.POLISHED_DEEPSLATE.getDefaultState(), Block.NOTIFY_LISTENERS | Block.SKIP_DROPS);
                world.setBlockState(base.up(), Blocks.POLISHED_DEEPSLATE.getDefaultState(), Block.NOTIFY_LISTENERS | Block.SKIP_DROPS);
                if (Math.floorMod(dx * 13 + dz * 7, 5) == 0) {
                    world.setBlockState(base.up(2), Blocks.OBSIDIAN.getDefaultState(), Block.NOTIFY_LISTENERS | Block.SKIP_DROPS);
                }
            }
        }
    }

    private void buildResonancePylons(ServerWorld world, BlockPos center, int radius) {
        int ring = Math.max(22, radius - 12);
        BlockBox bounds = BlockBox.create(center.add(-radius, -10, -radius), center.add(radius, 28, radius));
        for (int i = 0; i < 4; i++) {
            double angle = Math.PI / 4 + i * Math.PI / 2;
            BlockPos anchor = center.add((int) Math.round(Math.cos(angle) * ring), 2,
                (int) Math.round(Math.sin(angle) * ring));
            TrialStructureLibrary.place(world, "resonance_pylon", anchor, BlockRotation.NONE, bounds);
        }
    }

    private void buildCombatPillars(ServerWorld world, BlockPos center) {
        for (int i = 0; i < 8; i++) {
            double angle = Math.PI * 2.0 * i / 8.0;
            int x = (int) Math.round(Math.cos(angle) * 14.0);
            int z = (int) Math.round(Math.sin(angle) * 14.0);
            BlockPos base = center.add(x, 2, z);
            for (int y = 0; y <= 2; y++) {
                world.setBlockState(base.up(y), Blocks.OBSIDIAN.getDefaultState(), Block.NOTIFY_LISTENERS | Block.SKIP_DROPS);
            }
            world.setBlockState(base.up(3), Blocks.CRYING_OBSIDIAN.getDefaultState(), Block.NOTIFY_LISTENERS | Block.SKIP_DROPS);
            world.setBlockState(base.up(4), Blocks.END_ROD.getDefaultState(), Block.NOTIFY_LISTENERS | Block.SKIP_DROPS);

            int tangentX = (int) Math.round(-Math.sin(angle));
            int tangentZ = (int) Math.round(Math.cos(angle));
            if (tangentX == 0 && tangentZ == 0) tangentZ = 1;
            world.setBlockState(base.add(tangentX, 0, tangentZ), Blocks.POLISHED_DEEPSLATE.getDefaultState(), Block.NOTIFY_LISTENERS | Block.SKIP_DROPS);
            world.setBlockState(base.add(-tangentX, 0, -tangentZ), Blocks.POLISHED_DEEPSLATE.getDefaultState(), Block.NOTIFY_LISTENERS | Block.SKIP_DROPS);
        }
    }

    private void buildCrackLines(ServerWorld world, BlockPos center) {
        for (int line = 0; line < 6; line++) {
            double angle = Math.toRadians(line * 30.0);
            for (int distance = 8; distance <= 20; distance++) {
                int x = (int) Math.round(Math.cos(angle) * distance);
                int z = (int) Math.round(Math.sin(angle) * distance);
                BlockPos pos = center.add(x, 1, z);
                world.setBlockState(pos, Blocks.CRYING_OBSIDIAN.getDefaultState(), Block.NOTIFY_LISTENERS | Block.SKIP_DROPS);
                if (distance % 4 == 0) {
                    world.setBlockState(pos, Blocks.PEARLESCENT_FROGLIGHT.getDefaultState(), Block.NOTIFY_LISTENERS | Block.SKIP_DROPS);
                }
            }
        }
    }

    private void buildCrossroads(ServerWorld world, BlockPos center, int radius) {
        int[][] dirs = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
        for (int[] dir : dirs) {
            for (int distance = 8; distance <= radius - 3; distance++) {
                for (int width = -1; width <= 1; width++) {
                    int x = dir[0] * distance + (dir[1] == 0 ? 0 : width);
                    int z = dir[1] * distance + (dir[0] == 0 ? 0 : width);
                    BlockPos pos = center.add(x, 2, z);
                    world.setBlockState(pos, Blocks.POLISHED_DEEPSLATE.getDefaultState(), Block.NOTIFY_LISTENERS | Block.SKIP_DROPS);
                    if (Math.abs(width) == 1 && distance % 3 == 0) {
                        world.setBlockState(pos.up(), Blocks.PURPUR_SLAB.getDefaultState(), Block.NOTIFY_LISTENERS | Block.SKIP_DROPS);
                    }
                }
            }
        }
    }

    private void buildCentralAltar(ServerWorld world, BlockPos center) {
        for (int dx = -7; dx <= 7; dx++) {
            for (int dz = -7; dz <= 7; dz++) {
                double distance = Math.sqrt(dx * dx + dz * dz);
                if (distance <= 7.2) {
                    boolean border = distance >= 5.8;
                    boolean accent = Math.floorMod(dx + dz, 4) < 2;
                    world.setBlockState(center.add(dx, 2, dz),
                        (border && accent ? Blocks.CRYING_OBSIDIAN : Blocks.DEEPSLATE_TILES).getDefaultState(), Block.NOTIFY_LISTENERS | Block.SKIP_DROPS);
                }
                if (distance <= 4.2) {
                    world.setBlockState(center.add(dx, 3, dz), Blocks.PURPUR_PILLAR.getDefaultState(), Block.NOTIFY_LISTENERS | Block.SKIP_DROPS);
                }
                if (distance <= 2.2) {
                    world.setBlockState(center.add(dx, 4, dz), Blocks.OBSIDIAN.getDefaultState(), Block.NOTIFY_LISTENERS | Block.SKIP_DROPS);
                }
            }
        }

        int[][] corners = {{3, 3}, {-3, 3}, {3, -3}, {-3, -3}};
        for (int[] corner : corners) {
            for (int y = 3; y <= 5; y++) {
                world.setBlockState(center.add(corner[0], y, corner[1]), Blocks.OBSIDIAN.getDefaultState(), Block.NOTIFY_LISTENERS | Block.SKIP_DROPS);
            }
            world.setBlockState(center.add(corner[0], 6, corner[1]), Blocks.CRYING_OBSIDIAN.getDefaultState(), Block.NOTIFY_LISTENERS | Block.SKIP_DROPS);
        }

        for (int y = 5; y <= 7; y++) {
            world.setBlockState(center.add(0, y, 0), Blocks.CRYING_OBSIDIAN.getDefaultState(), Block.NOTIFY_LISTENERS | Block.SKIP_DROPS);
        }
        world.setBlockState(center.add(0, 8, 0), Blocks.END_ROD.getDefaultState(), Block.NOTIFY_LISTENERS | Block.SKIP_DROPS);

        buildAltarStairs(world, center, 1, 0);
        buildAltarStairs(world, center, -1, 0);
        buildAltarStairs(world, center, 0, 1);
        buildAltarStairs(world, center, 0, -1);
    }

    private void buildAltarStairs(ServerWorld world, BlockPos center, int dirX, int dirZ) {
        for (int width = -1; width <= 1; width++) {
            int xOuter = dirX * 7 + (dirZ == 0 ? 0 : width);
            int zOuter = dirZ * 7 + (dirX == 0 ? 0 : width);
            int xInner = dirX * 5 + (dirZ == 0 ? 0 : width);
            int zInner = dirZ * 5 + (dirX == 0 ? 0 : width);
            world.setBlockState(center.add(xOuter, 2, zOuter), Blocks.PURPUR_SLAB.getDefaultState(), Block.NOTIFY_LISTENERS | Block.SKIP_DROPS);
            world.setBlockState(center.add(xInner, 3, zInner), Blocks.DEEPSLATE_TILES.getDefaultState(), Block.NOTIFY_LISTENERS | Block.SKIP_DROPS);
        }
    }

    private void buildAltarRunes(ServerWorld world, BlockPos center) {
        for (int i = 0; i < 12; i++) {
            double angle = Math.PI * 2.0 * i / 12.0;
            BlockPos pos = center.add((int) Math.round(Math.cos(angle) * 5.0), 2,
                (int) Math.round(Math.sin(angle) * 5.0));
            world.setBlockState(pos, Blocks.CRYING_OBSIDIAN.getDefaultState(), Block.NOTIFY_LISTENERS | Block.SKIP_DROPS);
            if (i % 2 == 0) {
                world.setBlockState(pos.up(), Blocks.END_ROD.getDefaultState(), Block.NOTIFY_LISTENERS | Block.SKIP_DROPS);
            }
        }
    }

    private void buildSafetyLedges(ServerWorld world, BlockPos center, int radius) {
        int ledgeRadius = Math.max(8, radius - 5);
        int[][] dirs = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
        for (int[] dir : dirs) {
            BlockPos ledge = center.add(dir[0] * ledgeRadius, 2, dir[1] * ledgeRadius);
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    world.setBlockState(ledge.add(dx, 0, dz), Blocks.POLISHED_DEEPSLATE.getDefaultState(), Block.NOTIFY_LISTENERS | Block.SKIP_DROPS);
                }
            }
        }
    }

    private void buildBarrierWall(ServerWorld world, BlockPos center, int radius) {
        int barrierRadius = radius + 1;
        for (int dx = -barrierRadius; dx <= barrierRadius; dx++) {
            for (int dz = -barrierRadius; dz <= barrierRadius; dz++) {
                double distance = Math.sqrt(dx * dx + dz * dz);
                if (Math.abs(distance - barrierRadius) > 0.7) continue;
                for (int dy = 2; dy <= 20; dy++) {
                    Block wall = dy >= 2 && dy <= 4 ? (dy == 4 ? Blocks.CRYING_OBSIDIAN : Blocks.DEEPSLATE_BRICKS) : Blocks.BARRIER;
                    world.setBlockState(center.add(dx, dy, dz), wall.getDefaultState(), Block.NOTIFY_LISTENERS | Block.SKIP_DROPS);
                }
            }
        }
    }

    void clearIsland(ServerWorld world, BlockPos center, int radius) {
        int clear = radius + 16;
        for (int dx = -clear; dx <= clear; dx++) {
            for (int dz = -clear; dz <= clear; dz++) {
                if (dx * dx + dz * dz > clear * clear) continue;
                for (int dy = -10; dy <= 24; dy++) {
                    world.setBlockState(center.add(dx, dy, dz), Blocks.AIR.getDefaultState(), Block.NOTIFY_LISTENERS | Block.SKIP_DROPS);
                }
            }
        }
    }
}
