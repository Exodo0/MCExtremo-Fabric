package com.egologic.mcextremo.network;

import com.egologic.mcextremo.MCExtremo;
import com.egologic.mcextremo.config.ModConfig;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;

import java.util.Map;

/** Server-authoritative transport for the operator configuration screen. */
public final class ConfigMenuNetworking {
    public static final Identifier OPEN_MENU = new Identifier(MCExtremo.MOD_ID, "config_menu");
    public static final Identifier SET_VALUE = new Identifier(MCExtremo.MOD_ID, "config_set");
    public static final Identifier SET_RESULT = new Identifier(MCExtremo.MOD_ID, "config_result");

    private ConfigMenuNetworking() {}

    public static void registerServer(MCExtremo mod) {
        ServerPlayNetworking.registerGlobalReceiver(SET_VALUE, (server, player, handler, buf, responseSender) -> {
            String path = buf.readString(128);
            String value = buf.readString(2048);
            server.execute(() -> applyValue(mod, player, path, value));
        });
    }

    public static boolean sendMenu(ServerPlayerEntity player) {
        if (!ServerPlayNetworking.canSend(player, OPEN_MENU)) return false;
        Map<String, String> values = ModConfig.getAllConfig();
        PacketByteBuf buf = PacketByteBufs.create();
        buf.writeVarInt(1);
        buf.writeVarInt(values.size());
        for (var entry : values.entrySet()) {
            String type = ModConfig.getConfigValueType(entry.getKey());
            buf.writeString(entry.getKey());
            buf.writeString(entry.getValue());
            buf.writeString(type == null ? "unsupported" : type);
        }
        ServerPlayNetworking.send(player, OPEN_MENU, buf);
        return true;
    }

    private static void applyValue(MCExtremo mod, ServerPlayerEntity player, String path, String value) {
        boolean applied = false;
        String message;
        if (!player.hasPermissionLevel(2)) {
            message = "Solo un operador puede modificar la configuracion.";
        } else if (!ModConfig.getAllConfig().containsKey(path) || ModConfig.getConfigValueType(path) == null) {
            message = "La opcion solicitada ya no existe.";
        } else {
            ModConfig.ConfigChangeResult result = ModConfig.setConfigValue(path, value);
            applied = result.applied();
            message = switch (result.status()) {
                case APPLIED -> "Configuracion guardada.";
                case INVALID_PATH -> "La opcion solicitada ya no existe.";
                case INVALID_VALUE -> "Valor invalido. Revisa el tipo o el rango permitido.";
                case SAVE_FAILED -> "No se pudo guardar el cambio; se restauro el valor anterior.";
            };
            if (applied && mod.getHardcoreManager() != null) {
                mod.getHardcoreManager().reapply(player.getServer());
            }
        }

        String currentValue = ModConfig.getConfigValue(path);
        sendResult(player, applied, path, currentValue == null ? "" : currentValue, message);
    }

    private static void sendResult(ServerPlayerEntity player, boolean applied, String path, String value, String message) {
        if (!ServerPlayNetworking.canSend(player, SET_RESULT)) return;
        PacketByteBuf buf = PacketByteBufs.create();
        buf.writeBoolean(applied);
        buf.writeString(path);
        buf.writeString(value);
        buf.writeString(message);
        ServerPlayNetworking.send(player, SET_RESULT, buf);
    }
}
