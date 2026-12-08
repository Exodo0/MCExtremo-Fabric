package com.egologic.mcextremo.client;

import com.egologic.mcextremo.client.screen.ConfigMenuScreen;
import com.egologic.mcextremo.network.ConfigMenuNetworking;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

import java.util.ArrayList;
import java.util.List;

public final class ConfigMenuClientNetworking {
    private ConfigMenuClientNetworking() {}

    public static void register() {
        ClientPlayNetworking.registerGlobalReceiver(ConfigMenuNetworking.OPEN_MENU, (client, handler, buf, responseSender) -> {
            int schema = buf.readVarInt();
            int count = buf.readVarInt();
            if (schema != 1 || count < 0 || count > 1024) return;
            List<ConfigMenuScreen.ConfigEntry> entries = new ArrayList<>(count);
            for (int i = 0; i < count; i++) {
                entries.add(new ConfigMenuScreen.ConfigEntry(buf.readString(128), buf.readString(2048), buf.readString(32)));
            }
            client.execute(() -> client.setScreen(new ConfigMenuScreen(entries)));
        });

        ClientPlayNetworking.registerGlobalReceiver(ConfigMenuNetworking.SET_RESULT, (client, handler, buf, responseSender) -> {
            boolean applied = buf.readBoolean();
            String path = buf.readString(128);
            String value = buf.readString(2048);
            String message = buf.readString(256);
            client.execute(() -> {
                if (client.currentScreen instanceof ConfigMenuScreen screen) {
                    screen.onConfigResult(applied, path, value, message);
                }
            });
        });
    }
}
