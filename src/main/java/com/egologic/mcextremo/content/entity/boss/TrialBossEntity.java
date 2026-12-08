package com.egologic.mcextremo.content.entity.boss;

import com.egologic.mcextremo.config.ModConfig;
import com.egologic.mcextremo.trial.combat.ColossusCombat;
import com.egologic.mcextremo.trial.visual.TrialMobAppearance;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.entity.mob.ZombieEntity;
import net.minecraft.world.World;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.core.object.PlayState;
import software.bernie.geckolib.util.GeckoLibUtil;

public class TrialBossEntity extends ZombieEntity implements GeoEntity {
    private static final TrackedData<Integer> BOSS_STATE = DataTracker.registerData(TrialBossEntity.class, TrackedDataHandlerRegistry.INTEGER);
    private static final TrackedData<Integer> FORCED_ANIMATION_TICKS = DataTracker.registerData(TrialBossEntity.class, TrackedDataHandlerRegistry.INTEGER);

    private static final TrackedData<Integer> ANIMATION_START = DataTracker.registerData(TrialBossEntity.class, TrackedDataHandlerRegistry.INTEGER);
    private int renderedAnimationStart = -1;

    private final ColossusCombat combat = new ColossusCombat();
    private final AnimatableInstanceCache animationCache = GeckoLibUtil.createInstanceCache(this);

    public TrialBossEntity(EntityType<? extends ZombieEntity> entityType, World world) {
        super(entityType, world);
    }

    @Override
    protected void initDataTracker() {
        super.initDataTracker();
        this.dataTracker.startTracking(BOSS_STATE, TrialBossState.IDLE.ordinal());
        this.dataTracker.startTracking(FORCED_ANIMATION_TICKS, 0);
        this.dataTracker.startTracking(ANIMATION_START, 0);
    }

    @Override
    public void tick() {
        super.tick();
        if (getWorld().isClient()) return;
        int ticks = this.dataTracker.get(FORCED_ANIMATION_TICKS);
        if (ticks > 0) {
            this.dataTracker.set(FORCED_ANIMATION_TICKS, ticks - 1);
            if (ticks == 1 && getBossState() != TrialBossState.DYING) {
                setBossState(hasTarget() ? TrialBossState.CHASING : TrialBossState.IDLE);
            }
        } else if (getBossState() != TrialBossState.DYING && getBossState() != TrialBossState.SPAWNING) {
            setBossState(hasTarget() ? TrialBossState.CHASING : TrialBossState.IDLE);
        }
    }

    @Override
    public void onDeath(DamageSource damageSource) {
        combat.cancel();
        playBossState(TrialBossState.DYING, ModConfig.get().visuals.bossDeathDurationTicks);
        super.onDeath(damageSource);
    }

    @Override
    protected void updatePostDeath() {
        this.deathTime++;
        if (this.deathTime >= ModConfig.get().visuals.bossDeathDurationTicks && !this.getWorld().isClient()) {
            this.getWorld().sendEntityStatus(this, (byte) 60);
            this.remove(RemovalReason.KILLED);
        }
    }

    public ColossusCombat combat() { return combat; }

    public boolean isActionAnimating() {
        TrialBossState state = getBossState();
        return state != TrialBossState.CHASING && state != TrialBossState.IDLE;
    }

    @Override
    public void takeKnockback(double strength, double x, double z) {
        if (!combat.isActive()) super.takeKnockback(strength, x, z);
    }

    @Override
    public boolean tryAttack(Entity target) {
        return !getCommandTags().contains(TrialMobAppearance.BOSS_TAG) && super.tryAttack(target);
    }

    public TrialBossState getBossState() {
        int index = this.dataTracker.get(BOSS_STATE);
        TrialBossState[] values = TrialBossState.values();
        return index >= 0 && index < values.length ? values[index] : TrialBossState.IDLE;
    }

    public void setBossState(TrialBossState state) {
        this.dataTracker.set(BOSS_STATE, state.ordinal());
    }

    public void playBossState(TrialBossState state, int durationTicks) {
        setBossState(state);
        this.dataTracker.set(ANIMATION_START, this.dataTracker.get(ANIMATION_START) + 1);
        this.dataTracker.set(FORCED_ANIMATION_TICKS, Math.max(1, durationTicks));
    }

    private boolean hasTarget() {
        return getTarget() != null && getTarget().isAlive();
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "trial_boss_controller", 4, state -> {
            TrialBossState bossState = getBossState();
            String animation = TrialBossAnimations.fromState(bossState);
            if (bossState == TrialBossState.CHASING) {
                animation = isSprinting() || getVelocity().horizontalLengthSquared() > 0.075 ? TrialBossAnimations.RUN : TrialBossAnimations.WALK;
            } else if (bossState == TrialBossState.IDLE && state.isMoving()) {
                animation = TrialBossAnimations.WALK;
            }
            int animationStart = this.dataTracker.get(ANIMATION_START);
            if (renderedAnimationStart != animationStart) {
                renderedAnimationStart = animationStart;
                state.getController().forceAnimationReset();
            }
            boolean locomotion = bossState == TrialBossState.IDLE || bossState == TrialBossState.CHASING;
            state.getController().setAnimation(locomotion ? RawAnimation.begin().thenLoop(animation)
                : RawAnimation.begin().thenPlayAndHold(animation));
            return PlayState.CONTINUE;
        }));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return animationCache;
    }
}
