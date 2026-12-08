package com.egologic.mcextremo.client.mixin;

import com.egologic.mcextremo.trial.combat.TrialWaveActor;
import com.egologic.mcextremo.trial.combat.TrialWaveActor.Action;
import net.minecraft.client.model.ModelTransform;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.LivingEntityRenderer;
import net.minecraft.client.render.entity.model.BipedEntityModel;
import net.minecraft.client.render.entity.model.EntityModel;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.Arm;
import net.minecraft.util.math.MathHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntityRenderer.class)
abstract class TrialMobPoseMixin {
    @Shadow protected EntityModel<?> model;
    @Unique private ModelTransform mcextremo$body;
    @Unique private ModelTransform mcextremo$right;
    @Unique private ModelTransform mcextremo$left;

    @Inject(method = "render(Lnet/minecraft/entity/LivingEntity;FFLnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;I)V", at = @At("RETURN"))
    private void mcextremo$restorePose(LivingEntity entity, float yaw, float tickDelta, MatrixStack matrices,
                                       VertexConsumerProvider vertices, int light, CallbackInfo ci) {
        if (mcextremo$body == null || !(model instanceof BipedEntityModel<?> biped)) return;
        biped.body.setTransform(mcextremo$body);
        biped.rightArm.setTransform(mcextremo$right);
        biped.leftArm.setTransform(mcextremo$left);
        mcextremo$body = mcextremo$right = mcextremo$left = null;
    }

    @Inject(method = "render(Lnet/minecraft/entity/LivingEntity;FFLnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;I)V",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/client/render/entity/model/EntityModel;setAngles(Lnet/minecraft/entity/Entity;FFFFF)V", shift = At.Shift.AFTER))
    private void mcextremo$pose(LivingEntity entity, float yaw, float tickDelta, MatrixStack matrices,
                                VertexConsumerProvider vertices, int light, CallbackInfo ci) {
        if (!(model instanceof BipedEntityModel<?> biped) || !(entity instanceof TrialWaveActor actor)) return;
        long cue = actor.mcextremo$cue();
        if (cue == 0 || !entity.isAlive()) return;
        Action action = Action.decode(cue);
        float elapsed = entity.getWorld().getTime() - (cue >>> 3) + tickDelta;
        if (action != Action.NONE && (elapsed < 0 || elapsed >= action.duration())) return;
        mcextremo$body = biped.body.getTransform();
        mcextremo$right = biped.rightArm.getTransform();
        mcextremo$left = biped.leftArm.getTransform();

        boolean right = entity.getMainArm() == Arm.RIGHT;
        var main = right ? biped.rightArm : biped.leftArm;
        var off = right ? biped.leftArm : biped.rightArm;
        int side = right ? 1 : -1;
        float windup = MathHelper.clamp(elapsed / Math.max(1, action.windup), 0, 1);
        float recovery = 1 - MathHelper.clamp((elapsed - action.windup) / Math.max(1, action.recovery), 0, 1);
        switch (action) {
            case NONE -> {
                float phase = (entity.age + tickDelta) * .15f;
                biped.body.roll += MathHelper.sin(phase) * .035f;
                main.roll += MathHelper.cos(phase) * .04f;
                off.roll -= MathHelper.cos(phase) * .04f;
            }
            case ARRIVAL -> {
                biped.body.pitch += .48f * recovery;
                main.pitch += .24f * recovery;
                off.pitch += .24f * recovery;
            }
            case SWING, LUNGE -> {
                boolean impact = elapsed >= action.windup;
                float pose = impact ? recovery : windup;
                biped.body.yaw += (impact ? -.70f : .56f) * pose * side;
                biped.body.pitch += (action == Action.LUNGE ? .45f : .23f) * pose;
                main.pitch = MathHelper.lerp(pose, main.pitch, impact ? -1.28f : -2.15f);
                main.yaw += (impact ? -.65f : .55f) * pose * side;
                off.roll += .3f * pose * side;
            }
            case AIM, SIDESTEP -> {
                float pose = elapsed >= action.windup ? recovery : Math.min(1, windup * 2.5f);
                main.pitch = MathHelper.lerp(pose, main.pitch, -1.54f + biped.head.pitch);
                main.yaw = MathHelper.lerp(pose, main.yaw, biped.head.yaw - .10f * side);
                off.pitch = MathHelper.lerp(pose, off.pitch, main.pitch + .08f);
                off.yaw = MathHelper.lerp(pose, off.yaw, biped.head.yaw + (.25f + windup * .4f) * side);
                biped.body.roll += action == Action.SIDESTEP ? MathHelper.sin(windup * MathHelper.PI) * .22f : 0;
            }
            default -> { }
        }
    }
}
