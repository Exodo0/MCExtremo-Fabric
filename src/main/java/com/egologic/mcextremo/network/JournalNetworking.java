package com.egologic.mcextremo.network;

import com.egologic.mcextremo.MCExtremo;
import com.egologic.mcextremo.progression.mission.DailyMission;
import com.egologic.mcextremo.data.DataManager;
import com.egologic.mcextremo.progression.mission.WeeklyContract;
import com.egologic.mcextremo.progression.skill.Skill;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;

public final class JournalNetworking {
    public static final Identifier OPEN_REQUEST = new Identifier(MCExtremo.MOD_ID, "open_journal_request");
    public static final Identifier OPEN_JOURNAL = new Identifier(MCExtremo.MOD_ID, "open_journal");

    private JournalNetworking() {
    }

    public static void registerServer(MCExtremo mod) {
        ServerPlayNetworking.registerGlobalReceiver(OPEN_REQUEST, (server, player, handler, buf, responseSender) ->
            server.execute(() -> send(player, mod)));
    }

    public static boolean send(ServerPlayerEntity player, MCExtremo mod) {
        if (mod == null || !mod.isServerSessionReady(player.getServer()) || !ServerPlayNetworking.canSend(player, OPEN_JOURNAL)) return false;
        PacketByteBuf buf = PacketByteBufs.create();
        buf.writeVarInt(1);
        buf.writeVarInt(mod.getDataManager().getRealDay());
        buf.writeVarInt(mod.getLivesManager().getVidas(player.getUuid()));
        buf.writeVarInt(mod.getLivesManager().getDefaultLives());
        buf.writeVarInt(mod.getDataManager().getCorazones(player.getUuid()));
        buf.writeVarInt(mod.getWorldEventManager().getThreat());
        buf.writeString(mod.getWorldEventManager().getThreatTier());
        buf.writeString(mod.getWorldEventManager().status());

        if (mod.getSkillTreeManager() != null) {
            var skillState = mod.getSkillTreeManager().getState(player.getUuid());
            buf.writeVarInt(skillState.unspentPoints);
            buf.writeVarInt(mod.getSkillTreeManager().getSpentPoints(player.getUuid()));
            Skill equipped = Skill.fromId(skillState.equippedActive);
            buf.writeString(equipped == null ? "Ninguna" : strip(equipped.getDisplayName()));
        } else {
            buf.writeVarInt(0);
            buf.writeVarInt(0);
            buf.writeString("Deshabilitado");
        }

        DataManager.DailyMissionState state = mod.getDataManager().getDailyMissionState(player.getUuid());
        int missionCount = state == null ? 0 : state.missions.size();
        buf.writeVarInt(missionCount);
        if (state != null) {
            for (String id : state.missions) {
                DailyMission mission = DailyMission.byId(id);
                buf.writeString(mission == null ? id : mission.description);
                buf.writeVarInt(Math.max(0, state.progress.getOrDefault(id, 0)));
                buf.writeVarInt(mission == null ? 1 : mission.objective);
                buf.writeBoolean(state.completed.contains(id));
            }
        }
        WeeklyContract weekly = state == null ? null : WeeklyContract.byId(state.weeklyContract);
        buf.writeBoolean(weekly != null);
        if (weekly != null) {
            buf.writeString(weekly.description);
            buf.writeVarInt(Math.max(0, state.weeklyProgress));
            buf.writeVarInt(weekly.objective);
            buf.writeBoolean(state.weeklyCompleted);
        }
        ServerPlayNetworking.send(player, OPEN_JOURNAL, buf);
        return true;
    }

    private static String strip(String value) {
        return value.replaceAll("\u00A7.", "");
    }
}
