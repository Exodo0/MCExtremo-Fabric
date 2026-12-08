package com.egologic.mcextremo.data;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import com.egologic.mcextremo.MCExtremo;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NbtSizeTracker;
import net.minecraft.nbt.StringNbtReader;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.WorldSavePath;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.lang.reflect.Type;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Set;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class DataManager {
    private final MCExtremo mod;
    private final Gson gson = new GsonBuilder().setPrettyPrinting().create();
    private Path dataFile;
    private Map<UUID, Integer> vidas = new HashMap<>();
    private Map<UUID, Integer> corazones = new HashMap<>();
    private Map<UUID, String> trialStates = new HashMap<>();
    private Map<UUID, List<String>> trialInventories = new HashMap<>();
    private Map<UUID, Long> voluntaryTrialCooldowns = new HashMap<>();
    private Map<UUID, DailyMissionState> dailyMissions = new HashMap<>();
    private WorldEventSave worldEvent = new WorldEventSave();
    private Set<UUID> pendingTrialReturns = new HashSet<>();
    private Set<UUID> welcomeGuideRecipients = new HashSet<>();
    private Set<UUID> trialVictors = new HashSet<>();
    private boolean hardcoreConfigured = false;
    private int realDay = 0;
    private int lastObservedWorldDay = -1;
    private int highestPlayerExperienceLevel;
    private MinecraftServer server;
    private boolean saveAllowed;

    public DataManager(MCExtremo mod) {
        this.mod = mod;
    }

    public boolean openSession(MinecraftServer server) {
        resetState();
        this.server = server;
        this.dataFile = resolveDataFile(server);
        this.saveAllowed = false;

        try {
            Files.createDirectories(dataFile.getParent());
            if (!Files.exists(dataFile)) {
                saveAllowed = true;
                MCExtremo.LOGGER.info("Nueva sesion de datos en " + dataFile);
                return true;
            }

            String json = Files.readString(dataFile);
            Type type = new TypeToken<Map<String, Object>>(){}.getType();
            Map<String, Object> raw = gson.fromJson(json, type);
            if (raw == null) throw new IllegalStateException("data.json esta vacio");

            LoadedData loaded = parseData(raw);
            applyLoadedData(loaded);
            saveAllowed = true;
            MCExtremo.LOGGER.info("Datos cargados: " + vidas.size() + " jugador(es).");
            return true;
        } catch (Exception e) {
            MCExtremo.LOGGER.error("No se cargaron datos de " + dataFile + "; el guardado queda bloqueado para proteger el archivo.", e);
            resetState();
            return false;
        }
    }

    public void closeSession() {
        if (saveAllowed) save();
        saveAllowed = false;
        server = null;
        dataFile = null;
        resetState();
    }

    public synchronized void save() {
        if (!saveAllowed || dataFile == null) return;
        try {
            Files.createDirectories(dataFile.getParent());
            Map<String, Object> data = new HashMap<>();

            Map<String, Integer> vidasStr = new HashMap<>();
            for (Map.Entry<UUID, Integer> entry : vidas.entrySet()) {
                vidasStr.put(entry.getKey().toString(), entry.getValue());
            }
            data.put("vidas", vidasStr);
            Map<String, Integer> corazonesStr = new HashMap<>();
            for (Map.Entry<UUID, Integer> entry : corazones.entrySet()) {
                corazonesStr.put(entry.getKey().toString(), entry.getValue());
            }
            data.put("corazones", corazonesStr);

            Map<String, String> statesStr = new HashMap<>();
            for (Map.Entry<UUID, String> entry : trialStates.entrySet()) {
                statesStr.put(entry.getKey().toString(), entry.getValue());
            }
            data.put("trialStates", statesStr);
            Map<String, List<String>> inventoriesStr = new HashMap<>();
            for (Map.Entry<UUID, List<String>> entry : trialInventories.entrySet()) {
                inventoriesStr.put(entry.getKey().toString(), new ArrayList<>(entry.getValue()));
            }
            data.put("trialInventories", inventoriesStr);
            Map<String, Long> cooldownsStr = new HashMap<>();
            for (Map.Entry<UUID, Long> entry : voluntaryTrialCooldowns.entrySet()) {
                cooldownsStr.put(entry.getKey().toString(), entry.getValue());
            }
            data.put("voluntaryTrialCooldowns", cooldownsStr);
            data.put("hardcoreConfigured", hardcoreConfigured);
            data.put("realDay", realDay);
            data.put("highestPlayerExperienceLevel", highestPlayerExperienceLevel);
            data.put("dailyMissions", dailyMissions);
            data.put("worldEvent", worldEvent);
            data.put("pendingTrialReturns", pendingTrialReturns);
            data.put("welcomeGuideRecipients", welcomeGuideRecipients);
            data.put("trialVictors", trialVictors);

            Path tmpFile = dataFile.resolveSibling(dataFile.getFileName() + ".tmp");
            Files.writeString(tmpFile, gson.toJson(data));
            try {
                Files.move(tmpFile, dataFile, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (Exception atomicMoveError) {
                MCExtremo.LOGGER.warn("ATOMIC_MOVE no soportado para data.json, usando fallback: " + atomicMoveError.getMessage());
                Files.move(tmpFile, dataFile, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (Exception e) {
            MCExtremo.LOGGER.error("Error guardando datos", e);
        }
    }

    private Path resolveDataFile(MinecraftServer server) {
        if (server.isDedicated()) {
            return FabricLoader.getInstance().getConfigDir().resolve("mcextremo").resolve("data.json");
        }
        return server.getSavePath(WorldSavePath.ROOT).resolve("mcextremo").resolve("data.json");
    }

    private LoadedData parseData(Map<String, Object> raw) {
        LoadedData loaded = new LoadedData();
        loaded.pendingTrialReturns = parseUuidSet(raw.get("pendingTrialReturns"));
        loaded.welcomeGuideRecipients = parseUuidSet(raw.get("welcomeGuideRecipients"));
        loaded.trialVictors = parseUuidSet(raw.get("trialVictors"));
        loaded.vidas = parseUuidNumberMap(raw.get("vidas"), false);
        loaded.corazones = parseUuidNumberMap(raw.get("corazones"), true);
        loaded.trialStates = parseUuidStringMap(raw.get("trialStates"));
        loaded.trialInventories = parseUuidListMap(raw.get("trialInventories"));
        loaded.voluntaryTrialCooldowns = parseUuidLongMap(raw.get("voluntaryTrialCooldowns"));
        if (raw.get("hardcoreConfigured") instanceof Boolean configured) loaded.hardcoreConfigured = configured;
        if (raw.get("realDay") instanceof Number day) loaded.realDay = Math.max(0, day.intValue());
        if (raw.get("highestPlayerExperienceLevel") instanceof Number level) {
            loaded.highestPlayerExperienceLevel = Math.max(0, level.intValue());
        }
        if (raw.get("dailyMissions") != null) {
            Type dailyType = new TypeToken<Map<UUID, DailyMissionState>>(){}.getType();
            Map<UUID, DailyMissionState> missions = gson.fromJson(gson.toJson(raw.get("dailyMissions")), dailyType);
            if (missions != null) loaded.dailyMissions = missions;
        }
        normalizeDailyMissions(loaded.dailyMissions);
        if (raw.get("worldEvent") != null) {
            WorldEventSave event = gson.fromJson(gson.toJson(raw.get("worldEvent")), WorldEventSave.class);
            if (event != null) loaded.worldEvent = event;
        }
        return loaded;
    }

    private Set<UUID> parseUuidSet(Object value) {
        Set<UUID> result = new HashSet<>();
        if (value == null) return result;
        if (!(value instanceof List<?> entries)) throw new IllegalArgumentException("Se esperaba una lista de jugadores");
        for (Object entry : entries) {
            if (!(entry instanceof String id)) throw new IllegalArgumentException("UUID de jugador invalido");
            result.add(UUID.fromString(id));
        }
        return result;
    }

    public boolean needsTrialReturn(UUID uuid) { return pendingTrialReturns.contains(uuid); }

    public void markTrialReturn(UUID uuid) {
        if (pendingTrialReturns.add(uuid)) save();
    }

    public void clearTrialReturn(UUID uuid) {
        if (pendingTrialReturns.remove(uuid)) save();
    }

    public boolean hasTrialVictory(UUID uuid) { return trialVictors.contains(uuid); }

    public void recordTrialVictories(java.util.Collection<UUID> victors) {
        if (trialVictors.addAll(victors)) save();
    }

    public boolean hasReceivedWelcomeGuide(UUID uuid) { return welcomeGuideRecipients.contains(uuid); }

    public void markWelcomeGuideReceived(UUID uuid) {
        if (welcomeGuideRecipients.add(uuid)) save();
    }

    private Map<UUID, Integer> parseUuidNumberMap(Object value, boolean nonNegative) {
        Map<UUID, Integer> result = new HashMap<>();
        if (value == null) return result;
        if (!(value instanceof Map<?, ?> raw)) throw new IllegalArgumentException("Se esperaba un mapa numerico");
        for (Map.Entry<?, ?> entry : raw.entrySet()) {
            if (!(entry.getKey() instanceof String key) || !(entry.getValue() instanceof Number number)) {
                throw new IllegalArgumentException("Entrada numerica invalida");
            }
            int parsed = number.intValue();
            result.put(UUID.fromString(key), nonNegative ? Math.max(0, parsed) : parsed);
        }
        return result;
    }

    private Map<UUID, Long> parseUuidLongMap(Object value) {
        Map<UUID, Long> result = new HashMap<>();
        if (value == null) return result;
        if (!(value instanceof Map<?, ?> raw)) throw new IllegalArgumentException("Se esperaba un mapa de cooldowns");
        for (Map.Entry<?, ?> entry : raw.entrySet()) {
            if (!(entry.getKey() instanceof String key) || !(entry.getValue() instanceof Number number)) {
                throw new IllegalArgumentException("Cooldown invalido");
            }
            result.put(UUID.fromString(key), number.longValue());
        }
        return result;
    }

    private Map<UUID, String> parseUuidStringMap(Object value) {
        Map<UUID, String> result = new HashMap<>();
        if (value == null) return result;
        if (!(value instanceof Map<?, ?> raw)) throw new IllegalArgumentException("Se esperaba un mapa de estados");
        for (Map.Entry<?, ?> entry : raw.entrySet()) {
            if (!(entry.getKey() instanceof String key) || !(entry.getValue() instanceof String state)) {
                throw new IllegalArgumentException("Estado de trial invalido");
            }
            result.put(UUID.fromString(key), state);
        }
        return result;
    }

    private Map<UUID, List<String>> parseUuidListMap(Object value) {
        Map<UUID, List<String>> result = new HashMap<>();
        if (value == null) return result;
        if (!(value instanceof Map<?, ?> raw)) throw new IllegalArgumentException("Se esperaba un mapa de inventarios");
        for (Map.Entry<?, ?> entry : raw.entrySet()) {
            if (!(entry.getKey() instanceof String key) || !(entry.getValue() instanceof List<?> slots)) {
                throw new IllegalArgumentException("Inventario de trial invalido");
            }
            List<String> parsed = new ArrayList<>();
            for (Object slot : slots) {
                if (!(slot instanceof String text)) throw new IllegalArgumentException("Slot de inventario invalido");
                parsed.add(text);
            }
            result.put(UUID.fromString(key), parsed);
        }
        return result;
    }

    private void normalizeDailyMissions(Map<UUID, DailyMissionState> states) {
        for (DailyMissionState state : states.values()) {
            if (state.missions == null) state.missions = new ArrayList<>();
            if (state.progress == null) state.progress = new HashMap<>();
            if (state.completed == null) state.completed = new ArrayList<>();
            if (state.weeklyContract == null) state.weeklyContract = "";
        }
    }

    private void applyLoadedData(LoadedData loaded) {
        pendingTrialReturns = loaded.pendingTrialReturns;
        welcomeGuideRecipients = loaded.welcomeGuideRecipients;
        trialVictors = loaded.trialVictors;
        vidas = loaded.vidas;
        corazones = loaded.corazones;
        trialStates = loaded.trialStates;
        trialInventories = loaded.trialInventories;
        voluntaryTrialCooldowns = loaded.voluntaryTrialCooldowns;
        dailyMissions = loaded.dailyMissions;
        worldEvent = loaded.worldEvent;
        hardcoreConfigured = loaded.hardcoreConfigured;
        realDay = loaded.realDay;
        highestPlayerExperienceLevel = loaded.highestPlayerExperienceLevel;
        lastObservedWorldDay = -1;
    }

    private void resetState() {
        pendingTrialReturns = new HashSet<>();
        welcomeGuideRecipients = new HashSet<>();
        trialVictors = new HashSet<>();
        vidas = new HashMap<>();
        corazones = new HashMap<>();
        trialStates = new HashMap<>();
        trialInventories = new HashMap<>();
        voluntaryTrialCooldowns = new HashMap<>();
        dailyMissions = new HashMap<>();
        worldEvent = new WorldEventSave();
        hardcoreConfigured = false;
        realDay = 0;
        lastObservedWorldDay = -1;
        highestPlayerExperienceLevel = 0;
    }

    public int getVidas(UUID uuid) {
        return vidas.getOrDefault(uuid, mod.getLivesManager().getDefaultLives());
    }

    public Map<UUID, Integer> getAllVidas() {
        return new HashMap<>(vidas);
    }

    public int getCorazones(UUID uuid) {
        return corazones.getOrDefault(uuid, 0);
    }

    public void setCorazones(UUID uuid, int count) {
        corazones.put(uuid, Math.max(0, count));
        save();
    }

    public String getTrialState(UUID uuid) {
        return trialStates.getOrDefault(uuid, "ALIVE");
    }

    public void setTrialState(UUID uuid, String state) {
        trialStates.put(uuid, state);
        save();
    }

    public boolean hasTrialInventory(UUID uuid) {
        return trialInventories.containsKey(uuid);
    }

    public void saveTrialInventory(UUID uuid, List<ItemStack> slots) {
        List<String> serialized = new ArrayList<>();
        for (ItemStack stack : slots) {
            if (stack == null || stack.isEmpty()) {
                serialized.add("");
            } else {
                try {
                    serialized.add(serializeStack(stack));
                } catch (Exception e) {
                    MCExtremo.LOGGER.warn("No se pudo guardar un slot de inventario del trial para " + uuid, e);
                    serialized.add("");
                }
            }
        }
        trialInventories.put(uuid, serialized);
        save();
    }

    public List<ItemStack> loadTrialInventory(UUID uuid, int expectedSize) {
        List<String> serialized = trialInventories.get(uuid);
        if (serialized == null) return null;

        List<ItemStack> slots = new ArrayList<>();
        for (int i = 0; i < expectedSize; i++) {
            String value = i < serialized.size() ? serialized.get(i) : "";
            if (value == null || value.isBlank()) {
                slots.add(ItemStack.EMPTY);
                continue;
            }
            try {
                slots.add(ItemStack.fromNbt(deserializeStack(value)));
            } catch (Exception e) {
                MCExtremo.LOGGER.warn("No se pudo restaurar un slot de inventario del trial para " + uuid, e);
                slots.add(ItemStack.EMPTY);
            }
        }
        return slots;
    }

    public void clearTrialInventory(UUID uuid) {
        if (trialInventories.remove(uuid) != null) {
            save();
        }
    }

    public long getVoluntaryTrialCooldownUntil(UUID uuid) {
        return voluntaryTrialCooldowns.getOrDefault(uuid, 0L);
    }

    public void setVoluntaryTrialCooldownUntil(UUID uuid, long cooldownUntilMs) {
        voluntaryTrialCooldowns.put(uuid, Math.max(0L, cooldownUntilMs));
        save();
    }

    public void setVidas(UUID uuid, int count) {
        vidas.put(uuid, Math.max(0, count));
        save();
    }

    public boolean isHardcoreConfigured() {
        return hardcoreConfigured;
    }

    public void setHardcoreConfigured(boolean configured) {
        this.hardcoreConfigured = configured;
        save();
    }

    public MinecraftServer getServer() {
        return server;
    }

    public int getRealDay() {
        return realDay;
    }

    public void setRealDay(int day) {
        this.realDay = day;
    }

    public int observeHighestPlayerExperienceLevel(int level) {
        int normalized = Math.max(0, level);
        if (normalized > highestPlayerExperienceLevel) {
            highestPlayerExperienceLevel = normalized;
            save();
        }
        return highestPlayerExperienceLevel;
    }

    public int getHighestPlayerExperienceLevel() {
        return highestPlayerExperienceLevel;
    }

    public int getLastObservedWorldDay() {
        return lastObservedWorldDay;
    }

    public void setLastObservedWorldDay(int day) {
        this.lastObservedWorldDay = day;
    }

    public DailyMissionState getDailyMissionState(UUID uuid) {
        return dailyMissions.get(uuid);
    }

    public void setDailyMissionState(UUID uuid, DailyMissionState state) {
        dailyMissions.put(uuid, state);
        save();
    }

    public Map<UUID, DailyMissionState> getDailyMissions() {
        return dailyMissions;
    }

    public WorldEventSave getWorldEvent() {
        return worldEvent;
    }

    public void setWorldEvent(WorldEventSave worldEvent) {
        this.worldEvent = worldEvent == null ? new WorldEventSave() : worldEvent;
        save();
    }

    public static class DailyMissionState {
        public int day;
        public List<String> missions = new ArrayList<>();
        public Map<String, Integer> progress = new HashMap<>();
        public List<String> completed = new ArrayList<>();
        public boolean dailyRerollUsed;
        public int weeklyWeek = -1;
        public String weeklyContract = "";
        public int weeklyProgress;
        public boolean weeklyCompleted;
    }

    public static class WorldEventSave {
        public String currentEvent;
        public String state = "IDLE";
        public long startTime;
        public long endTime;
        public int ticksRemaining;
        public int threat;
        public Map<String, Integer> regionalThreat = new HashMap<>();
        public String eventWorld;
        public int originX;
        public int originY;
        public int originZ;
        public List<String> temporaryBlocks = new ArrayList<>();
    }

    private static final class LoadedData {
        private Set<UUID> pendingTrialReturns = new HashSet<>();
        private Set<UUID> welcomeGuideRecipients = new HashSet<>();
        private Set<UUID> trialVictors = new HashSet<>();
        private Map<UUID, Integer> vidas = new HashMap<>();
        private Map<UUID, Integer> corazones = new HashMap<>();
        private Map<UUID, String> trialStates = new HashMap<>();
        private Map<UUID, List<String>> trialInventories = new HashMap<>();
        private Map<UUID, Long> voluntaryTrialCooldowns = new HashMap<>();
        private Map<UUID, DailyMissionState> dailyMissions = new HashMap<>();
        private WorldEventSave worldEvent = new WorldEventSave();
        private boolean hardcoreConfigured;
        private int realDay;
        private int highestPlayerExperienceLevel;
    }

    private String serializeStack(ItemStack stack) throws Exception {
        NbtCompound nbt = stack.writeNbt(new NbtCompound());
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        NbtIo.writeCompressed(nbt, output);
        return "base64:" + Base64.getEncoder().encodeToString(output.toByteArray());
    }

    private NbtCompound deserializeStack(String value) throws Exception {
        if (value.startsWith("base64:")) {
            byte[] bytes = Base64.getDecoder().decode(value.substring("base64:".length()));
            return NbtIo.readCompressed(new ByteArrayInputStream(bytes), NbtSizeTracker.ofUnlimitedBytes());
        }
        return StringNbtReader.parse(value);
    }
}
