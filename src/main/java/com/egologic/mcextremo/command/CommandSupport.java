package com.egologic.mcextremo.command;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;

final class CommandSupport {
    private CommandSupport() {
    }

    static ServerPlayerEntity getOnlinePlayer(MinecraftServer server, String name) {
        ServerPlayerEntity exact = server.getPlayerManager().getPlayer(name);
        if (exact != null) return exact;
        for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
            if (player.getGameProfile().getName().equalsIgnoreCase(name)) {
                return player;
            }
        }
        return null;
    }

}
