package com.egologic.mcextremo.mixin;

import com.egologic.mcextremo.trial.combat.TrialWaveActor;
import com.egologic.mcextremo.trial.combat.TrialWaveCombat;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.util.math.Vec3d;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(MobEntity.class)
abstract class TrialMobCombatMixin implements TrialWaveActor {
    @Unique private static final TrackedData<Long> MCEXTREMO_CUE = DataTracker.registerData(MobEntity.class, TrackedDataHandlerRegistry.LONG);
    @Unique private TrialWaveCombat mcextremo$combat;

    @Inject(method = "initDataTracker", at = @At("TAIL"))
    private void mcextremo$trackCue(CallbackInfo ci) {
        mcextremo$mob().getDataTracker().startTracking(MCEXTREMO_CUE, 0L);
    }

    @Inject(method = "tryAttack", at = @At("HEAD"), cancellable = true)
    private void mcextremo$prepareMelee(Entity target, CallbackInfoReturnable<Boolean> ci) {
        MobEntity mob = mcextremo$mob();
        if (mcextremo$combat != null && mcextremo$combat.resolving()) return;
        if (!TrialWaveCombat.supports(mob)) return;
        if (target instanceof LivingEntity living) mcextremo$prepare(living, false, 0);
        ci.setReturnValue(false);
    }

    @Inject(method = "tick", at = @At("TAIL"))
    private void mcextremo$resolveAttack(CallbackInfo ci) {
        if (mcextremo$combat == null || !mcextremo$combat.isActive()) return;
        mcextremo$combat.tick(mcextremo$mob());
        if (!mcextremo$combat.isActive()) mcextremo$mob().getDataTracker().set(MCEXTREMO_CUE, IDLE_CUE);
    }

    @Override
    public boolean mcextremo$queueShot(LivingEntity target, float strength) {
        if (mcextremo$combat != null && mcextremo$combat.resolving()) return false;
        if (!TrialWaveCombat.supports(mcextremo$mob())) return false;
        mcextremo$prepare(target, true, strength);
        return true;
    }

    @Override
    public void mcextremo$arrive() {
        if (!TrialWaveCombat.supports(mcextremo$mob())) return;
        mcextremo$mob().getDataTracker().set(MCEXTREMO_CUE, mcextremo$combat().arrive(mcextremo$mob()));
    }

    @Override
    public void mcextremo$cancelAction() {
        if (mcextremo$combat == null) return;
        mcextremo$combat.clear();
        mcextremo$mob().getDataTracker().set(MCEXTREMO_CUE, IDLE_CUE);
    }

    @Override
    public long mcextremo$cue() { return mcextremo$mob().getDataTracker().get(MCEXTREMO_CUE); }

    @Override
    public Vec3d mcextremo$lockedAim() {
        return mcextremo$combat == null ? null : mcextremo$combat.lockedAim();
    }

    @Unique private void mcextremo$prepare(LivingEntity target, boolean shot, float strength) {
        long cue = mcextremo$combat().begin(mcextremo$mob(), target, shot, strength);
        if (cue != 0) mcextremo$mob().getDataTracker().set(MCEXTREMO_CUE, cue);
    }

    @Unique private MobEntity mcextremo$mob() { return (MobEntity) (Object) this; }

    @Unique private TrialWaveCombat mcextremo$combat() {
        if (mcextremo$combat == null) mcextremo$combat = new TrialWaveCombat();
        return mcextremo$combat;
    }
}
