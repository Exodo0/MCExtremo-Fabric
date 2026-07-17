package com.egologic.mcextremo.listener;

import com.egologic.mcextremo.MCExtremo;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.text.Text;

public class JoinListener {

    public static void register() {
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            MCExtremo mod = MCExtremo.getInstance();
            var player = handler.getPlayer();

            if (!mod.isServerSessionReady(server)) {
                player.networkHandler.disconnect(Text.literal(
                    "MCExtremo no pudo cargar los datos de este mundo de forma segura. Revisa el log del servidor."
                ));
                return;
            }
            if (!mod.getLivesManager().handleJoin(player)) return;
            mod.getEventTrialManager().recoverInterruptedEvent(player);
            mod.getDailyMissionManager().onJoin(player);
            mod.getScoreboardManager().forceUpdateScoreboard(player);
            mod.getUpdateChecker().notifyIfUpdateAvailable(player);
        });

        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
            MCExtremo mod = MCExtremo.getInstance();
            mod.getEventTrialManager().handleDisconnect(handler.getPlayer());
            mod.getReviveTrialManager().handleDisconnect(handler.getPlayer());
            mod.getScoreboardManager().removeScoreboard(handler.getPlayer());
            mod.getZombieHordeManager().removePlayer(handler.getPlayer());
        });
    }
}
