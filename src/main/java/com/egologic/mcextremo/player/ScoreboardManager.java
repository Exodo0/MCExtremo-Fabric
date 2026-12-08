package com.egologic.mcextremo.player;

import com.egologic.mcextremo.MCExtremo;
import com.egologic.mcextremo.config.ModConfig;
import com.egologic.mcextremo.network.StatusHudNetworking;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.packet.s2c.play.ScoreboardObjectiveUpdateS2CPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/** Server status publisher. The client draws the panel; gameplay values remain authoritative here. */
public final class ScoreboardManager {
    private final MCExtremo mod;
    private final Set<UUID> initialized = new HashSet<>();
    private int ticks;

    public ScoreboardManager(MCExtremo mod) { this.mod = mod; }

    public void tick(MinecraftServer server) {
        if (++ticks % 20 != 0) return;
        for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) updateScoreboard(player);
    }

    public void updateScoreboard(ServerPlayerEntity player) {
        if (!ServerPlayNetworking.canSend(player, StatusHudNetworking.STATUS)) return;
        if (initialized.add(player.getUuid())) clearLegacyScoreboard(player);
        var config = ModConfig.get();
        String event = mod.getDungeonTrialManager().isInTrial(player.getUuid())
            ? mod.getDungeonTrialManager().getStatus(player.getUuid())
            : mod.getEventTrialManager().isParticipant(player.getUuid())
                ? mod.getEventTrialManager().getStatus() : mod.getWorldEventManager().scoreboardStatus();
        var status = new StatusHudNetworking.Status(config.scoreboard.activado, plain(config.scoreboard.titulo, 128),
            player.getGameProfile().getName(), mod.getLivesManager().getVidas(player.getUuid()),
            mod.getLivesManager().getDefaultLives(), mod.getDataManager().getRealDay(),
            mod.getPvpScheduler().isPvpEnabled(), config.pvpProgramado.activado,
            config.pvpProgramado.activado ? mod.getPvpScheduler().getTiempoRestanteFormatted() : "Manual",
            mod.getWorldEventManager().getThreat(), plain(event, 256), mod.getHardcoreManager().isEsHardcore());
        var buf = PacketByteBufs.create();
        status.write(buf);
        ServerPlayNetworking.send(player, StatusHudNetworking.STATUS, buf);
    }

    public void forceUpdateScoreboard(ServerPlayerEntity player) {
        initialized.remove(player.getUuid());
        updateScoreboard(player);
    }

    private void clearLegacyScoreboard(ServerPlayerEntity player) {
        var objective = player.getServer().getScoreboard().getNullableObjective("mcextremo");
        if (objective != null && player.networkHandler != null) {
            // Removing this objective only leaves other mods' sidebar objectives alone.
            player.networkHandler.sendPacket(new ScoreboardObjectiveUpdateS2CPacket(objective, ScoreboardObjectiveUpdateS2CPacket.REMOVE_MODE));
        }
    }

    public void removeScoreboard(ServerPlayerEntity player) { initialized.remove(player.getUuid()); }

    public void resetSession() { initialized.clear(); ticks = 0; }

    private String plain(String value, int max) {
        String text = value == null ? "" : value.replaceAll("[§&][0-9a-fk-or]", "");
        return text.substring(0, Math.min(max, text.length()));
    }
}
