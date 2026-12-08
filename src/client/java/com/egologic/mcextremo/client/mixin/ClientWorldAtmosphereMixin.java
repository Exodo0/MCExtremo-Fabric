package com.egologic.mcextremo.client.mixin;

import com.egologic.mcextremo.client.WorldEventVisualClient;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.math.Vec3d;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ClientWorld.class)
public abstract class ClientWorldAtmosphereMixin {
    @Inject(method = "getSkyColor(Lnet/minecraft/util/math/Vec3d;F)Lnet/minecraft/util/math/Vec3d;", at = @At("RETURN"), cancellable = true)
    private void mcextremo$sky(Vec3d pos, float tickDelta, CallbackInfoReturnable<Vec3d> ci) {
        ci.setReturnValue(WorldEventVisualClient.tintSky(ci.getReturnValue()));
    }

    @Inject(method = "getCloudsColor(F)Lnet/minecraft/util/math/Vec3d;", at = @At("RETURN"), cancellable = true)
    private void mcextremo$clouds(float tickDelta, CallbackInfoReturnable<Vec3d> ci) {
        ci.setReturnValue(WorldEventVisualClient.tintClouds(ci.getReturnValue()));
    }
}
