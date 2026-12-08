package com.egologic.mcextremo.mixin;

import com.egologic.mcextremo.trial.combat.TrialWaveActor;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.mob.AbstractSkeletonEntity;
import net.minecraft.entity.projectile.PersistentProjectileEntity;
import net.minecraft.util.math.Vec3d;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AbstractSkeletonEntity.class)
abstract class TrialSkeletonAttackMixin {
    @Inject(method = "shootAt", at = @At("HEAD"), cancellable = true)
    private void mcextremo$prepareShot(LivingEntity target, float strength, CallbackInfo ci) {
        if (((TrialWaveActor) this).mcextremo$queueShot(target, strength)) ci.cancel();
    }

    @Redirect(method = "shootAt", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/entity/projectile/PersistentProjectileEntity;setVelocity(DDDFF)V"))
    private void mcextremo$useMarkedTrajectory(PersistentProjectileEntity arrow, double x, double y, double z,
                                               float speed, float divergence) {
        Vec3d aim = ((TrialWaveActor) this).mcextremo$lockedAim();
        if (aim == null) {
            arrow.setVelocity(x, y, z, speed, divergence);
            return;
        }
        Vec3d offset = aim.subtract(arrow.getPos());
        arrow.setVelocity(offset.x, offset.y + Math.hypot(offset.x, offset.z) * .2, offset.z, speed, divergence);
    }
}
