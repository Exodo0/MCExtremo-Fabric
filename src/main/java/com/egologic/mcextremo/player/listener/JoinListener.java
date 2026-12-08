package com.egologic.mcextremo.player.listener;

import com.egologic.mcextremo.MCExtremo;
import com.egologic.mcextremo.event.world.WorldEventType;
import com.egologic.mcextremo.network.WorldEventVisualNetworking;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.text.Text;
import com.egologic.mcextremo.player.TrialReturnRecovery;

public class JoinListener {

    public static void register(MCExtremo mod) {
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            var player = handler.getPlayer();

            if (!mod.isServerSessionReady(server)) {
                player.networkHandler.disconnect(Text.literal(
                    "MCExtremo no pudo cargar los datos de este mundo de forma segura. Revisa el log del servidor."
                ));
                return;
            }
            WorldEventVisualNetworking.send(player, mod.getWorldEventManager().isActive(WorldEventType.ECLIPSE_SANGRIENTO));
            boolean recovered;
            try {
                recovered = TrialReturnRecovery.recoverPosition(mod, player);
            } catch (RuntimeException error) {
                MCExtremo.LOGGER.error("No se pudo recuperar la posicion de " + player.getUuid(), error);
                player.networkHandler.disconnect(Text.literal("No se encontro una posicion segura para entrar. Contacta a un administrador."));
                return;
            }
            if (!mod.getLivesManager().handleJoin(player)) {
                if (recovered) TrialReturnRecovery.completeReturn(mod, player);
                return;
            }
            mod.getEventTrialManager().recoverInterruptedEvent(player);
            if (recovered) TrialReturnRecovery.completeReturn(mod, player);
            mod.getDailyMissionManager().onJoin(player);
            mod.getScoreboardManager().forceUpdateScoreboard(player);
            mod.getUpdateChecker().notifyIfUpdateAvailable(player);
        });

        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
            mod.getEventTrialManager().handleDisconnect(handler.getPlayer());
            mod.getDungeonTrialManager().handleDisconnect(handler.getPlayer());
            mod.getReviveTrialManager().handleDisconnect(handler.getPlayer());
            mod.getScoreboardManager().removeScoreboard(handler.getPlayer());
            mod.getZombieHordeManager().removePlayer(handler.getPlayer());
        });
    }
}
