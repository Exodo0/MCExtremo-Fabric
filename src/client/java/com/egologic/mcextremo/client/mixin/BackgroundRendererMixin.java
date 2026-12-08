package com.egologic.mcextremo.client.mixin;

import com.egologic.mcextremo.client.WorldEventVisualClient;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.render.BackgroundRenderer;
import net.minecraft.client.render.Camera;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(BackgroundRenderer.class)
public abstract class BackgroundRendererMixin {
    @Shadow private static float red;
    @Shadow private static float green;
    @Shadow private static float blue;

    @Inject(method = "render", at = @At("TAIL"))
    private static void mcextremo$tintBloodEclipseFog(Camera camera, float tickDelta, ClientWorld world,
                                                       int viewDistance, float skyDarkness, CallbackInfo ci) {
        float intensity = WorldEventVisualClient.intensity();
        if (intensity <= 0 || camera.getSubmersionType() != net.minecraft.client.render.CameraSubmersionType.NONE) return;
        red = net.minecraft.util.math.MathHelper.lerp(intensity, red, .38f);
        green = net.minecraft.util.math.MathHelper.lerp(intensity, green, .008f);
        blue = net.minecraft.util.math.MathHelper.lerp(intensity, blue, .018f);
        RenderSystem.clearColor(red, green, blue, 0.0f);
    }
}
