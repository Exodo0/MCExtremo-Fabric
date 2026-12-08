package com.egologic.mcextremo.client.settings;

import com.egologic.mcextremo.MCExtremo;
import com.egologic.mcextremo.client.WorldEventVisualClient;
import ladysnake.satin.api.event.PostWorldRenderCallback;
import ladysnake.satin.api.managed.ManagedShaderEffect;
import ladysnake.satin.api.managed.ShaderEffectManager;
import net.minecraft.client.MinecraftClient;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.World;

/** GPU post-processing for the Blood Eclipse. Satin is client-only; no shader packets are sent. */
public final class ClientPostEffects {
    private static final ManagedShaderEffect BLOOD_MOON = ShaderEffectManager.getInstance()
        .manage(new Identifier(MCExtremo.MOD_ID, "shaders/post/blood_moon.json"));
    private static boolean loggedShaderFailure;

    private ClientPostEffects() {}

    public static void register() {
        PostWorldRenderCallback.EVENT.register((camera, tickDelta, nanoTime) -> renderBloodMoon(tickDelta));
    }

    private static void renderBloodMoon(float tickDelta) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.world == null || client.player == null || client.options.hudHidden
            || !client.world.getRegistryKey().equals(World.OVERWORLD)) return;

        ClientPreferences preferences = ClientPreferences.get();
        if (!preferences.bloodMoonPostEffect) return;
        float intensity = MathHelper.clamp(WorldEventVisualClient.intensity() * preferences.bloodMoonIntensity, 0.0f, 1.0f);
        if (intensity <= 0.005f) return;

        try {
            BLOOD_MOON.setUniformValue("Intensity", intensity);
            BLOOD_MOON.render(tickDelta);
        } catch (RuntimeException error) {
            if (!loggedShaderFailure) {
                loggedShaderFailure = true;
                MCExtremo.LOGGER.warn("No se pudo aplicar el postprocesado de la Luna de Sangre; el resto de efectos sigue activo.", error);
            }
        }
    }
}
