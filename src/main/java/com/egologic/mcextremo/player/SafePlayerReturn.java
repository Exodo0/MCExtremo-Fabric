package com.egologic.mcextremo.player;

import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.Heightmap;

/** Finds an actual standing surface instead of trusting the world's configured spawn Y. */
public final class SafePlayerReturn {
    private SafePlayerReturn() {}

    public static void teleportToSpawn(ServerPlayerEntity player) {
        ServerWorld world = player.getServer().getOverworld();
        BlockPos feet = findSafeSpawn(world);
        player.setCameraEntity(player);
        player.setInvisible(false);
        player.setInvulnerable(false);
        player.setNoGravity(false);
        player.stopRiding();
        player.teleport(world, feet.getX() + .5, feet.getY(), feet.getZ() + .5, player.getYaw(), 0);
        player.setVelocity(0, 0, 0);
        player.velocityModified = true;
        player.fallDistance = 0;
        player.extinguish();
    }

    public static BlockPos findSafeSpawn(ServerWorld world) {
        BlockPos spawn = world.getSpawnPos();
        for (int radius = 0; radius <= 16; radius++) {
            for (int dx = -radius; dx <= radius; dx++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) != radius) continue;
                    BlockPos column = spawn.add(dx, 0, dz);
                    if (!world.getWorldBorder().contains(column)) continue;
                    world.getChunk(column);
                    if (isSafe(world, column)) return column;
                    BlockPos top = world.getTopPosition(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, column);
                    if (isSafe(world, top)) return top;
                }
            }
        }
        // A void-world spawn has no standing surface. Use a small platform in empty space.
        int startY = Math.max(world.getBottomY() + 4, Math.min(spawn.getY(), world.getTopY() - 4));
        for (int y = startY; y < world.getTopY() - 3; y++) {
            BlockPos feet = new BlockPos(spawn.getX(), y, spawn.getZ());
            boolean empty = true;
            for (BlockPos pos : BlockPos.iterate(feet.add(-1, -1, -1), feet.add(1, 1, 1))) {
                if (!world.getBlockState(pos).isAir()) { empty = false; break; }
            }
            if (!empty) continue;
            for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) {
                world.setBlockState(feet.add(dx, -1, dz), Blocks.OBSIDIAN.getDefaultState(), Block.NOTIFY_ALL);
            }
            return feet;
        }
        throw new IllegalStateException("No hay una posicion segura cerca del spawn del mundo");
    }

    public static boolean isSafe(ServerWorld world, BlockPos feet) {
        if (!world.isInBuildLimit(feet) || !world.isInBuildLimit(feet.up()) || !world.getWorldBorder().contains(feet)) return false;
        var floor = world.getBlockState(feet.down());
        if (!floor.isSideSolidFullSquare(world, feet.down(), Direction.UP) || !floor.getFluidState().isEmpty()) return false;
        if (floor.isOf(Blocks.MAGMA_BLOCK) || floor.isOf(Blocks.CAMPFIRE) || floor.isOf(Blocks.SOUL_CAMPFIRE)
            || floor.isOf(Blocks.CACTUS) || floor.isOf(Blocks.POWDER_SNOW)) return false;
        for (BlockPos pos : new BlockPos[]{feet, feet.up()}) {
            var state = world.getBlockState(pos);
            if (!state.getCollisionShape(world, pos).isEmpty() || !state.getFluidState().isEmpty()
                || state.isIn(BlockTags.FIRE) || state.isOf(Blocks.POWDER_SNOW) || state.isOf(Blocks.SWEET_BERRY_BUSH) || state.isOf(Blocks.WITHER_ROSE)
                || state.isOf(Blocks.NETHER_PORTAL) || state.isOf(Blocks.END_PORTAL) || state.isOf(Blocks.END_GATEWAY)) return false;
        }
        return true;
    }
}
