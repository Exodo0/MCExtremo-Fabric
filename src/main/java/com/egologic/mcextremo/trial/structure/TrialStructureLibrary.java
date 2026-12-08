package com.egologic.mcextremo.trial.structure;

import com.egologic.mcextremo.MCExtremo;
import net.minecraft.block.Block;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.structure.StructurePlacementData;
import net.minecraft.util.BlockRotation;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockBox;
import net.minecraft.util.math.BlockPos;

/** Small vanilla templates, replaceable by data packs or exported structure blocks. */
public final class TrialStructureLibrary {
    private TrialStructureLibrary() {}

    public static void place(ServerWorld world, String name, BlockPos center, BlockRotation rotation, BlockBox bounds) {
        Identifier id = new Identifier(MCExtremo.MOD_ID, "trial/" + name);
        var template = world.getStructureTemplateManager().getTemplate(id)
            .orElseThrow(() -> new IllegalStateException("Falta la estructura del Trial: " + id));
        var size = template.getSize();
        if (size.getX() < 1 || size.getY() < 1 || size.getZ() < 1
            || size.getX() > 16 || size.getY() > 16 || size.getZ() > 16) {
            throw new IllegalStateException("La estructura " + id + " debe medir entre 1 y 16 bloques por eje");
        }
        BlockPos pivot = new BlockPos(size.getX() / 2, 0, size.getZ() / 2);
        BlockPos origin = center.subtract(pivot);
        var placement = new StructurePlacementData().setIgnoreEntities(true).setRotation(rotation)
            .setPosition(pivot).setBoundingBox(bounds);
        if (!template.place(world, origin, origin, placement, world.random, Block.NOTIFY_LISTENERS | Block.SKIP_DROPS)) {
            throw new IllegalStateException("No se pudo colocar la estructura " + id);
        }
    }
}
