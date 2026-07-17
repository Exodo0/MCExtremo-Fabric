package com.egologic.mcextremo.client;

import com.egologic.mcextremo.client.screen.SurvivalJournalScreen;
import com.egologic.mcextremo.network.JournalNetworking;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

import java.util.ArrayList;
import java.util.List;

public final class JournalClientNetworking {
    private JournalClientNetworking() {
    }

    public static void register() {
        ClientPlayNetworking.registerGlobalReceiver(JournalNetworking.OPEN_JOURNAL, (client, handler, buf, responseSender) -> {
            int schema = buf.readVarInt();
            int day = buf.readVarInt();
            int lives = buf.readVarInt();
            int maxLives = buf.readVarInt();
            int hearts = buf.readVarInt();
            int threat = buf.readVarInt();
            String threatTier = buf.readString(64);
            String eventStatus = buf.readString(256);
            int skillPoints = buf.readVarInt();
            int spentPoints = buf.readVarInt();
            String activeSkill = buf.readString(128);
            int count = buf.readVarInt();
            List<SurvivalJournalScreen.MissionLine> missions = new ArrayList<>();
            for (int i = 0; i < count; i++) {
                missions.add(new SurvivalJournalScreen.MissionLine(buf.readString(160), buf.readVarInt(), buf.readVarInt(), buf.readBoolean()));
            }
            SurvivalJournalScreen.MissionLine weekly = null;
            if (buf.readBoolean()) weekly = new SurvivalJournalScreen.MissionLine(buf.readString(160), buf.readVarInt(), buf.readVarInt(), buf.readBoolean());
            SurvivalJournalScreen.MissionLine finalWeekly = weekly;
            client.execute(() -> client.setScreen(new SurvivalJournalScreen(schema, day, lives, maxLives, hearts, threat,
                threatTier, eventStatus, skillPoints, spentPoints, activeSkill, missions, finalWeekly)));
        });
    }
}
