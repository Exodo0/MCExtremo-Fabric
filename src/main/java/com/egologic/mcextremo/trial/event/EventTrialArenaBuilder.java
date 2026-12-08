package com.egologic.mcextremo.trial.event;

import com.egologic.mcextremo.trial.structure.TrialStructureLibrary;
import com.egologic.mcextremo.trial.visual.TrialArenaAtmosphere;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.BlockRotation;
import net.minecraft.util.math.BlockBox;
import net.minecraft.util.math.BlockPos;

/** A radial amphitheatre: clear routes, low cover, four entrances and an open boss floor. */
final class EventTrialArenaBuilder {
    private static final int FLAGS = Block.NOTIFY_LISTENERS | Block.SKIP_DROPS;
    private static final long TICK_BUDGET_NS = 4_000_000L;

    boolean processArenaBuild(ServerWorld world, EventArenaBuildTask task, int columnBudget) {
        if (task == null) return true;
        long deadline = System.nanoTime() + TICK_BUDGET_NS;
        int columns = 0;
        // A column has at most 39 writes. Always finish it, then yield on the main server thread.
        while (columns++ < Math.min(96, columnBudget) && task.stage < 2) {
            int limit = task.stage == 0 ? task.radius + 10 : task.radius + 4;
            if (task.stage == 0) clearColumn(world, task.center, limit, task.dx, task.dz);
            else buildFloor(world, task.center, task.radius, task.dx, task.dz);
            if (advance(task, limit)) {
                task.stage++;
                task.dx = -task.radius - 4;
                task.dz = -task.radius - 4;
            }
            if (System.nanoTime() >= deadline) return false;
        }
        if (task.stage < 2) return false;
        if (!task.planned) planDecorations(task);
        int placed = 0;
        while (!task.decorations.isEmpty() && placed++ < 1024) {
            var block = task.decorations.removeFirst();
            set(world, block.pos(), block.state());
            if (System.nanoTime() >= deadline) return false;
        }
        if (!task.decorations.isEmpty()) return false;
        task.stage = 3;
        // Templates are small (<=16 per axis); one module per tick bounds neighbour reconciliation.
        if (!task.structures.isEmpty()) {
            var structure = task.structures.removeFirst();
            TrialStructureLibrary.place(world, structure.name(), structure.center(), structure.rotation(),
                BlockBox.create(task.center.add(-task.radius, -10, -task.radius), task.center.add(task.radius, 28, task.radius)));
            return false;
        }
        task.stage = 4;
        return true;
    }

    private boolean advance(EventArenaBuildTask task, int limit) {
        if (++task.dz <= limit) return false;
        task.dz = -limit;
        return ++task.dx > limit;
    }

    void updateGenerationBar(EventTrial event) {
        var task = event.arenaBuild;
        if (task == null) return;
        float progress;
        String label;
        if (task.stage < 2) {
            int limit = task.stage == 0 ? task.radius + 10 : task.radius + 4;
            int side = limit * 2 + 1;
            float fraction = Math.min(1, ((task.dx + limit) * side + task.dz + limit) / (float) (side * side));
            progress = task.stage == 0 ? fraction * .6f : .6f + fraction * .25f;
            label = task.stage == 0 ? "Preparando terreno" : "Trazando anfiteatro";
        } else if (task.stage == 2) {
            progress = .85f + (task.planned ? .1f * (1 - task.decorations.size() / (float) Math.max(1, task.decorationsTotal)) : 0);
            label = "Levantando las gradas";
        } else {
            progress = .95f + .05f * (1 - task.structures.size() / (float) Math.max(1, task.structuresTotal));
            label = "Activando los portales";
        }
        event.bossBar.setPercent(Math.max(0, Math.min(1, progress)));
        event.bossBar.setName(Text.literal("§dEvent Trial §8/ §f" + label + " §8/ §b" + Math.round(progress * 100) + "%"));
    }

    private void clearColumn(ServerWorld world, BlockPos center, int radius, int x, int z) {
        if (x * x + z * z > radius * radius) return;
        for (int y = -10; y <= 28; y++) set(world, center.add(x, y, z), Blocks.AIR.getDefaultState());
    }

    void clearArena(ServerWorld world, BlockPos center, int radius) {
        int limit = radius + 10;
        for (int x = -limit; x <= limit; x++) {
            for (int z = -limit; z <= limit; z++) clearColumn(world, center, limit, x, z);
        }
    }

    private void buildFloor(ServerWorld world, BlockPos center, int radius, int x, int z) {
        double distance = Math.sqrt(x * x + z * z);
        if (distance > radius + 4) return;
        int thickness = Math.max(3, (int) (9 - distance / radius * 6));
        for (int y = 0; y < thickness; y++) set(world, center.add(x, -y, z), Blocks.END_STONE.getDefaultState());
        boolean road = Math.abs(x) <= 3 || Math.abs(z) <= 3;
        boolean ring = Math.abs(distance - radius * .48) < 2 || Math.abs(distance - radius * .78) < 2;
        boolean seam = Math.abs(distance - radius * .48) < .7 || Math.abs(distance - radius * .78) < .7;
        Block floor = distance < 14 ? Blocks.POLISHED_DEEPSLATE
            : road ? (Math.abs(x) == 3 || Math.abs(z) == 3 ? Blocks.CHISELED_DEEPSLATE : Blocks.POLISHED_DEEPSLATE)
            : seam ? Blocks.CRYING_OBSIDIAN : ring ? Blocks.DEEPSLATE_TILES
            : Math.floorMod(x * 17 + z * 31, 13) == 0 ? Blocks.CRACKED_DEEPSLATE_BRICKS : Blocks.DEEPSLATE_BRICKS;
        if (distance < 13 && distance > 11 || distance > radius - 2) floor = Blocks.OBSIDIAN;
        if ((road || ring) && Math.floorMod(x, 12) == 0 && Math.floorMod(z, 12) == 0) floor = Blocks.SEA_LANTERN;
        set(world, center.add(x, 1, z),
            (road ? floor : TrialArenaAtmosphere.inlay(x, z, radius, true, floor)).getDefaultState());
        set(world, center.add(x, -3, z), Blocks.BEDROCK.getDefaultState());
    }

    private void planDecorations(EventArenaBuildTask task) {
        int radius = task.radius;
        // Three shallow spectator tiers; cardinal aisles stay at combat-floor elevation.
        for (int x = -radius; x <= radius; x++) {
            for (int z = -radius; z <= radius; z++) {
                double d = Math.sqrt(x * x + z * z);
                if (d > radius || d < radius - 8 || Math.abs(x) <= 4 || Math.abs(z) <= 4) continue;
                int tier = Math.min(3, 1 + (int) ((d - (radius - 8)) / 3));
                for (int y = 2; y <= tier + 1; y++) queue(task, x, y, z, Blocks.POLISHED_BLACKSTONE_BRICKS);
                if (d > radius - 1.5) {
                    queue(task, x, tier + 2, z, Blocks.OBSIDIAN);
                    if (Math.floorMod(x * 7 + z * 11, 11) == 0) queue(task, x, tier + 3, z, Blocks.AMETHYST_BLOCK);
                }
            }
        }
        // A sealed boundary separate from the visible wall, so it never seals the circulation lanes.
        int barrier = radius + 3;
        for (int x = -barrier; x <= barrier; x++) {
            for (int z = -barrier; z <= barrier; z++) {
                if (Math.abs(Math.sqrt(x * x + z * z) - barrier) > .8) continue;
                for (int y = 2; y <= 24; y++) queue(task, x, y, z,
                    y >= 2 && y <= 4 ? (y == 4 ? Blocks.CRYING_OBSIDIAN : Blocks.DEEPSLATE_BRICKS) : Blocks.BARRIER);
            }
        }
        for (int i = 0; i < 4; i++) {
            double angle = i * Math.PI / 2;
            int d = radius - 6;
            structure(task, "processional_gate", (int) Math.round(Math.sin(angle) * d), (int) Math.round(Math.cos(angle) * d), BlockRotation.values()[i]);
        }
        for (int i = 0; i < 8; i++) {
            double angle = (i + .5) * Math.PI / 4;
            int d = (int) (radius * .65);
            structure(task, "resonance_pylon", (int) Math.round(Math.cos(angle) * d), (int) Math.round(Math.sin(angle) * d), BlockRotation.NONE);
            int cover = (int) (radius * .36);
            structure(task, "broken_barricade", (int) Math.round(Math.cos(angle) * cover), (int) Math.round(Math.sin(angle) * cover), i % 2 == 0 ? BlockRotation.NONE : BlockRotation.CLOCKWISE_90);
        }
        for (int i = 0; i < 12; i++) {
            double angle = (i + .5) * Math.PI / 6;
            int x = (int) Math.round(Math.cos(angle) * (radius - 2));
            int z = (int) Math.round(Math.sin(angle) * (radius - 2));
            queue(task, x, 5, z, Blocks.CHISELED_POLISHED_BLACKSTONE);
            queue(task, x, 6, z, Blocks.POLISHED_BASALT);
            queue(task, x, 7, z, Blocks.OCHRE_FROGLIGHT);
            queue(task, x, 8, z, Blocks.POLISHED_BLACKSTONE_BRICK_SLAB);
        }
        task.planned = true;
        task.decorationsTotal = task.decorations.size();
        task.structuresTotal = task.structures.size();
    }

    private void structure(EventArenaBuildTask task, String name, int x, int z, BlockRotation rotation) {
        task.structures.add(new EventArenaBuildTask.Structure(name, task.center.add(x, 2, z), rotation));
    }

    private void queue(EventArenaBuildTask task, int x, int y, int z, Block block) {
        task.decorations.add(new EventArenaBuildTask.Placement(task.center.add(x, y, z), block.getDefaultState()));
    }

    private void set(ServerWorld world, BlockPos pos, BlockState state) {
        if (!world.getBlockState(pos).equals(state)) world.setBlockState(pos, state, FLAGS);
    }
}
