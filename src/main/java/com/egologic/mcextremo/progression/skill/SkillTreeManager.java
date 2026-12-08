package com.egologic.mcextremo.progression.skill;

import com.egologic.mcextremo.MCExtremo;
import com.egologic.mcextremo.config.ModConfig;
import com.egologic.mcextremo.network.SkillTreeNetworking;
import com.egologic.mcextremo.util.TextUtil;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.projectile.ProjectileUtil;
import net.minecraft.registry.RegistryKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.WorldSavePath;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public class SkillTreeManager {
    public static final int DATA_VERSION = 2;
    private static final UUID HUNTER_MARK_ARMOR_ID = UUID.fromString("7302651e-da38-4928-a9b1-4d99989cbf11");
    private static final int[] SURVIVAL_MILESTONES = {3, 7, 14, 30, 60};

    private final MCExtremo mod;
    private final Gson gson = new GsonBuilder().setPrettyPrinting().create();
    private final Map<UUID, SkillTreeState> states = new HashMap<>();
    private final Map<UUID, MarkedTarget> markedTargets = new HashMap<>();
    private Path dataFile;
    private boolean saveAllowed;

    private record MarkedTarget(RegistryKey<World> world, UUID entityId, UUID hunterId, long expiresAtMs) {
    }

    public static class SkillTreeState {
        public int version = DATA_VERSION;
        public int unspentPoints;
        public Set<String> unlockedNodes = new HashSet<>();
        public String equippedActive;
        public Set<String> awardedMilestones = new HashSet<>();
        public int personalSurvivalDays;
        public int lastSurvivalDay = -1;
        public boolean freeRespecPending;
        public boolean legacyVeteran;
        public long activeCooldownUntilMs;
        public int explorerCharges = 2;
        public long explorerNextChargeAtMs;
        public int lastMasterpieceUpgradeDay = -1;
        public long lastRespecAtMs;

        void normalize() {
            version = DATA_VERSION;
            if (unlockedNodes == null) unlockedNodes = new HashSet<>();
            if (awardedMilestones == null) awardedMilestones = new HashSet<>();
            int legacyNodes = 0;
            for (String id : new HashSet<>(unlockedNodes)) {
                if (Skill.fromId(id) == null && !"base".equals(id)) {
                    unlockedNodes.remove(id);
                    legacyNodes++;
                }
            }
            unlockedNodes.remove("base");
            if (legacyNodes > 0) {
                unspentPoints += legacyNodes;
                freeRespecPending = true;
                legacyVeteran |= legacyNodes >= 20;
                awardedMilestones.add("legacy_object_migration_v1");
            }
            unlockedNodes.add(Skill.ROOT.getId());
            int spent = 0;
            for (String id : unlockedNodes) {
                Skill skill = Skill.fromId(id);
                if (skill != null) spent += skill.getCost();
            }
            int maximum = Math.max(1, ModConfig.get().skillTree.maxPoints);
            unspentPoints = Math.max(0, Math.min(maximum - Math.min(maximum, spent), unspentPoints));
            Skill equipped = Skill.fromId(equippedActive);
            if (equipped == null || !equipped.isActive() || !unlockedNodes.contains(equipped.getId())) equippedActive = null;
            explorerCharges = Math.max(0, Math.min(2, explorerCharges));
        }
    }

    public SkillTreeManager(MCExtremo mod) {
        this.mod = mod;
    }

    public boolean openSession(MinecraftServer server) {
        states.clear();
        markedTargets.clear();
        dataFile = resolveDataFile(server);
        saveAllowed = false;
        try {
            Files.createDirectories(dataFile.getParent());
            if (!Files.exists(dataFile)) {
                saveAllowed = true;
                MCExtremo.LOGGER.info("Nueva sesion de Skill Tree 2.0 en " + dataFile);
                return true;
            }

            JsonElement root = JsonParser.parseString(Files.readString(dataFile));
            if (!root.isJsonObject()) throw new IllegalStateException("skills.json no contiene un objeto");
            Map<UUID, SkillTreeState> loaded = new HashMap<>();
            for (Map.Entry<String, JsonElement> entry : root.getAsJsonObject().entrySet()) {
                UUID uuid = UUID.fromString(entry.getKey());
                SkillTreeState state = entry.getValue().isJsonArray()
                    ? migrateLegacy(entry.getValue().getAsJsonArray())
                    : gson.fromJson(entry.getValue(), SkillTreeState.class);
                if (state == null) throw new IllegalArgumentException("Estado de skills nulo para " + uuid);
                state.normalize();
                loaded.put(uuid, state);
            }
            states.putAll(loaded);
            saveAllowed = true;
            MCExtremo.LOGGER.info("Skill Tree 2.0 cargado: " + states.size() + " jugador(es).");
            return true;
        } catch (Exception e) {
            states.clear();
            MCExtremo.LOGGER.error("No se cargaron skills de " + dataFile + "; el guardado queda bloqueado.", e);
            return false;
        }
    }

    private SkillTreeState migrateLegacy(JsonArray oldSkills) {
        SkillTreeState state = new SkillTreeState();
        int unlocked = 0;
        for (JsonElement element : oldSkills) {
            if (!element.isJsonPrimitive()) continue;
            String id = element.getAsString();
            if (!"base".equals(id) && !"root".equals(id)) unlocked++;
        }
        state.unspentPoints = Math.min(maxPoints(), unlocked);
        state.freeRespecPending = true;
        state.legacyVeteran = unlocked >= 20;
        state.awardedMilestones.add("legacy_migration_v1");
        state.normalize();
        return state;
    }

    public void closeSession() {
        clearMarks(mod.getDataManager().getServer());
        if (saveAllowed) save();
        saveAllowed = false;
        states.clear();
        markedTargets.clear();
        dataFile = null;
    }

    public synchronized void save() {
        if (!saveAllowed || dataFile == null) return;
        try {
            Files.createDirectories(dataFile.getParent());
            Map<String, SkillTreeState> data = new HashMap<>();
            for (Map.Entry<UUID, SkillTreeState> entry : states.entrySet()) {
                data.put(entry.getKey().toString(), entry.getValue());
            }
            Path tmpFile = dataFile.resolveSibling(dataFile.getFileName() + ".tmp");
            Files.writeString(tmpFile, gson.toJson(data));
            try {
                Files.move(tmpFile, dataFile, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (Exception atomicMoveError) {
                MCExtremo.LOGGER.warn("ATOMIC_MOVE no soportado para skills.json, usando fallback: " + atomicMoveError.getMessage());
                Files.move(tmpFile, dataFile, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (Exception e) {
            MCExtremo.LOGGER.error("Error guardando Skill Tree 2.0", e);
        }
    }

    public static Set<UUID> readLegacyTrialVictors(MinecraftServer server) {
        Path path = resolveDataFile(server);
        Set<UUID> victors = new HashSet<>();
        if (!Files.isRegularFile(path)) return victors;
        try {
            for (var entry : JsonParser.parseString(Files.readString(path)).getAsJsonObject().entrySet()) {
                if (!entry.getValue().isJsonObject()) continue;
                var state = entry.getValue().getAsJsonObject();
                if (!(state.get("awardedMilestones") instanceof JsonArray milestones)) continue;
                for (var milestone : milestones) {
                    if (milestone.isJsonPrimitive() && Set.of("revive_trial", "event_trial").contains(milestone.getAsString())) {
                        victors.add(UUID.fromString(entry.getKey()));
                        break;
                    }
                }
            }
        } catch (Exception error) {
            MCExtremo.LOGGER.warn("No se pudieron recuperar todos los logros de Trial de {}", path, error);
        }
        return victors;
    }

    private static Path resolveDataFile(MinecraftServer server) {
        if (server.isDedicated()) {
            return net.fabricmc.loader.api.FabricLoader.getInstance().getConfigDir()
                .resolve("mcextremo").resolve("skills.json");
        }
        return server.getSavePath(WorldSavePath.ROOT).resolve("mcextremo").resolve("skills.json");
    }

    public SkillTreeState getState(UUID uuid) {
        return states.computeIfAbsent(uuid, ignored -> {
            SkillTreeState state = new SkillTreeState();
            state.normalize();
            return state;
        });
    }

    public void onJoin(ServerPlayerEntity player) {
        SkillTreeState state = getState(player.getUuid());
        awardMilestone(player, "onboarding", 3, false);
        if (state.legacyVeteran && state.awardedMilestones.add("legacy_title_announced")) {
            player.sendMessage(TextUtil.literal("&6Veterano de MCExtremo &7- Tu progreso antiguo fue convertido en puntos."), false);
            save();
        }
        applyAllEffects(player);
    }

    public boolean hasSkill(UUID uuid, Skill skill) {
        return getState(uuid).unlockedNodes.contains(skill.getId());
    }

    public boolean canUnlock(UUID uuid, Skill skill) {
        SkillTreeState state = getState(uuid);
        if (skill.isRoot() || state.unlockedNodes.contains(skill.getId())) return false;
        if (skill.getExclusiveWith() != null && hasSkill(uuid, skill.getExclusiveWith())) return false;
        for (Skill other : Skill.values()) {
            if (other.getExclusiveWith() == skill && hasSkill(uuid, other)) return false;
        }
        Skill required = skill.getPrerequisite();
        Skill alternate = skill.getAlternatePrerequisite();
        if (required == null) return true;
        if (alternate != null) return hasSkill(uuid, required) || hasSkill(uuid, alternate);
        return hasSkill(uuid, required);
    }

    public boolean tryUnlockSkill(ServerPlayerEntity player, Skill skill) {
        SkillTreeState state = getState(player.getUuid());
        if (!canUnlock(player.getUuid(), skill)) {
            player.sendMessage(TextUtil.literal("&cNo puedes desbloquear esa habilidad: revisa requisito o eleccion exclusiva."), false);
            openSkillTree(player);
            return false;
        }
        if (state.unspentPoints < skill.getCost()) {
            player.sendMessage(TextUtil.literal("&cNecesitas " + skill.getCost() + " punto(s); tienes " + state.unspentPoints + "."), false);
            openSkillTree(player);
            return false;
        }
        if (getSpentPoints(player.getUuid()) + skill.getCost() > maxPoints()) {
            player.sendMessage(TextUtil.literal("&cAlcanzaste el limite de " + maxPoints() + " puntos invertidos."), false);
            openSkillTree(player);
            return false;
        }
        state.unspentPoints -= skill.getCost();
        state.unlockedNodes.add(skill.getId());
        SkillEffectApplier.applySkill(player, skill);
        save();
        player.sendMessage(TextUtil.literal("&aHabilidad desbloqueada: &e" + strip(skill.getDisplayName())), false);
        openSkillTree(player);
        return true;
    }

    public boolean equipActiveSkill(ServerPlayerEntity player, Skill skill) {
        if (!skill.isActive() || !hasSkill(player.getUuid(), skill)) return false;
        SkillTreeState state = getState(player.getUuid());
        state.equippedActive = skill.getId();
        save();
        player.sendMessage(TextUtil.literal("&aActiva equipada: &e" + strip(skill.getDisplayName()) + " &7(tecla V)"), false);
        openSkillTree(player);
        return true;
    }

    public void useActiveSkill(ServerPlayerEntity player) {
        if (!ModConfig.get().skillTree.activeSkillsEnabled) return;
        SkillTreeState state = getState(player.getUuid());
        Skill active = Skill.fromId(state.equippedActive);
        if (active == null || !active.isActive() || !hasSkill(player.getUuid(), active)) {
            player.sendMessage(TextUtil.literal("&eEquipa una habilidad activa desde el arbol."), true);
            return;
        }

        long now = System.currentTimeMillis();
        refreshExplorerCharges(state, now);
        if (active == Skill.EXPLORER_ACTIVE) {
            if (state.explorerCharges <= 0) {
                player.sendMessage(TextUtil.literal("&cPaso Espectral recarga en " + seconds(state.explorerNextChargeAtMs - now) + "s."), true);
                return;
            }
        } else if (state.activeCooldownUntilMs > now) {
            player.sendMessage(TextUtil.literal("&cHabilidad en cooldown: " + seconds(state.activeCooldownUntilMs - now) + "s."), true);
            return;
        }

        if (!activate(player, active, state, now)) return;
        mod.getDailyMissionManager().onActiveSkillUsed(player);
        if (active == Skill.EXPLORER_ACTIVE) {
            state.explorerCharges--;
            int cooldown = hasSkill(player.getUuid(), Skill.EXPLORER_DASH) ? 28 : 35;
            if (state.explorerNextChargeAtMs <= now) state.explorerNextChargeAtMs = now + cooldown * 1000L;
        } else {
            state.activeCooldownUntilMs = now + activeCooldownSeconds(active) * 1000L;
        }
        save();
    }

    public void reduceActiveCooldown(ServerPlayerEntity player, long millis) {
        SkillTreeState state = getState(player.getUuid());
        state.activeCooldownUntilMs = Math.max(System.currentTimeMillis(), state.activeCooldownUntilMs - Math.max(0L, millis));
    }

    private boolean activate(ServerPlayerEntity player, Skill active, SkillTreeState state, long now) {
        if (active == Skill.VANGUARD_ACTIVE) {
            int amplifier = hasSkill(player.getUuid(), Skill.VANGUARD_TAUNT_ADV) ? 1 : 0;
            player.addStatusEffect(new StatusEffectInstance(StatusEffects.RESISTANCE, 8 * 20, amplifier, false, true));
            for (HostileEntity hostile : player.getWorld().getEntitiesByClass(HostileEntity.class, player.getBoundingBox().expand(12), Entity::isAlive)) {
                hostile.setTarget(player);
            }
        } else if (active == Skill.FURY_ACTIVE) {
            player.addStatusEffect(new StatusEffectInstance(StatusEffects.STRENGTH, 10 * 20, 0, false, true));
            player.addStatusEffect(new StatusEffectInstance(StatusEffects.SPEED, 10 * 20, 0, false, true));
            player.addStatusEffect(new StatusEffectInstance(StatusEffects.HUNGER, 10 * 20, 0, false, false));
        } else if (active == Skill.HUNTER_ACTIVE) {
            LivingEntity target = findLookTarget(player, 32.0);
            if (target == null) {
                player.sendMessage(TextUtil.literal("&cNo hay una presa valida en tu mira."), true);
                return false;
            }
            markTarget(player, target, now + 12_000L);
        } else if (active == Skill.EXPLORER_ACTIVE) {
            Vec3d look = player.getRotationVec(1.0f).normalize();
            player.setVelocity(look.x * 1.25, Math.max(0.35, look.y * 0.8 + 0.25), look.z * 1.25);
            player.velocityModified = true;
            player.fallDistance = 0.0f;
            player.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOW_FALLING, 4 * 20, 0, false, true));
            if (hasSkill(player.getUuid(), Skill.EXPLORER_FALL_ADV)) {
                player.removeStatusEffect(StatusEffects.SLOWNESS);
                player.removeStatusEffect(StatusEffects.LEVITATION);
            }
            if (hasSkill(player.getUuid(), Skill.EXPLORER_DASH_ADV)) {
                player.addStatusEffect(new StatusEffectInstance(StatusEffects.SPEED, 4 * 20, 0, false, true));
            }
        } else if (active == Skill.ARTIFICER_ACTIVE) {
            player.addStatusEffect(new StatusEffectInstance(StatusEffects.HASTE, 12 * 20, 1, false, true));
            player.addStatusEffect(new StatusEffectInstance(StatusEffects.STRENGTH, 12 * 20, 0, false, true));
        } else if (active == Skill.GUARDIAN_ACTIVE) {
            for (ServerPlayerEntity ally : player.getServerWorld().getPlayers(ally -> ally.isAlive()
                && ally.squaredDistanceTo(player) <= 100.0)) {
                ally.addStatusEffect(new StatusEffectInstance(StatusEffects.REGENERATION, 10 * 20, 0, false, true));
                ally.addStatusEffect(new StatusEffectInstance(StatusEffects.ABSORPTION, 10 * 20, 0, false, true));
                if (hasSkill(player.getUuid(), Skill.GUARDIAN_WARD_ADV)) {
                    ally.addStatusEffect(new StatusEffectInstance(StatusEffects.RESISTANCE, 6 * 20, 0, false, true));
                }
                if (hasSkill(player.getUuid(), Skill.GUARDIAN_HEAL_ADV)) {
                    ally.heal(2.0f);
                }
            }
        }
        player.getWorld().playSound(null, player.getBlockPos(), net.minecraft.sound.SoundEvents.BLOCK_BEACON_ACTIVATE,
            net.minecraft.sound.SoundCategory.PLAYERS, 0.8f, 1.1f);
        player.sendMessage(TextUtil.literal("&6Activa: &e" + strip(active.getDisplayName())), true);
        return true;
    }

    private LivingEntity findLookTarget(ServerPlayerEntity player, double range) {
        Vec3d start = player.getEyePos();
        Vec3d end = start.add(player.getRotationVec(1.0f).multiply(range));
        Box box = player.getBoundingBox().stretch(player.getRotationVec(1.0f).multiply(range)).expand(1.0);
        EntityHitResult hit = ProjectileUtil.raycast(player, start, end, box,
            entity -> entity instanceof LivingEntity living && living.isAlive() && entity != player, range * range);
        return hit != null && hit.getEntity() instanceof LivingEntity living ? living : null;
    }

    private void markTarget(ServerPlayerEntity hunter, LivingEntity target, long expiresAt) {
        var armor = target.getAttributeInstance(EntityAttributes.GENERIC_ARMOR);
        if (armor != null) {
            armor.removeModifier(HUNTER_MARK_ARMOR_ID);
            armor.addTemporaryModifier(new EntityAttributeModifier(HUNTER_MARK_ARMOR_ID, "mcextremo_hunter_mark", -4.0,
                EntityAttributeModifier.Operation.ADDITION));
        }
        target.addStatusEffect(new StatusEffectInstance(StatusEffects.GLOWING, 12 * 20, 0, false, true));
        markedTargets.put(target.getUuid(), new MarkedTarget(target.getWorld().getRegistryKey(), target.getUuid(), hunter.getUuid(), expiresAt));
        hunter.sendMessage(TextUtil.literal("&aPresa marcada: &e" + target.getName().getString()), true);
    }

    public void tick(MinecraftServer server) {
        long now = System.currentTimeMillis();
        for (var iterator = markedTargets.entrySet().iterator(); iterator.hasNext();) {
            MarkedTarget mark = iterator.next().getValue();
            ServerWorld world = server.getWorld(mark.world());
            Entity entity = world == null ? null : world.getEntity(mark.entityId());
            if (now < mark.expiresAtMs() && entity instanceof LivingEntity living && living.isAlive()) continue;
            removeMarkModifier(entity);
            if (entity instanceof LivingEntity living && !living.isAlive()) {
                ServerPlayerEntity hunter = server.getPlayerManager().getPlayer(mark.hunterId());
                if (hunter != null && hasSkill(hunter.getUuid(), Skill.HUNTER_CAPSTONE)) {
                    getState(hunter.getUuid()).activeCooldownUntilMs = Math.min(
                        getState(hunter.getUuid()).activeCooldownUntilMs, now + 30_000L);
                }
            }
            iterator.remove();
        }
    }

    private void clearMarks(MinecraftServer server) {
        if (server == null) return;
        for (MarkedTarget mark : markedTargets.values()) {
            ServerWorld world = server.getWorld(mark.world());
            removeMarkModifier(world == null ? null : world.getEntity(mark.entityId()));
        }
    }

    private void removeMarkModifier(Entity entity) {
        if (!(entity instanceof LivingEntity living)) return;
        var armor = living.getAttributeInstance(EntityAttributes.GENERIC_ARMOR);
        if (armor != null) armor.removeModifier(HUNTER_MARK_ARMOR_ID);
    }

    public boolean awardMilestone(ServerPlayerEntity player, String id, int points) {
        return awardMilestone(player, id, points, true);
    }

    private boolean awardMilestone(ServerPlayerEntity player, String id, int points, boolean announce) {
        SkillTreeState state = getState(player.getUuid());
        if (!state.awardedMilestones.add(id)) return false;
        int before = state.unspentPoints;
        int capacity = Math.max(0, maxPoints() - getSpentPoints(player.getUuid()));
        state.unspentPoints = Math.min(capacity, state.unspentPoints + Math.max(0, points));
        save();
        if (announce && state.unspentPoints > before) {
            player.sendMessage(TextUtil.literal("&dPunto de habilidad: &e+" + (state.unspentPoints - before)
                + " &7(" + state.unspentPoints + "/" + maxPoints() + ")"), false);
        }
        return true;
    }

    public void recordHordeVictory(ServerPlayerEntity player, int day) {
        String tier = day < 15 ? "mini" : day < 35 ? "normal" : day < 65 ? "grande" : day < 100 ? "masiva" : "extrema";
        awardMilestone(player, "horde_" + tier, 1);
    }

    public void recordReviveTrialVictory(ServerPlayerEntity player) {
        awardMilestone(player, "revive_trial", 2);
    }

    public void recordEventTrialVictory(ServerPlayerEntity player) {
        awardMilestone(player, "event_trial", 3);
    }

    public void recordDungeonTrialVictory(ServerPlayerEntity player) {
        awardMilestone(player, "dungeon_trial", 3);
    }

    public void recordWorldEventVictory(ServerPlayerEntity player, String eventId) {
        awardMilestone(player, "world_event_" + eventId.toLowerCase(), 1);
    }

    public void recordSurvivedDay(ServerPlayerEntity player, int realDay) {
        SkillTreeState state = getState(player.getUuid());
        if (state.lastSurvivalDay == realDay) return;
        state.lastSurvivalDay = realDay;
        state.personalSurvivalDays++;
        for (int milestone : SURVIVAL_MILESTONES) {
            if (state.personalSurvivalDays >= milestone) {
                awardMilestone(player, "survival_days_" + milestone, 1);
            }
        }
        save();
    }

    public boolean respec(ServerPlayerEntity player) {
        SkillTreeState state = getState(player.getUuid());
        int total = Math.min(maxPoints(), state.unspentPoints + getSpentPoints(player.getUuid()));
        if (!state.freeRespecPending) {
            long cooldown = Math.max(0, ModConfig.get().skillTree.respecCooldownMinutes) * 60_000L;
            long remaining = state.lastRespecAtMs + cooldown - System.currentTimeMillis();
            if (remaining > 0L) {
                player.sendMessage(TextUtil.literal("&cPodras reconfigurar en " + seconds(remaining) + "s."), false);
                return false;
            }
            int cost = ModConfig.get().skillTree.respecExperienceLevels;
            if (player.experienceLevel < cost) {
                player.sendMessage(TextUtil.literal("&cNecesitas " + cost + " niveles para reconfigurar."), false);
                return false;
            }
            player.addExperienceLevels(-cost);
        }
        SkillEffectApplier.removeAllModifiers(player);
        state.unlockedNodes.clear();
        state.unlockedNodes.add(Skill.ROOT.getId());
        state.unspentPoints = total;
        state.equippedActive = null;
        state.activeCooldownUntilMs = 0L;
        state.freeRespecPending = false;
        state.lastRespecAtMs = System.currentTimeMillis();
        save();
        player.sendMessage(TextUtil.literal("&aArbol reconfigurado. &e" + total + " puntos disponibles."), false);
        openSkillTree(player);
        return true;
    }

    public void resetSkills(ServerPlayerEntity player) {
        SkillTreeState state = getState(player.getUuid());
        state.freeRespecPending = true;
        respec(player);
    }

    public int getSpentPoints(UUID uuid) {
        int total = 0;
        for (String id : getState(uuid).unlockedNodes) {
            Skill skill = Skill.fromId(id);
            if (skill != null) total += skill.getCost();
        }
        return total;
    }

    public int getUpgradeCost(ServerPlayerEntity player, int baseCost) {
        int cost = Math.max(1, baseCost);
        if (hasSkill(player.getUuid(), Skill.ARTIFICER_ENTRY)) cost = Math.max(1, cost - 1);
        SkillTreeState state = getState(player.getUuid());
        int day = mod.getDataManager().getRealDay();
        if (hasSkill(player.getUuid(), Skill.ARTIFICER_CAPSTONE) && state.lastMasterpieceUpgradeDay != day) {
            cost = Math.max(1, (int) Math.ceil(cost * 0.5));
        }
        return cost;
    }

    public void recordEquipmentUpgrade(ServerPlayerEntity player) {
        if (!hasSkill(player.getUuid(), Skill.ARTIFICER_CAPSTONE)) return;
        getState(player.getUuid()).lastMasterpieceUpgradeDay = mod.getDataManager().getRealDay();
        save();
    }

    public Set<String> getUnlockedSkills(UUID uuid) {
        return Collections.unmodifiableSet(getState(uuid).unlockedNodes);
    }

    public void applyAllEffects(ServerPlayerEntity player) {
        SkillEffectApplier.removeAllModifiers(player);
        for (String skillId : getState(player.getUuid()).unlockedNodes) {
            Skill skill = Skill.fromId(skillId);
            if (skill != null) SkillEffectApplier.applySkill(player, skill);
        }
    }

    public void openSkillTree(ServerPlayerEntity player) {
        if (!SkillTreeNetworking.sendSkillTree(player, this)) {
            player.sendMessage(Text.literal("\u00A7cEl cliente MCExtremo es necesario para abrir Skill Tree 2.0."), false);
        }
    }

    public MCExtremo getMod() { return mod; }

    public int maxPoints() {
        return Math.max(1, ModConfig.get().skillTree.maxPoints);
    }

    private int activeCooldownSeconds(Skill skill) {
        return switch (skill) {
            case VANGUARD_ACTIVE -> 75;
            case FURY_ACTIVE, ARTIFICER_ACTIVE -> 90;
            case HUNTER_ACTIVE -> 60;
            case GUARDIAN_ACTIVE -> 120;
            default -> 35;
        };
    }

    private void refreshExplorerCharges(SkillTreeState state, long now) {
        int maxCharges = state.unlockedNodes.contains(Skill.EXPLORER_CAPSTONE.getId()) ? 2 : 1;
        state.explorerCharges = Math.min(maxCharges, state.explorerCharges);
        if (state.explorerCharges >= maxCharges || state.explorerNextChargeAtMs <= 0L) return;
        int cooldown = state.unlockedNodes.contains(Skill.EXPLORER_DASH.getId()) ? 28 : 35;
        while (state.explorerCharges < maxCharges && now >= state.explorerNextChargeAtMs) {
            state.explorerCharges++;
            state.explorerNextChargeAtMs += cooldown * 1000L;
        }
        if (state.explorerCharges >= maxCharges) state.explorerNextChargeAtMs = 0L;
    }

    private int seconds(long millis) {
        return (int) Math.max(1L, (millis + 999L) / 1000L);
    }

    private String strip(String text) {
        return text.replaceAll("\u00A7.", "");
    }
}
