package com.egologic.mcextremo.content.entity.trial;

import net.minecraft.entity.EntityType;
import net.minecraft.entity.mob.CaveSpiderEntity;
import net.minecraft.world.World;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.core.object.PlayState;
import software.bernie.geckolib.util.GeckoLibUtil;

/** Retains vanilla movement, targeting and venom rules, with the Trial visual rig. */
public final class TrialVenomWeaverEntity extends CaveSpiderEntity implements GeoEntity {
    private long lastCue;
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    public TrialVenomWeaverEntity(EntityType<? extends CaveSpiderEntity> type, World world) {
        super(type, world);
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "locomotion", 4, state -> {
            var actor = (com.egologic.mcextremo.trial.combat.TrialWaveActor) (Object) this;
            long cue = actor.mcextremo$cue();
            boolean bite = com.egologic.mcextremo.trial.combat.TrialWaveActor.Action.decode(cue)
                == com.egologic.mcextremo.trial.combat.TrialWaveActor.Action.BITE && getWorld().getTime() - (cue >>> 3) < 16;
            if (cue != lastCue) {
                lastCue = cue;
                state.getController().forceAnimationReset();
            }
            String animation = isDead() ? "death" : bite ? "attack" : state.isMoving() ? "walk" : "idle";
            var clip = RawAnimation.begin();
            String id = "animation.trial_guardian_spider." + animation;
            state.getController().setAnimation(isDead() || bite ? clip.thenPlayAndHold(id) : clip.thenLoop(id));
            return PlayState.CONTINUE;
        }));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() { return cache; }
}
