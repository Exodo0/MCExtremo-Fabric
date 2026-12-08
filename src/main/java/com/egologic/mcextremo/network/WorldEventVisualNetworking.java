package com.egologic.mcextremo.network;

import com.egologic.mcextremo.MCExtremo;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;

public final class WorldEventVisualNetworking {
    public static final Identifier WORLD_EVENT_VISUAL = new Identifier(MCExtremo.MOD_ID, "world_event_visual");

    private WorldEventVisualNetworking() {
    }

    public static void send(ServerPlayerEntity player, boolean bloodEclipse) {
        if (!ServerPlayNetworking.canSend(player, WORLD_EVENT_VISUAL)) return;
        PacketByteBuf buf = PacketByteBufs.create();
        buf.writeBoolean(bloodEclipse);
        ServerPlayNetworking.send(player, WORLD_EVENT_VISUAL, buf);
    }

    public static void broadcast(MinecraftServer server, boolean bloodEclipse) {
        for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
            send(player, bloodEclipse);
        }
    }
}
