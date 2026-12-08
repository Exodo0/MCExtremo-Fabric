package com.egologic.mcextremo.progression.mission;

import com.egologic.mcextremo.MCExtremo;
import com.egologic.mcextremo.config.ModConfig;
import com.egologic.mcextremo.util.TextUtil;
import net.fabricmc.fabric.api.entity.event.v1.ServerEntityCombatEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.minecraft.entity.Entity;
import net.minecraft.entity.mob.ZombieEntity;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.mob.SkeletonEntity;
import net.minecraft.entity.mob.SpiderEntity;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import com.egologic.mcextremo.data.DataManager;

public class DailyMissionManager {
    private static final String OBSOLETE_CONTROL_POINT_MISSION = "capture_control_point";

    private final MCExtremo mod;
    private int lastSeenDay = -1;
    private int tickCounter;

    public DailyMissionManager(MCExtremo mod) {
        this.mod = mod;
    }

    public void registerEvents() {
        ServerEntityCombatEvents.AFTER_KILLED_OTHER_ENTITY.register((world, entity, killedEntity) -> {
            if (!(entity instanceof ServerPlayerEntity player)) return;
            onKill(player, killedEntity);
        });
        ServerLivingEntityEvents.ALLOW_DEATH.register((entity, source, amount) -> {
            if (entity instanceof ServerPlayerEntity player) {
                onPlayerDeath(player);
            }
            return true;
        });
    }

    public void tick(MinecraftServer server) {
        if (!ModConfig.get().misionesDiarias.activado) return;
        int day = mod.getDataManager().getRealDay();
        if (lastSeenDay < 0) lastSeenDay = day;
        if (day != lastSeenDay) {
            lastSeenDay = day;
            onDayChange(server);
        }
        for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
            ensureMissions(player, day);
        }
        if (++tickCounter >= 20 * 60) {
            tickCounter = 0;
            for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
                increment(player, DailyMission.PLAY_TIME_30MIN, 1);
            }
        }
    }

    public void onJoin(ServerPlayerEntity player) {
        ensureMissions(player, mod.getDataManager().getRealDay());
    }

    public void onDayChange(MinecraftServer server) {
        for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
            DataManager.DailyMissionState previous = getState(player);
            boolean survived = previous != null && previous.progress.getOrDefault(DailyMission.NO_DEATH_TODAY.id, 0) >= 0;
            completeNoDeathIfEligible(player);
            if (survived && mod.getSkillTreeManager() != null) {
                mod.getSkillTreeManager().recordSurvivedDay(player, mod.getDataManager().getRealDay());
            }
            if (ModConfig.get().misionesDiarias.resetAlCambioDia) {
                ensureMissions(player, mod.getDataManager().getRealDay());
            }
        }
    }

    public void onKill(ServerPlayerEntity player, Entity killedEntity) {
        if (killedEntity instanceof HostileEntity) {
            mod.getWorldEventManager().onMobKilled(player, killedEntity);
            mod.getRewardManager().dropTrialFragments(player, killedEntity);
            increment(player, DailyMission.KILL_HOSTILES_40, 1);
            incrementWeekly(player, WeeklyContract.EXTERMINATOR, 1);
        }
        if (killedEntity instanceof ZombieEntity) {
            increment(player, DailyMission.KILL_ZOMBIES_30, 1);
            increment(player, DailyMission.KILL_ZOMBIES_60, 1);
        }
        if (killedEntity instanceof SkeletonEntity) increment(player, DailyMission.KILL_SKELETONS_20, 1);
        if (killedEntity instanceof SpiderEntity) increment(player, DailyMission.KILL_SPIDERS_16, 1);
        if (killedEntity instanceof ServerPlayerEntity && mod.getPvpScheduler().isPvpEnabled()) {
            increment(player, DailyMission.KILL_DURING_PVP, 1);
            mod.getWorldEventManager().onPvpKill(player);
        }
    }

    public void onPlayerDeath(ServerPlayerEntity player) {
        if (!mod.isServerSessionReady(player.getServer())) return;
        mod.getWorldEventManager().onPlayerDeath(player);
        DataManager.DailyMissionState state = getState(player);
        if (state == null) return;
        state.progress.put(DailyMission.NO_DEATH_TODAY.id, -999);
        mod.getDataManager().setDailyMissionState(player.getUuid(), state);
    }

    public void onHordeComplete(ServerPlayerEntity player, boolean timeout) {
        increment(player, DailyMission.SURVIVE_HORDE, 1);
        if (!timeout) {
            increment(player, DailyMission.COMPLETE_HORDE, 1);
            incrementWeekly(player, WeeklyContract.HORDE_BREAKER, 1);
        }
    }

    public void onFragmentsEarned(ServerPlayerEntity player, int amount) {
        increment(player, DailyMission.EARN_FRAGMENTS_15, amount);
        incrementWeekly(player, WeeklyContract.SHARD_HUNTER, amount);
    }

    public void onWorldEventSurvived(ServerPlayerEntity player) {
        increment(player, DailyMission.SURVIVE_WORLD_EVENT, 1);
        incrementWeekly(player, WeeklyContract.EVENT_VETERAN, 1);
    }

    public void onTrialComplete(ServerPlayerEntity player) {
        increment(player, DailyMission.COMPLETE_TRIAL, 1);
        incrementWeekly(player, WeeklyContract.TRIAL_MASTER, 1);
    }

    public void onActiveSkillUsed(ServerPlayerEntity player) {
        increment(player, DailyMission.USE_ACTIVE_3, 1);
    }

    public void onEquipmentUpgraded(ServerPlayerEntity player) {
        increment(player, DailyMission.UPGRADE_ITEM_2, 1);
    }

    public void resetSession() {
        lastSeenDay = -1;
        tickCounter = 0;
    }

    public void showMissions(ServerPlayerEntity player) {
        ensureMissions(player, mod.getDataManager().getRealDay());
        DataManager.DailyMissionState state = getState(player);
        player.sendMessage(TextUtil.literal("&6=== Misiones Diarias ==="), false);
        if (state == null || state.missions.isEmpty()) {
            player.sendMessage(TextUtil.literal("&7No tienes misiones activas."), false);
            return;
        }
        for (String id : state.missions) {
            DailyMission mission = DailyMission.byId(id);
            if (mission == null) continue;
            int progress = Math.max(0, state.progress.getOrDefault(id, 0));
            boolean done = state.completed.contains(id);
            String color = done ? "&a" : "&e";
            player.sendMessage(TextUtil.literal(color + mission.description + " &7[" + Math.min(progress, mission.objective) + "/" + mission.objective + "]"), false);
        }
        WeeklyContract weekly = WeeklyContract.byId(state.weeklyContract);
        if (weekly != null && ModConfig.get().misionesDiarias.contratoSemanalActivado) {
            String color = state.weeklyCompleted ? "&a" : "&d";
            player.sendMessage(TextUtil.literal("&6Contrato semanal: " + color + weekly.description + " &7["
                + Math.min(state.weeklyProgress, weekly.objective) + "/" + weekly.objective + "]"), false);
        }
    }

    public boolean rerollMission(ServerPlayerEntity player) {
        ensureMissions(player, mod.getDataManager().getRealDay());
        DataManager.DailyMissionState state = getState(player);
        if (state == null || state.dailyRerollUsed || !ModConfig.get().misionesDiarias.rerollGratis) return false;
        String replaced = state.missions.stream().filter(id -> !state.completed.contains(id)).findFirst().orElse(null);
        if (replaced == null) return false;
        List<DailyMission> candidates = missionPool();
        Collections.shuffle(candidates, new java.util.Random(player.getUuid().getLeastSignificantBits() ^ state.day ^ 0x5EEDL));
        DailyMission replacement = candidates.stream().filter(mission -> !state.missions.contains(mission.id)).findFirst().orElse(null);
        if (replacement == null) return false;
        int index = state.missions.indexOf(replaced);
        state.missions.set(index, replacement.id);
        state.progress.remove(replaced);
        state.progress.put(replacement.id, 0);
        state.dailyRerollUsed = true;
        mod.getDataManager().setDailyMissionState(player.getUuid(), state);
        player.sendMessage(TextUtil.literal("&aMision reemplazada por: &e" + replacement.description), false);
        return true;
    }

    private void increment(ServerPlayerEntity player, DailyMission mission, int amount) {
        if (!mod.isServerSessionReady(player.getServer())
            || !ModConfig.get().misionesDiarias.activado
            || amount <= 0) return;
        ensureMissions(player, mod.getDataManager().getRealDay());
        DataManager.DailyMissionState state = getState(player);
        if (state == null || !state.missions.contains(mission.id) || state.completed.contains(mission.id)) return;
        int next = state.progress.getOrDefault(mission.id, 0) + amount;
        state.progress.put(mission.id, next);
        if (next >= mission.objective) {
            completeMission(player, state, mission);
        } else {
            mod.getDataManager().setDailyMissionState(player.getUuid(), state);
        }
    }

    private void completeMission(ServerPlayerEntity player, DataManager.DailyMissionState state, DailyMission mission) {
        if (!state.completed.contains(mission.id)) {
            state.completed.add(mission.id);
        }
        mod.getDataManager().setDailyMissionState(player.getUuid(), state);
        mod.getRewardManager().giveFragments(player, mission.fragmentReward);
        switch (mission.extraReward) {
            case HEART_CHANCE_30 -> {
                if (player.getRandom().nextFloat() < 0.30f) mod.getRewardManager().giveHeart(player, 1);
            }
            case HEART_CHANCE_50 -> {
                if (player.getRandom().nextFloat() < 0.50f) mod.getRewardManager().giveHeart(player, 1);
            }
            case XP_BOTTLE -> mod.getRewardManager().giveXpBottles(player, 8);
            case NONE -> {
            }
        }
        player.sendMessage(TextUtil.literal("&a\u2714 Mision completada: &e" + mission.description + " &7+" + mission.fragmentReward + " fragmentos"), false);
    }

    private void completeNoDeathIfEligible(ServerPlayerEntity player) {
        DataManager.DailyMissionState state = getState(player);
        DailyMission mission = DailyMission.NO_DEATH_TODAY;
        if (state == null || !state.missions.contains(mission.id) || state.completed.contains(mission.id)) return;
        if (state.progress.getOrDefault(mission.id, 0) < 0) return;
        state.progress.put(mission.id, 1);
        completeMission(player, state, mission);
    }

    private void ensureMissions(ServerPlayerEntity player, int day) {
        DataManager.DailyMissionState state = getState(player);
        boolean resetByDay = ModConfig.get().misionesDiarias.resetAlCambioDia;
        if (state != null && (!resetByDay || state.day == day)) {
            boolean changed = removeObsoleteMission(state);
            changed |= fillMissingMissions(state, player.getUuid(), state.day);
            changed |= ensureWeekly(state, player.getUuid(), day);
            if (changed) {
                mod.getDataManager().setDailyMissionState(player.getUuid(), state);
            }
            return;
        }

        DataManager.DailyMissionState next = new DataManager.DailyMissionState();
        next.day = day;
        int week = Math.floorDiv(Math.max(0, day), 7);
        if (state != null && state.weeklyWeek == week) {
            next.weeklyWeek = state.weeklyWeek;
            next.weeklyContract = state.weeklyContract;
            next.weeklyProgress = state.weeklyProgress;
            next.weeklyCompleted = state.weeklyCompleted;
        }
        fillMissingMissions(next, player.getUuid(), day);
        ensureWeekly(next, player.getUuid(), day);
        mod.getDataManager().setDailyMissionState(player.getUuid(), next);
        player.sendMessage(TextUtil.literal("&6Nuevas misiones diarias asignadas. &7Usa &e/mce missions&7."), false);
    }

    private boolean removeObsoleteMission(DataManager.DailyMissionState state) {
        boolean changed = state.missions.removeIf(OBSOLETE_CONTROL_POINT_MISSION::equals);
        changed |= state.progress.remove(OBSOLETE_CONTROL_POINT_MISSION) != null;
        changed |= state.completed.removeIf(OBSOLETE_CONTROL_POINT_MISSION::equals);
        return changed;
    }

    private boolean fillMissingMissions(DataManager.DailyMissionState state, UUID uuid, int day) {
        int target = Math.min(ModConfig.get().misionesDiarias.misionesPorDia, missionPool().size());
        if (state.missions.size() >= target) return false;

        List<DailyMission> candidates = missionPool();
        Collections.shuffle(candidates, new java.util.Random(
            uuid.getMostSignificantBits() ^ uuid.getLeastSignificantBits() ^ day
        ));
        boolean changed = false;
        for (DailyMission mission : candidates) {
            if (state.missions.size() >= target) break;
            if (state.missions.contains(mission.id)) continue;
            state.missions.add(mission.id);
            state.progress.putIfAbsent(mission.id, 0);
            changed = true;
        }
        return changed;
    }

    private List<DailyMission> missionPool() {
        List<DailyMission> pool = new ArrayList<>(List.of(DailyMission.values()));
        MinecraftServer server = mod.getDataManager().getServer();
        if (server == null || (!server.isDedicated() && server.getPlayerManager().getPlayerList().size() <= 1)) {
            pool.remove(DailyMission.KILL_DURING_PVP);
        }
        return pool;
    }

    private boolean ensureWeekly(DataManager.DailyMissionState state, UUID uuid, int day) {
        if (!ModConfig.get().misionesDiarias.contratoSemanalActivado) return false;
        int week = Math.floorDiv(Math.max(0, day), 7);
        if (state.weeklyWeek == week && WeeklyContract.byId(state.weeklyContract) != null) return false;
        WeeklyContract[] contracts = WeeklyContract.values();
        int index = Math.floorMod((int) (uuid.getMostSignificantBits() ^ uuid.getLeastSignificantBits() ^ week), contracts.length);
        state.weeklyWeek = week;
        state.weeklyContract = contracts[index].id;
        state.weeklyProgress = 0;
        state.weeklyCompleted = false;
        return true;
    }

    private void incrementWeekly(ServerPlayerEntity player, WeeklyContract contract, int amount) {
        if (!ModConfig.get().misionesDiarias.contratoSemanalActivado || amount <= 0) return;
        ensureMissions(player, mod.getDataManager().getRealDay());
        DataManager.DailyMissionState state = getState(player);
        if (state == null || state.weeklyCompleted || !contract.id.equals(state.weeklyContract)) return;
        state.weeklyProgress += amount;
        if (state.weeklyProgress >= contract.objective) {
            state.weeklyCompleted = true;
            mod.getDataManager().setDailyMissionState(player.getUuid(), state);
            mod.getRewardManager().giveFragments(player, 24);
            mod.getRewardManager().giveXpBottles(player, 16);
            if (mod.getSkillTreeManager() != null) {
                mod.getSkillTreeManager().awardMilestone(player, "weekly_" + state.weeklyWeek, 1);
            }
            player.sendMessage(TextUtil.literal("&dContrato semanal completado: &e" + contract.description
                + " &7+24 fragmentos y +1 punto de habilidad."), false);
        }
        mod.getDataManager().setDailyMissionState(player.getUuid(), state);
    }

    private DataManager.DailyMissionState getState(ServerPlayerEntity player) {
        UUID uuid = player.getUuid();
        return mod.getDataManager().getDailyMissionState(uuid);
    }
}
