package com.egologic.mcextremo.trial.combat;

import com.egologic.mcextremo.MCExtremo;
import com.egologic.mcextremo.config.ModConfig;
import com.egologic.mcextremo.trial.combat.TrialWaveActor.Action;
import com.egologic.mcextremo.trial.visual.TrialMobAppearance;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.MovementType;
import net.minecraft.entity.mob.AbstractSkeletonEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.mob.SpiderEntity;
import net.minecraft.entity.mob.ZombieEntity;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.Vec3d;

/** Extends the existing attacks of Trial mobs so equipment and innate effects still apply. */
public final class TrialWaveCombat {
    private Action action = Action.NONE;
    private LivingEntity target;
    private Vec3d aim;
    private Vec3d facing;
    private float shotStrength;
    private long startedAt;
    private int attacks;
    private boolean resolving;

    public static boolean supports(MobEntity mob) {
        if (!(mob.getWorld() instanceof ServerWorld)) return false;
        var tags = mob.getCommandTags();
        return !tags.contains(TrialMobAppearance.BOSS_TAG)
            && (tags.contains(TrialMobAppearance.REVIVE_TRIAL_TAG) || tags.contains(TrialMobAppearance.EVENT_TRIAL_TAG))
            && (mob instanceof ZombieEntity || mob instanceof AbstractSkeletonEntity || mob instanceof SpiderEntity);
    }

    public long arrive(MobEntity mob) {
        action = Action.ARRIVAL;
        startedAt = mob.getWorld().getTime();
        return cue();
    }

    public long begin(MobEntity mob, LivingEntity target, boolean shot, float strength) {
        if (resolving || action != Action.NONE || !valid(mob, target)) return 0;
        boolean alternate = mob.getCommandTags().contains(TrialMobAppearance.ELITE_TAG) && ++attacks % 2 == 0;
        action = shot ? alternate ? Action.SIDESTEP : Action.AIM
            : mob instanceof SpiderEntity ? Action.BITE : alternate ? Action.LUNGE : Action.SWING;
        this.target = target;
        shotStrength = strength;
        aim = new Vec3d(target.getX(), target.getBodyY(1.0 / 3.0), target.getZ());
        Vec3d delta = aim.subtract(mob.getPos());
        facing = new Vec3d(delta.x, 0, delta.z).normalize();
        startedAt = mob.getWorld().getTime();
        if (alternate && ModConfig.get().visuals.enableHordeVisualEffects) {
            mob.getWorld().playSound(null, mob.getBlockPos(), SoundEvents.BLOCK_CHAIN_PLACE, SoundCategory.HOSTILE, .65f, .72f);
        }
        return cue();
    }

    public boolean resolving() { return resolving; }

    public Vec3d lockedAim() { return resolving ? aim : null; }

    public void tick(MobEntity mob) {
        if (action == Action.NONE) return;
        if (!mob.isAlive() || (target != null && !valid(mob, target))) {
            clear();
            return;
        }
        long elapsed = mob.getWorld().getTime() - startedAt;
        if (elapsed >= action.duration()) {
            clear();
            return;
        }
        if (action == Action.ARRIVAL) return;

        mob.getNavigation().stop();
        mob.setVelocity(0, mob.getVelocity().y, 0);
        if (elapsed < action.windup) {
            mob.getLookControl().lookAt(aim.x, aim.y, aim.z, 30, 30);
            if (action == Action.SIDESTEP && elapsed == 7) {
                Vec3d side = new Vec3d(-facing.z, 0, facing.x).multiply(attacks % 4 == 0 ? 1 : -1);
                step(mob, side);
            }
        } else if (elapsed == action.windup) {
            if (action == Action.LUNGE) step(mob, facing.multiply(.7));
            resolve(mob);
        }
    }

    private void resolve(MobEntity mob) {
        resolving = true;
        try {
            if ((action == Action.AIM || action == Action.SIDESTEP) && mob instanceof AbstractSkeletonEntity archer) {
                if (mob.squaredDistanceTo(target) <= 24 * 24 && mob.canSee(target)) archer.shootAt(target, shotStrength);
            } else if (mob.canSee(target) && mob.squaredDistanceTo(target) <= (mob instanceof SpiderEntity ? 6.25 : 5.29)) {
                Vec3d delta = target.getPos().subtract(mob.getPos());
                if (new Vec3d(delta.x, 0, delta.z).normalize().dotProduct(facing) > .15) mob.tryAttack(target);
            }
            if (mob.getCommandTags().contains(TrialMobAppearance.ELITE_TAG) && ModConfig.get().visuals.enableHordeVisualEffects
                && mob.getWorld() instanceof ServerWorld world) {
                Vec3d pos = mob.getPos().add(facing.multiply(.7));
                world.spawnParticles(ParticleTypes.ELECTRIC_SPARK, pos.x, pos.y + .95, pos.z, 3, .16, .16, .16, .02);
            }
        } finally {
            resolving = false;
        }
    }

    private static void step(MobEntity mob, Vec3d displacement) {
        var world = mob.getWorld();
        if (world.isSpaceEmpty(mob, mob.getBoundingBox().offset(displacement))
            && !world.isSpaceEmpty(mob, mob.getBoundingBox().offset(displacement).offset(0, -.4, 0))) {
            mob.move(MovementType.SELF, displacement);
        }
    }

    private static boolean valid(MobEntity mob, Entity target) {
        if (!(target instanceof ServerPlayerEntity player) || !player.isAlive() || player.isSpectator() || player.isCreative()
            || player.getWorld() != mob.getWorld() || mob.squaredDistanceTo(player) > 32 * 32) return false;
        MCExtremo mod = MCExtremo.getInstance();
        if (mod == null || !mod.isServerSessionReady(player.getServer())) return false;
        return mob.getCommandTags().contains(TrialMobAppearance.EVENT_TRIAL_TAG)
            ? mod.getEventTrialManager().isParticipant(player.getUuid())
            : mod.getReviveTrialManager().isInTrial(player.getUuid());
    }

    public boolean isActive() { return action != Action.NONE; }

    public void clear() {
        action = Action.NONE;
        target = null;
        aim = null;
        facing = null;
    }

    private long cue() { return (startedAt << 3) | action.ordinal(); }
}
