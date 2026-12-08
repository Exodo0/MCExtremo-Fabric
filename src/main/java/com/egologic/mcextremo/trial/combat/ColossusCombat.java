package com.egologic.mcextremo.trial.combat;

import com.egologic.mcextremo.config.ModConfig;
import com.egologic.mcextremo.content.entity.boss.TrialBossEntity;
import com.egologic.mcextremo.content.entity.boss.TrialBossState;
import com.egologic.mcextremo.trial.TrialArenaSafety;
import net.minecraft.entity.MovementType;
import net.minecraft.particle.DustParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;
import org.joml.Vector3f;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/** The same locked shape drives the ground warning and the server hit test. */
public final class ColossusCombat {
    private static final DustParticleEffect WARNING = new DustParticleEffect(new Vector3f(1, .53f, .17f), 1.25f);
    private static final DustParticleEffect IMMINENT = new DustParticleEffect(new Vector3f(1, .19f, .27f), 1.45f);

    public enum Attack {
        SWEEP(12, 4, 16, 4.5, 1.05, 5, TrialBossState.SWEEP),
        SWEEP_RETURN(8, 4, 16, 4.5, 1.05, 5, TrialBossState.SWEEP_RETURN),
        CHARGE(16, 5, 18, 10, 1.65, 6, TrialBossState.CHARGE),
        RIFT(20, 1, 24, 5.5, 0, 6, TrialBossState.RIFT),
        FIRE(18, 1, 18, 12, .42, 4, TrialBossState.FIRE),
        FANGS(18, 1, 18, 10, 1.15, 4, TrialBossState.FANGS);

        final int warning;
        final int impact;
        final int recovery;
        final double range;
        final double width;
        final float damage;
        final TrialBossState state;

        Attack(int warning, int impact, int recovery, double range, double width, float damage, TrialBossState state) {
            this.warning = warning;
            this.impact = impact;
            this.recovery = recovery;
            this.range = range;
            this.width = width;
            this.damage = damage;
            this.state = state;
        }
    }

    private Attack attack;
    private Attack followUp;
    private Vec3d origin;
    private Vec3d direction;
    private double range;
    private int elapsed;
    private int nextAttack;
    private final Set<UUID> hit = new HashSet<>();

    public boolean isActive() { return attack != null; }

    public void cancel() {
        attack = null;
        followUp = null;
        hit.clear();
    }

    public void interrupt(TrialBossEntity boss) {
        if (!isActive()) return;
        cancel();
        if (boss.isAlive()) boss.setBossState(TrialBossState.CHASING);
    }

    public boolean begin(TrialBossEntity boss, ServerPlayerEntity target, Attack move, Attack after, BlockPos center, int radius) {
        if (isActive() || boss.isActionAnimating() || !validTarget(boss, target, center, radius)) return false;
        var world = (ServerWorld) boss.getWorld();
        attack = move;
        followUp = after;
        elapsed = 0;
        hit.clear();
        origin = boss.getPos();
        Vec3d delta = target.getPos().subtract(origin);
        direction = new Vec3d(delta.x, 0, delta.z).normalize();
        if (direction.lengthSquared() < .01) {
            Vec3d facing = boss.getRotationVec(1);
            direction = new Vec3d(facing.x, 0, facing.z).normalize();
        }
        range = move == Attack.CHARGE ? chargeRange(world, boss, center, radius) : move.range;
        if (move == Attack.CHARGE && range < 1) {
            attack = Attack.FANGS;
            move = attack;
            range = attack.range;
        }
        boss.setYaw((float) Math.toDegrees(Math.atan2(-direction.x, direction.z)));
        boss.setBodyYaw(boss.getYaw());
        boss.playBossState(move.state, move.warning + move.impact + move.recovery);
        stopHorizontal(boss);
        world.playSound(null, boss.getBlockPos(), SoundEvents.BLOCK_NOTE_BLOCK_BASS.value(), SoundCategory.HOSTILE, 1.4f, .62f);
        return true;
    }

    public void tick(TrialBossEntity boss, List<ServerPlayerEntity> players, BlockPos center, int radius, boolean phaseTwo, boolean group) {
        if (!(boss.getWorld() instanceof ServerWorld world) || !boss.isAlive()) {
            cancel();
            return;
        }
        ServerPlayerEntity target = boss.getTarget() instanceof ServerPlayerEntity candidate && players.contains(candidate)
            && validTarget(boss, candidate, center, radius) ? candidate : players.stream()
            .filter(p -> validTarget(boss, p, center, radius))
            .min(java.util.Comparator.comparingDouble(boss::squaredDistanceTo)).orElse(null);
        if (target == null || TrialArenaSafety.outside(boss, center, radius)) {
            interrupt(boss);
            return;
        }
        if (attack == null) {
            if (boss.isActionAnimating() || ++nextAttack < (phaseTwo ? 23 : 34)) return;
            double distance = boss.squaredDistanceTo(target);
            if (distance > 16 * 16) return;
            Attack move = distance < 4.5 * 4.5 ? (boss.getRandom().nextBoolean() ? Attack.SWEEP : Attack.RIFT) : Attack.CHARGE;
            Attack after = phaseTwo && move == Attack.SWEEP ? Attack.SWEEP_RETURN
                : group && phaseTwo && move == Attack.CHARGE ? Attack.RIFT : null;
            if (begin(boss, target, move, after, center, radius)) nextAttack = 0;
            return;
        }

        stopHorizontal(boss);
        if (elapsed < attack.warning) {
            boss.setYaw((float) Math.toDegrees(Math.atan2(-direction.x, direction.z)));
            boss.setBodyYaw(boss.getYaw());
            if (elapsed % 4 == 0) renderWarning(world, center, radius);
        } else if (elapsed < attack.warning + attack.impact) {
            if (elapsed == attack.warning) {
                world.playSound(null, boss.getBlockPos(), SoundEvents.ENTITY_RAVAGER_ATTACK, SoundCategory.HOSTILE, 1, .68f);
                spawnImpact(world);
            }
            if (attack == Attack.CHARGE) {
                boss.move(MovementType.SELF, direction.multiply(range / attack.impact));
            }
            for (ServerPlayerEntity player : players) {
                if (hit.contains(player.getUuid()) || !validTarget(boss, player, center, radius)) continue;
                if (Math.abs(player.getY() - origin.y) > 2.5 || !contains(player.getPos())) continue;
                if (attack == Attack.CHARGE && boss.squaredDistanceTo(player) > 9) continue;
                if (blocked(world, boss, player)) continue;
                hit.add(player.getUuid());
                float damage = attack.damage + (phaseTwo ? 1 : 0);
                if (player.damage(world.getDamageSources().mobAttack(boss), damage) && attack == Attack.FIRE) {
                    player.setOnFireFor(2);
                }
            }
        }
        int recovery = followUp == Attack.SWEEP_RETURN ? 0 : attack.recovery;
        if (++elapsed >= attack.warning + attack.impact + recovery) {
            Attack next = followUp;
            cancel();
            boss.setBossState(TrialBossState.CHASING);
            if (next != null) begin(boss, target, next, null, center, radius);
        }
    }

    private void spawnImpact(ServerWorld world) {
        var particle = switch (attack) {
            case FIRE -> ParticleTypes.SOUL_FIRE_FLAME;
            case FANGS -> ParticleTypes.SCULK_SOUL;
            case SWEEP, SWEEP_RETURN -> ParticleTypes.SWEEP_ATTACK;
            case CHARGE, RIFT -> ParticleTypes.REVERSE_PORTAL;
        };
        int points = Math.min(16, ModConfig.get().visuals.maxVisualParticlesPerTick);
        for (int i = 0; i < points; i++) {
            Vec3d pos;
            if (attack == Attack.RIFT || isSweep()) {
                double fraction = (i + .5) / points;
                double angle = attack == Attack.RIFT ? fraction * Math.PI * 2 : (2 * fraction - 1) * attack.width;
                pos = origin.add(direction.rotateY((float) angle).multiply(range * .86));
            } else {
                pos = origin.add(direction.multiply(range * (i + .5) / points));
            }
            world.spawnParticles(particle, pos.x, pos.y + .45, pos.z, 1, .03, .03, .03, .015);
        }
    }

    private boolean isSweep() { return attack == Attack.SWEEP || attack == Attack.SWEEP_RETURN; }

    private boolean contains(Vec3d pos) {
        Vec3d local = pos.subtract(origin);
        double ahead = local.dotProduct(direction);
        double side = Math.abs(local.x * direction.z - local.z * direction.x);
        return switch (attack) {
            case RIFT -> Math.hypot(local.x, local.z) <= range;
            case SWEEP, SWEEP_RETURN -> ahead >= 0 && Math.atan2(side, ahead) <= attack.width && Math.hypot(local.x, local.z) <= range;
            case CHARGE, FANGS -> ahead >= 0 && ahead <= range && side <= attack.width;
            case FIRE -> ahead >= 0 && ahead <= range && side <= ahead * attack.width;
        };
    }

    private void renderWarning(ServerWorld world, BlockPos center, int radius) {
        int budget = Math.min(28, ModConfig.get().visuals.maxVisualParticlesPerTick);
        DustParticleEffect color = elapsed + 7 >= attack.warning ? IMMINENT : WARNING;
        int samples = attack == Attack.RIFT ? budget : Math.max(3, budget / 3);
        Vec3d side = new Vec3d(-direction.z, 0, direction.x);
        for (int i = 0; i < samples; i++) {
            double progress = i / (double) (samples - 1);
            if (attack == Attack.RIFT || isSweep()) {
                double angle = attack == Attack.RIFT ? progress * Math.PI * 2 : (progress * 2 - 1) * attack.width;
                Vec3d point = origin.add(direction.multiply(Math.cos(angle) * range)).add(side.multiply(Math.sin(angle) * range));
                paint(world, center, radius, point, color);
                if (isSweep()) {
                    Vec3d spoke = origin.add(direction.multiply(Math.cos(attack.width) * range * progress));
                    paint(world, center, radius, spoke.add(side.multiply(Math.sin(attack.width) * range * progress)), color);
                    paint(world, center, radius, spoke.subtract(side.multiply(Math.sin(attack.width) * range * progress)), color);
                }
            } else {
                double length = range * progress;
                double width = attack == Attack.FIRE ? attack.width * length : attack.width;
                Vec3d point = origin.add(direction.multiply(length));
                paint(world, center, radius, point, color);
                paint(world, center, radius, point.add(side.multiply(width)), color);
                paint(world, center, radius, point.subtract(side.multiply(width)), color);
            }
        }
    }

    private static void paint(ServerWorld world, BlockPos center, int radius, Vec3d pos, DustParticleEffect color) {
        if (!inside(pos, center, radius)) return;
        BlockPos.Mutable floor = BlockPos.ofFloored(pos.x, Math.min(center.getY() + 10, pos.y + 2), pos.z).mutableCopy();
        while (floor.getY() >= center.getY() + 1) {
            var shape = world.getBlockState(floor).getCollisionShape(world, floor);
            if (!shape.isEmpty()) {
                world.spawnParticles(color, pos.x, floor.getY() + shape.getMax(net.minecraft.util.math.Direction.Axis.Y) + .08,
                    pos.z, 1, 0, 0, 0, 0);
                return;
            }
            floor.move(0, -1, 0);
        }
    }

    private double chargeRange(ServerWorld world, TrialBossEntity boss, BlockPos center, int radius) {
        double distance = 0;
        for (double step = .5; step <= Attack.CHARGE.range; step += .5) {
            Vec3d offset = direction.multiply(step);
            if (!inside(origin.add(offset), center, radius - 1) || !world.isSpaceEmpty(boss, boss.getBoundingBox().offset(offset))) break;
            distance = step;
        }
        return distance;
    }

    private static boolean inside(Vec3d pos, BlockPos center, int radius) {
        return Math.hypot(pos.x - center.getX() - .5, pos.z - center.getZ() - .5) < radius - 1;
    }

    private static boolean blocked(ServerWorld world, TrialBossEntity boss, ServerPlayerEntity target) {
        return world.raycast(new RaycastContext(boss.getEyePos(), target.getBoundingBox().getCenter(),
            RaycastContext.ShapeType.COLLIDER, RaycastContext.FluidHandling.NONE, boss)).getType()
            != net.minecraft.util.hit.HitResult.Type.MISS;
    }

    private static boolean validTarget(TrialBossEntity boss, ServerPlayerEntity player, BlockPos center, int radius) {
        return player != null && player.getWorld() == boss.getWorld() && player.isAlive() && !player.isSpectator()
            && !player.isCreative() && !TrialArenaSafety.outside(player, center, radius);
    }

    private static void stopHorizontal(TrialBossEntity boss) {
        boss.getNavigation().stop();
        boss.setVelocity(0, boss.getVelocity().y, 0);
    }
}
