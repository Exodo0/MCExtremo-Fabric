package com.egologic.mcextremo.client.mixin;

import com.egologic.mcextremo.client.WorldEventVisualClient;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.WorldRenderer;
import net.minecraft.util.Identifier;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(WorldRenderer.class)
public abstract class WorldRendererMixin {
    @Shadow @Final private static Identifier MOON_PHASES;

    private static final Identifier BLOOD_MOON_PHASES = new Identifier(
        "mcextremo", "textures/environment/blood_moon_phases.png");

    @Redirect(method = "renderSky(Lnet/minecraft/client/util/math/MatrixStack;Lorg/joml/Matrix4f;FLnet/minecraft/client/render/Camera;ZLjava/lang/Runnable;)V", at = @At(value = "INVOKE",
        target = "Lcom/mojang/blaze3d/systems/RenderSystem;setShaderTexture(ILnet/minecraft/util/Identifier;)V"))
    private void mcextremo$renderBloodMoon(int texture, Identifier identifier) {
        MinecraftClient client = MinecraftClient.getInstance();
        boolean useBloodMoon = identifier.equals(MOON_PHASES)
            && WorldEventVisualClient.isBloodEclipseActive()
            && client.world != null
            && client.world.getRegistryKey().equals(World.OVERWORLD);
        RenderSystem.setShaderTexture(texture, useBloodMoon ? BLOOD_MOON_PHASES : identifier);
    }
}
