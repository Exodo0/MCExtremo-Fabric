package com.egologic.mcextremo.client.mixin;

import com.egologic.mcextremo.client.WorldEventVisualClient;
import net.minecraft.client.render.LightmapTextureManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(LightmapTextureManager.class)
public abstract class LightmapTextureManagerMixin {
    @ModifyArg(method = "update(F)V", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/client/texture/NativeImage;setColor(III)V"), index = 2)
    private int mcextremo$bloodLight(int color) {
        return WorldEventVisualClient.tintLight(color);
    }
}
