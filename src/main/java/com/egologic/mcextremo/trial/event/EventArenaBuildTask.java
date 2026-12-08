package com.egologic.mcextremo.trial.event;

import net.minecraft.block.BlockState;
import net.minecraft.util.BlockRotation;
import net.minecraft.util.math.BlockPos;

import java.util.ArrayDeque;
import java.util.Deque;

final class EventArenaBuildTask {
    final BlockPos center;
    final int radius;
    int stage;
    int dx;
    int dz;
    int decorationsTotal;
    int structuresTotal;
    boolean planned;
    final Deque<Placement> decorations = new ArrayDeque<>();
    final Deque<Structure> structures = new ArrayDeque<>();

    record Placement(BlockPos pos, BlockState state) {}
    record Structure(String name, BlockPos center, BlockRotation rotation) {}

    EventArenaBuildTask(BlockPos center, int radius) {
        this.center = center.toImmutable();
        this.radius = radius;
        dx = -radius - 10;
        dz = -radius - 10;
    }
}
