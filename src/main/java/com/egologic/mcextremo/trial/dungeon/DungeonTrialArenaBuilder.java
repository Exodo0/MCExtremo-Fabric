package com.egologic.mcextremo.trial.dungeon;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

import java.util.ArrayList;
import java.util.List;

/** Plans the modular six-chamber fortress so world writes can be spread across server ticks. */
final class DungeonTrialArenaBuilder {
    static final int ROOM_COUNT = 6;
    static final int ROOM_SPACING = 20;
    static final int ROOM_HALF_SIZE = 8;
    static final int HEIGHT = 7;

    record Placement(BlockPos position, BlockState state) {}

    private static final BlockState[] FLOORS = {
        Blocks.DEEPSLATE_TILES.getDefaultState(),
        Blocks.POLISHED_BLACKSTONE_BRICKS.getDefaultState(),
        Blocks.PURPUR_BLOCK.getDefaultState(),
        Blocks.NETHER_BRICKS.getDefaultState(),
        Blocks.END_STONE_BRICKS.getDefaultState(),
        Blocks.CRYING_OBSIDIAN.getDefaultState()
    };

    private static final BlockState[] ACCENTS = {
        Blocks.CRYING_OBSIDIAN.getDefaultState(),
        Blocks.RED_NETHER_BRICKS.getDefaultState(),
        Blocks.AMETHYST_BLOCK.getDefaultState(),
        Blocks.RED_NETHER_BRICKS.getDefaultState(),
        Blocks.PURPUR_PILLAR.getDefaultState(),
        Blocks.RED_STAINED_GLASS.getDefaultState()
    };

    private static final BlockState[] WALLS = {
        Blocks.DEEPSLATE_BRICKS.getDefaultState(),
        Blocks.POLISHED_BLACKSTONE_BRICKS.getDefaultState(),
        Blocks.POLISHED_BLACKSTONE_BRICKS.getDefaultState(),
        Blocks.BLACKSTONE.getDefaultState(),
        Blocks.POLISHED_BLACKSTONE_BRICKS.getDefaultState(),
        Blocks.POLISHED_BLACKSTONE_BRICKS.getDefaultState()
    };

    List<Placement> plan(BlockPos base) {
        List<Placement> blocks = new ArrayList<>(10_000);
        for (int room = 0; room < ROOM_COUNT; room++) {
            buildRoom(blocks, base, room);
            buildTurrets(blocks, base, room);
            if (room + 1 < ROOM_COUNT) buildCorridor(blocks, base, room);
        }
        buildThrone(blocks, base, ROOM_COUNT - 1);
        return blocks;
    }

    static BlockPos roomCenter(BlockPos base, int room) {
        return base.add(room * ROOM_SPACING, 1, 0);
    }

    static BlockPos gateCenter(BlockPos base, int room) {
        return base.add(room * ROOM_SPACING + ROOM_SPACING / 2, 1, 0);
    }

    static void openGate(ServerWorld world, BlockPos base, int room) {
        // The bars start at the floor (base Y), so clear the whole 0..3 doorway.
        // Using gateCenter directly here left the bottom row in place and trapped players.
        BlockPos gate = base.add(room * ROOM_SPACING + ROOM_SPACING / 2, 0, 0);
        for (int y = 0; y < 4; y++) {
            for (int z = -1; z <= 1; z++) {
                world.setBlockState(gate.add(0, y, z), Blocks.AIR.getDefaultState(), Block.NOTIFY_LISTENERS | Block.SKIP_DROPS);
            }
        }
    }

    private void buildRoom(List<Placement> out, BlockPos base, int room) {
        int offsetX = room * ROOM_SPACING;
        BlockState floor = FLOORS[room];
        BlockState wall = WALLS[room];
        BlockState accent = ACCENTS[room];

        // Clear the chamber volume before adding the roof, walls, and decorations so
        // the arena remains playable even when configured inside an existing terrain feature.
        for (int dx = -ROOM_HALF_SIZE + 1; dx < ROOM_HALF_SIZE; dx++) {
            for (int dz = -ROOM_HALF_SIZE + 1; dz < ROOM_HALF_SIZE; dz++) {
                for (int y = 1; y < HEIGHT; y++) put(out, base.add(offsetX + dx, y, dz), Blocks.AIR.getDefaultState());
            }
        }

        for (int dx = -ROOM_HALF_SIZE; dx <= ROOM_HALF_SIZE; dx++) {
            for (int dz = -ROOM_HALF_SIZE; dz <= ROOM_HALF_SIZE; dz++) {
                BlockState tile = Math.abs(dx) == ROOM_HALF_SIZE || Math.abs(dz) == ROOM_HALF_SIZE
                    ? accent : floor;
                if (dx == 0 && dz == 0) tile = accent;
                if ((Math.abs(dx) == 3 && dz == 0) || (Math.abs(dz) == 3 && dx == 0)) tile = accent;
                put(out, base.add(offsetX + dx, 0, dz), tile);
                put(out, base.add(offsetX + dx, HEIGHT, dz), Blocks.BLACK_STAINED_GLASS.getDefaultState());
            }
        }

        // Thick walls and buttresses create a legible fortress silhouette from inside the rooms.
        for (int y = 1; y < HEIGHT; y++) {
            for (int edge = -ROOM_HALF_SIZE; edge <= ROOM_HALF_SIZE; edge++) {
                putWall(out, base.add(offsetX - ROOM_HALF_SIZE, y, edge), room, true, true, edge);
                putWall(out, base.add(offsetX + ROOM_HALF_SIZE, y, edge), room, true, false, edge);
                putWall(out, base.add(offsetX + edge, y, -ROOM_HALF_SIZE), room, false, true, edge);
                putWall(out, base.add(offsetX + edge, y, ROOM_HALF_SIZE), room, false, false, edge);
            }
        }

        for (int dx : new int[]{-ROOM_HALF_SIZE, ROOM_HALF_SIZE}) {
            for (int dz : new int[]{-ROOM_HALF_SIZE, ROOM_HALF_SIZE}) {
                for (int y = 1; y < HEIGHT + 1; y++) put(out, base.add(offsetX + dx, y, dz), Blocks.CHISELED_POLISHED_BLACKSTONE.getDefaultState());
            }
        }

        // Four lantern pylons and a patterned central seal decorate each chamber.
        for (int dx : new int[]{-5, 5}) {
            for (int dz : new int[]{-5, 5}) {
                for (int y = 1; y <= 3; y++) put(out, base.add(offsetX + dx, y, dz), wall);
                put(out, base.add(offsetX + dx, 4, dz), Blocks.SOUL_LANTERN.getDefaultState());
            }
        }
        for (int dx = -4; dx <= 4; dx++) {
            for (int dz = -4; dz <= 4; dz++) {
                double radius = Math.hypot(dx, dz);
                if (Math.abs(radius - 3.5) < .35) put(out, base.add(offsetX + dx, 0, dz), accent);
                if (radius <= 1.25) put(out, base.add(offsetX + dx, 0, dz), room == 5 ? accent : Blocks.POLISHED_BLACKSTONE.getDefaultState());
            }
        }

    }

    private void putWall(List<Placement> out, BlockPos pos, int room, boolean xWall, boolean negativeSide, int lateral) {
        boolean opening = xWall && Math.abs(lateral) <= 1 && pos.getY() <= 3
            && (negativeSide ? room > 0 : room + 1 < ROOM_COUNT);
        if (opening) return;
        put(out, pos, (pos.getY() == HEIGHT - 1 && (pos.getZ() + room) % 4 == 0) ? ACCENTS[room] : WALLS[room]);
    }

    private void buildCorridor(List<Placement> out, BlockPos base, int room) {
        int startX = room * ROOM_SPACING + ROOM_HALF_SIZE + 1;
        int endX = (room + 1) * ROOM_SPACING - ROOM_HALF_SIZE - 1;
        BlockState floor = FLOORS[room];
        for (int x = startX; x <= endX; x++) {
            for (int z = -3; z <= 3; z++) {
                put(out, base.add(x, 0, z), Math.abs(z) == 3 ? ACCENTS[room] : floor);
                if (Math.abs(z) < 3) {
                    for (int y = 1; y <= 4; y++) put(out, base.add(x, y, z), Blocks.AIR.getDefaultState());
                }
                if (Math.abs(z) == 3) {
                    for (int y = 1; y <= 4; y++) put(out, base.add(x, y, z), WALLS[room]);
                }
            }
            for (int z = -3; z <= 3; z++) {
                put(out, base.add(x, 5, z), (x + z) % 3 == 0 ? ACCENTS[room] : WALLS[room]);
            }
        }

        BlockPos gate = gateCenter(base, room);
        for (int y = 1; y <= 4; y++) {
            for (int z = -1; z <= 1; z++) put(out, gate.add(0, y - 1, z), Blocks.IRON_BARS.getDefaultState());
        }
        for (int z : new int[]{-3, 3}) {
            for (int y = 1; y <= 5; y++) {
                put(out, base.add(gate.getX() - base.getX(), y, z), Blocks.CHISELED_POLISHED_BLACKSTONE.getDefaultState());
            }
        }
    }

    private void buildThrone(List<Placement> out, BlockPos base, int room) {
        int x = room * ROOM_SPACING + 5;
        for (int z = -3; z <= 3; z++) {
            for (int y = 0; y <= 3; y++) {
                if (Math.abs(z) <= 1 || y == 0) put(out, base.add(x, y, z), y == 0 ? Blocks.CRYING_OBSIDIAN.getDefaultState() : Blocks.RED_NETHER_BRICKS.getDefaultState());
            }
        }
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                put(out, base.add(x - 2 + dx, 0, dz), Blocks.POLISHED_BLACKSTONE.getDefaultState());
            }
        }
        for (int y = 1; y <= 3; y++) put(out, base.add(x - 4, y, 0), Blocks.POLISHED_BLACKSTONE.getDefaultState());
        put(out, base.add(x - 4, 4, 0), Blocks.SOUL_LANTERN.getDefaultState());
    }

    private void buildTurrets(List<Placement> out, BlockPos base, int room) {
        int offsetX = room * ROOM_SPACING;
        for (int dx : new int[]{-10, 10}) {
            for (int dz : new int[]{-10, 10}) {
                for (int y = 0; y <= 12; y++) {
                    for (int tx = -1; tx <= 1; tx++) {
                        for (int tz = -1; tz <= 1; tz++) {
                            BlockState state;
                            if (y == 0) state = ACCENTS[room];
                            else if (tx == 0 && tz == 0 && y >= 4 && y <= 9) state = Blocks.RED_STAINED_GLASS.getDefaultState();
                            else if (y == 12 || (y == 11 && Math.abs(tx) + Math.abs(tz) == 2)) state = ACCENTS[room];
                            else state = Blocks.POLISHED_BLACKSTONE_BRICKS.getDefaultState();
                            put(out, base.add(offsetX + dx + tx, y, dz + tz), state);
                        }
                    }
                }
                put(out, base.add(offsetX + dx, 13, dz), Blocks.CRYING_OBSIDIAN.getDefaultState());
                put(out, base.add(offsetX + dx, 14, dz), Blocks.PURPUR_PILLAR.getDefaultState());
            }
        }
    }

    private static void put(List<Placement> out, BlockPos pos, BlockState state) {
        out.add(new Placement(pos.toImmutable(), state));
    }
}
