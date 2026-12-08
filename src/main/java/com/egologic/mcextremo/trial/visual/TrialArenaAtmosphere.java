package com.egologic.mcextremo.trial.visual;

import com.egologic.mcextremo.config.ModConfig;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.BlockPos;

/** Floor inlays and ambient effects shared by the two arena builders. */
public final class TrialArenaAtmosphere {
    private TrialArenaAtmosphere() {}

    public static Block inlay(int x, int z, int radius, boolean event, Block floor) {
        double ring = Math.hypot(x, z);
        double band = radius * (event ? .53 : .69);
        if (Math.abs(ring - band) > .65) return floor;
        int cadence = Math.floorMod(x * 7 + z * 11, 17);
        if (cadence < 2) return event ? Blocks.OCHRE_FROGLIGHT : Blocks.PEARLESCENT_FROGLIGHT;
        return cadence < 8 ? Blocks.CHISELED_POLISHED_BLACKSTONE : Blocks.POLISHED_BLACKSTONE;
    }

    public static void emit(ServerWorld world, BlockPos center, int radius, boolean event) {
        var config = ModConfig.get().visuals;
        if (!config.enableHordeVisualEffects) return;
        int points = Math.min(8, config.maxVisualParticlesPerTick / 4);
        double offset = event ? .62 : .80;
        int step = Math.floorMod(world.getTime() / 40, 4);
        for (int i = 0; i < points; i++) {
            double angle = (i + step * .25) * Math.PI * 2 / points;
            double x = center.getX() + .5 + Math.cos(angle) * radius * offset;
            double z = center.getZ() + .5 + Math.sin(angle) * radius * offset;
            world.spawnParticles(event ? ParticleTypes.ASH : ParticleTypes.REVERSE_PORTAL,
                x, center.getY() + 3.5, z, 3, .85, .6, .85, .015);
            world.spawnParticles(event ? ParticleTypes.SOUL_FIRE_FLAME : ParticleTypes.END_ROD,
                x, center.getY() + 2.5, z, 1, .2, .15, .2, .008);
        }
        if (world.getTime() % 240 == 0) {
            world.playSound(null, center, SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, SoundCategory.AMBIENT,
                event ? .55f : .4f, event ? .55f : .85f);
        }
    }
}
