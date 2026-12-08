package com.egologic.mcextremo.client;

import com.egologic.mcextremo.network.WorldEventVisualNetworking;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.MinecraftClient;
import com.egologic.mcextremo.client.settings.ClientPreferences;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

public final class WorldEventVisualClient {
    private static volatile boolean bloodEclipseActive;
    private static float intensity;

    private WorldEventVisualClient() {
    }

    public static void register() {
        ClientPlayNetworking.registerGlobalReceiver(WorldEventVisualNetworking.WORLD_EVENT_VISUAL,
            (client, handler, buf, responseSender) -> {
                boolean active = buf.readBoolean();
                client.execute(() -> bloodEclipseActive = active);
            });
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            boolean active = bloodEclipseActive && client.world != null
                && client.world.getRegistryKey().equals(World.OVERWORLD);
            if (ClientPreferences.get().reduceMotion) {
                intensity = active ? 1.0f : 0.0f;
            } else {
                intensity = MathHelper.clamp(intensity + (active ? .025f : -.04f), 0, 1);
            }
        });
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
            bloodEclipseActive = false;
            intensity = 0;
        });
    }

    public static boolean isBloodEclipseActive() {
        return bloodEclipseActive;
    }

    public static float intensity() {
        var world = MinecraftClient.getInstance().world;
        return world != null && world.getRegistryKey().equals(World.OVERWORLD) ? intensity : 0;
    }

    public static Vec3d tintSky(Vec3d original) {
        return original.lerp(new Vec3d(.48, .008, .018), intensity() * .94);
    }

    public static Vec3d tintClouds(Vec3d original) {
        double luminance = Math.max(.18, (original.x + original.y + original.z) / 3);
        return original.lerp(new Vec3d(Math.min(.8, luminance * 1.6), luminance * .055, luminance * .08), intensity());
    }

    /** NativeImage stores lightmap pixels in ABGR order. Keep torches and shade distinguishable. */
    public static int tintLight(int abgr) {
        float amount = intensity() * .88f;
        if (amount <= 0) return abgr;
        int r = abgr & 255, g = abgr >>> 8 & 255, b = abgr >>> 16 & 255;
        float luminance = r * .3f + g * .59f + b * .11f;
        int red = Math.round(MathHelper.lerp(amount, r, Math.min(255, Math.max(r, luminance * 1.35f) + 20)));
        int green = Math.round(MathHelper.lerp(amount, g, g * .18f));
        int blue = Math.round(MathHelper.lerp(amount, b, b * .22f));
        return abgr & 0xff000000 | blue << 16 | green << 8 | red;
    }
}
