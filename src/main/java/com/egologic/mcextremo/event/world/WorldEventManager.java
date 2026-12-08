package com.egologic.mcextremo.event.world;

import com.egologic.mcextremo.MCExtremo;
import com.egologic.mcextremo.content.entity.ModEntities;
import com.egologic.mcextremo.trial.visual.TrialMobAppearance;
import com.egologic.mcextremo.config.ModConfig;
import com.egologic.mcextremo.util.TextUtil;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LightningEntity;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.mob.WitherSkeletonEntity;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.Registries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.world.Heightmap;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import com.egologic.mcextremo.data.DataManager;
import com.egologic.mcextremo.network.WorldEventVisualNetworking;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.ItemStack;

/** Server-authoritative director for regional encounters, global events and world threat. */
public class WorldEventManager {
    private static final String EVENT_MOB_TAG = "mcextremo_world_event";
    private static final int FORCED_COUNTDOWN_TICKS = 10 * 20;

    private final MCExtremo mod;
    private final Map<UUID, Integer> pvpKills = new HashMap<>();
    private final Map<String, Integer> regionalThreat = new HashMap<>();
    private final Set<UUID> participants = new HashSet<>();
    private final Set<UUID> eventMobs = new HashSet<>();
    private final Set<String> temporaryBlocks = new HashSet<>();
    private final Set<UUID> fallenParticipants = new HashSet<>();

    private WorldEventState state = WorldEventState.IDLE;
    private WorldEventType currentEvent;
    private RegistryKey<net.minecraft.world.World> eventWorld;
    private BlockPos origin;
    private int timerTicks;
    private int checkTicks;
    private int cooldownTicks;
    private int objectiveProgress;
    private int objectiveRequired;
    private int globalThreat;
    private int groupZombieKills;
    private boolean restored;
    private boolean stormStarted;

    public WorldEventManager(MCExtremo mod) {
        this.mod = mod;
    }

    public void tick(MinecraftServer server) {
        if (!ModConfig.get().eventosMundo.activado) return;
        restoreIfNeeded(server);
        switch (state) {
            case IDLE -> tickIdle(server);
            case COUNTDOWN -> tickCountdown(server);
            case ACTIVE -> tickActive(server);
            case COOLDOWN -> {
                if (--cooldownTicks <= 0) {
                    state = WorldEventState.IDLE;
                    currentEvent = null;
                    persist();
                }
            }
        }
    }

    public enum StartStatus {
        STARTED, SESSION_UNAVAILABLE, SYSTEM_DISABLED, UNKNOWN_TYPE, ALREADY_RUNNING,
        NO_PLAYERS, NO_WORLD, TYPE_DISABLED, NIGHT_REQUIRED, THREAT_REQUIRED, PVP_REQUIRED
    }

    public record StartResult(StartStatus status, WorldEventType type, String message) {
        public boolean started() { return status == StartStatus.STARTED; }
    }

    public boolean forceStart(MinecraftServer server, String typeName) {
        return forceStart(server, typeName, false).started();
    }

    /** Administrative requests may bypass timing/progression, but still need an enabled, runnable event. */
    public StartResult forceStart(MinecraftServer server, String typeName, boolean ignoreConditions) {
        WorldEventType type = parseType(typeName);
        if (type == null) return new StartResult(StartStatus.UNKNOWN_TYPE, null,
            "Tipo de evento desconocido: " + typeName + ". Usa Tab para ver los tipos disponibles.");
        if (!mod.isServerSessionReady(server)) return new StartResult(StartStatus.SESSION_UNAVAILABLE, type,
            "La sesion del mundo todavia no esta lista. Revisa el log del servidor.");
        if (!ModConfig.get().eventosMundo.activado) return new StartResult(StartStatus.SYSTEM_DISABLED, type,
            "Los eventos mundiales estan desactivados. Activalos con /mce config set eventosMundo.activado true.");
        // Load persisted threat and interrupted-event cleanup before a command starts a new countdown.
        restoreIfNeeded(server);
        if (state == WorldEventState.ACTIVE || state == WorldEventState.COUNTDOWN) {
            return new StartResult(StartStatus.ALREADY_RUNNING, type,
                "Ya hay un evento activo o en cuenta regresiva: " + currentEvent.displayName + ". Usa /mce event status o /mce event stop.");
        }
        if (eligiblePlayers(server).isEmpty()) return new StartResult(StartStatus.NO_PLAYERS, type,
            "No hay jugadores vivos disponibles fuera de Trials. Sal de la prueba antes de iniciar un evento mundial.");
        ServerWorld world = selectEventWorld(server, type);
        if (world == null) return new StartResult(StartStatus.NO_WORLD, type, "No se encontro un mundo disponible para el evento.");
        StartResult blocked = availabilityProblem(type, world, ignoreConditions);
        if (blocked != null) return blocked;
        startCountdown(server, type, world, chooseOrigin(server, world), FORCED_COUNTDOWN_TICKS);
        return new StartResult(StartStatus.STARTED, type,
            "Evento mundial programado: " + type.commandName() + ". Comienza en 10 segundos."
                + (ignoreConditions ? " Se omitieron los requisitos de horario y Amenaza." : ""));
    }

    public boolean stop(MinecraftServer server) {
        if (!mod.isServerSessionReady(server)) return false;
        restoreIfNeeded(server);
        if (state != WorldEventState.ACTIVE && state != WorldEventState.COUNTDOWN) return false;
        cleanupRuntime(server);
        WorldEventVisualNetworking.broadcast(server, false);
        enterCooldown(20 * 60);
        persist();
        broadcast(server, "&cEvento mundial cancelado. El terreno temporal fue restaurado.");
        return true;
    }

    public void endSession(MinecraftServer server) {
        if (state == WorldEventState.ACTIVE || state == WorldEventState.COUNTDOWN) {
            cleanupRuntime(server);
            enterCooldown(20 * 60);
            if (restored) persist();
        }
        resetRuntime();
    }

    public void resetSession() {
        resetRuntime();
    }

    public String status() {
        String base = currentEvent == null ? state.name() : state.name() + " - " + currentEvent.displayName
            + " (" + Math.max(0, timerTicks / 20) + "s)";
        MinecraftServer server = mod.getDataManager().getServer();
        String time = server == null ? "" : Math.floorMod(server.getOverworld().getTimeOfDay(), 24000L) >= 13000L ? " | Noche" : " | Dia";
        return base + " | Amenaza " + globalThreat + "/100" + time
            + (ModConfig.get().eventosMundo.activado ? "" : " | Sistema desactivado");
    }

    public String scoreboardStatus() {
        if (currentEvent == null || state == WorldEventState.IDLE) return "Sin evento activo";
        return switch (state) {
            case COUNTDOWN -> currentEvent.displayName + " en " + Math.max(1, timerTicks / 20) + "s";
            case ACTIVE -> currentEvent.displayName + objectiveSuffix();
            case COOLDOWN -> "Proximo evento en preparacion";
            case IDLE -> "Sin evento activo";
        };
    }

    public int getThreat() {
        return globalThreat;
    }

    public String getThreatTier() {
        if (globalThreat >= 80) return "Cataclismo";
        if (globalThreat >= 60) return "Critica";
        if (globalThreat >= 35) return "Alta";
        if (globalThreat >= 15) return "Inestable";
        return "Controlada";
    }

    public boolean isActive(WorldEventType type) {
        return state == WorldEventState.ACTIVE && currentEvent == type;
    }

    public void onPvpKill(ServerPlayerEntity killer) {
        if (!isActive(WorldEventType.HORA_DE_CAZA)) return;
        pvpKills.merge(killer.getUuid(), 1, Integer::sum);
        mod.getRewardManager().giveFragments(killer, 5);
    }

    public void onZombieKilled(ServerPlayerEntity killer) {
        onMobKilled(killer, null);
    }

    public void onMobKilled(ServerPlayerEntity killer, Entity killed) {
        if (state != WorldEventState.ACTIVE) return;
        if (currentEvent == WorldEventType.LUNA_CORRUPTA && (killed == null || killed.getType() == EntityType.ZOMBIE)) {
            groupZombieKills++;
            objectiveProgress = groupZombieKills;
            if (killer.getRandom().nextFloat() < 0.20f) mod.getRewardManager().giveFragments(killer, 1);
        }
        if (killed != null && killed.getCommandTags().contains(EVENT_MOB_TAG) && eventMobs.remove(killed.getUuid())) {
            objectiveProgress++;
        }
        if (currentEvent == WorldEventType.CACERIA_DEL_HERALDO && killed instanceof WitherSkeletonEntity) {
            objectiveProgress = objectiveRequired;
        }
        if (objectiveRequired > 0 && objectiveProgress >= objectiveRequired) {
            finishEvent(killer.getServer(), true);
        }
    }

    public void onPlayerDeath(ServerPlayerEntity player) {
        if (state == WorldEventState.ACTIVE && participants.contains(player.getUuid())) {
            fallenParticipants.add(player.getUuid());
        }
    }

    private void tickIdle(MinecraftServer server) {
        if (cooldownTicks > 0) {
            cooldownTicks--;
            return;
        }
        if (++checkTicks < ModConfig.get().eventosMundo.checkCadaMinutos * 60 * 20) return;
        checkTicks = 0;
        if (eligiblePlayers(server).isEmpty()) return;
        ServerWorld overworld = server.getOverworld();
        if (mod.getZombieManager().getDay(overworld) < ModConfig.get().eventosMundo.diaMinimoAutomatico) return;
        if (overworld.random.nextFloat() > ModConfig.get().eventosMundo.probabilidadEvento) return;
        List<WorldEventType> available = availableEvents(overworld);
        if (available.isEmpty()) return;
        WorldEventType selected = weightedEvent(overworld, available);
        ServerWorld eventLevel = selectEventWorld(server, selected);
        if (eventLevel == null) return;
        startCountdown(server, selected, eventLevel, chooseOrigin(server, eventLevel),
            ModConfig.get().eventosMundo.cuentaRegresivaMinutos * 60 * 20);
    }

    private void tickCountdown(MinecraftServer server) {
        timerTicks--;
        if (timerTicks % (60 * 20) == 0 || timerTicks == 10 * 20 || timerTicks == 5 * 20) {
            broadcast(server, "&5" + currentEvent.displayName + " &7inicia en &e" + Math.max(1, timerTicks / 20) + "s&7.");
            persist();
        }
        if (timerTicks <= 0) startActive(server);
    }

    private void tickActive(MinecraftServer server) {
        ServerWorld world = getEventWorld(server);
        if (world == null) {
            finishEvent(server, false);
            return;
        }
        timerTicks--;
        pruneEventMobs(world);
        refreshParticipants(server, world);
        if (participants.isEmpty()) {
            finishEvent(server, false);
            return;
        }

        if (!stormStarted && currentEvent == WorldEventType.TORMENTA_DE_HORDA) {
            stormStarted = true;
            for (ServerPlayerEntity player : participantPlayers(server)) mod.getZombieHordeManager().forceStartHorde(player, threatMobMultiplier());
        }
        if (stormStarted && currentEvent == WorldEventType.TORMENTA_DE_HORDA
            && timerTicks < currentEvent.durationTicks - 5 * 20
            && participantPlayers(server).stream().noneMatch(player -> mod.getZombieHordeManager().isHordeActive(player.getUuid()))) {
            finishEvent(server, true);
            return;
        }
        if (currentEvent == WorldEventType.ECLIPSE_SANGRIENTO || currentEvent == WorldEventType.LUNA_CORRUPTA) {
            applyAtmosphere(server);
        }
        if (currentEvent == WorldEventType.ECLIPSE_SANGRIENTO && timerTicks % (60 * 20) == 0) {
            spawnEclipseReinforcements(server, world);
        }
        if (currentEvent == WorldEventType.LUNA_CORRUPTA && timerTicks % (45 * 20) == 0) {
            corrodeParticipantEquipment(server);
        }
        if (currentEvent == WorldEventType.HORA_DE_CAZA && timerTicks % 40 == 0) {
            for (ServerPlayerEntity player : participantPlayers(server)) {
                player.addStatusEffect(new StatusEffectInstance(StatusEffects.STRENGTH, 20 * 4, 0, false, true));
            }
        }
        if (currentEvent == WorldEventType.LLUVIA_DE_FRAGMENTOS && timerTicks % (30 * 20) == 0
            && anyParticipantNear(server, world, origin, ModConfig.get().eventosMundo.radioEventoRegional)) {
            objectiveProgress++;
            world.spawnParticles(ParticleTypes.END_ROD, origin.getX() + 0.5, origin.getY() + 8.0, origin.getZ() + 0.5,
                32, 12.0, 5.0, 12.0, 0.08);
        }
        if (timerTicks % 40 == 0) updateActionBars(server);
        if (timerTicks % (60 * 20) == 0) persist();
        if (objectiveRequired > 0 && objectiveProgress >= objectiveRequired) {
            finishEvent(server, true);
        } else if (timerTicks <= 0) {
            finishEvent(server, isSurvivalEvent() || objectiveRequired == 0);
        }
    }

    private void startCountdown(MinecraftServer server, WorldEventType type, ServerWorld world, BlockPos eventOrigin, int countdown) {
        cleanupRuntime(server);
        state = WorldEventState.COUNTDOWN;
        currentEvent = type;
        eventWorld = world.getRegistryKey();
        origin = eventOrigin;
        timerTicks = countdown;
        objectiveProgress = 0;
        objectiveRequired = scaledObjective(type, server.getPlayerManager().getPlayerList().size());
        stormStarted = false;
        participants.clear();
        fallenParticipants.clear();
        persist();
        String location = type.regional ? " &7cerca de &e" + origin.getX() + ", " + origin.getZ() : "";
        broadcast(server, "&5Se detecto &d" + type.displayName + location + "&7. Preparate.");
    }

    private void startActive(MinecraftServer server) {
        ServerWorld world = getEventWorld(server);
        if (world == null) {
            enterCooldown(20 * 60);
            return;
        }
        state = WorldEventState.ACTIVE;
        timerTicks = currentEvent.durationTicks;
        refreshParticipants(server, world);
        buildTemporarySite(world);
        spawnEventForces(server, world);
        WorldEventVisualNetworking.broadcast(server, currentEvent == WorldEventType.ECLIPSE_SANGRIENTO);
        persist();
        broadcast(server, "&5&l" + currentEvent.displayName + " &7ha comenzado. " + objectiveText());
        if (currentEvent == WorldEventType.LUNA_CORRUPTA) {
            for (ServerPlayerEntity player : participantPlayers(server)) {
                player.sendMessage(Text.literal("§5La Luna corrupta desgastará tu armadura y el equipo en tus manos cada 45 segundos."), true);
            }
        }
        for (ServerPlayerEntity player : participantPlayers(server)) {
            player.playSound(SoundEvents.ENTITY_ENDER_DRAGON_GROWL, SoundCategory.HOSTILE, 1.0f, 0.75f);
            player.networkHandler.sendPacket(new net.minecraft.network.packet.s2c.play.TitleS2CPacket(TextUtil.literal("&5" + currentEvent.displayName)));
        }
    }

    private void spawnEventForces(MinecraftServer server, ServerWorld world) {
        int count = Math.min(currentEvent.regional ? ModConfig.get().eventosMundo.maxMobsRegional : ModConfig.get().eventosMundo.maxMobsGlobal,
            Math.max(1, (int) Math.ceil(objectiveRequired * threatMobMultiplier())));
        switch (currentEvent) {
            case ECLIPSE_SANGRIENTO -> {
                int eclipseCount = Math.min(ModConfig.get().eventosMundo.maxMobsGlobal,
                    Math.max(6, participantPlayers(world.getServer()).size() * 4));
                spawnMixed(world, eclipseCount, EntityType.ZOMBIE, EntityType.SKELETON, EntityType.SPIDER,
                    EntityType.HUSK, EntityType.CREEPER);
            }
            case BRECHA_DEL_VACIO -> spawnMixed(world, count, EntityType.ZOMBIE, EntityType.SKELETON, ModEntities.TRIAL_WEAVER);
            case ASEDIO_DEL_REFUGIO -> spawnMixed(world, count, EntityType.PILLAGER, EntityType.PILLAGER,
                EntityType.VINDICATOR, EntityType.ZOMBIE, EntityType.ZOMBIE, EntityType.RAVAGER);
            case CACERIA_DEL_HERALDO -> spawnHerald(world);
            case INVASION_INFERNAL -> spawnMixed(world, count, EntityType.BLAZE, EntityType.MAGMA_CUBE, EntityType.WITHER_SKELETON);
            case CONVERGENCIA_DEL_END -> spawnMixed(world, count, EntityType.SHULKER, EntityType.ENDERMAN, EntityType.SKELETON);
            default -> {
            }
        }
        if (!eventMobs.isEmpty() && currentEvent.baseObjective > 0 && currentEvent != WorldEventType.CACERIA_DEL_HERALDO) {
            objectiveRequired = eventMobs.size();
        }
    }

    @SafeVarargs
    private final void spawnMixed(ServerWorld world, int count, EntityType<? extends MobEntity>... types) {
        for (int i = 0; i < count; i++) {
            EntityType<? extends MobEntity> type = types[i % types.length];
            MobEntity mob = type.create(world);
            if (mob == null) continue;
            BlockPos anchor = origin;
            if (!currentEvent.regional) {
                List<ServerPlayerEntity> localPlayers = participantPlayers(world.getServer()).stream()
                    .filter(player -> player.getWorld() == world).toList();
                if (!localPlayers.isEmpty()) anchor = localPlayers.get(i % localPlayers.size()).getBlockPos();
            }
            BlockPos pos = findSpawn(world, anchor, 12 + (i % 4) * 5);
            mob.refreshPositionAndAngles(pos, world.random.nextFloat() * 360.0f, 0.0f);
            prepareEventMob(mob, false);
            world.spawnEntity(mob);
            eventMobs.add(mob.getUuid());
        }
    }

    private void spawnHerald(ServerWorld world) {
        WitherSkeletonEntity herald = EntityType.WITHER_SKELETON.create(world);
        if (herald == null) return;
        herald.refreshPositionAndAngles(origin.up(), 0.0f, 0.0f);
        herald.setCustomName(TextUtil.literal("&5&lHeraldo de la Convergencia"));
        herald.setCustomNameVisible(true);
        prepareEventMob(herald, true);
        var health = herald.getAttributeInstance(EntityAttributes.GENERIC_MAX_HEALTH);
        if (health != null) health.setBaseValue(120.0 + globalThreat * 1.2);
        var damage = herald.getAttributeInstance(EntityAttributes.GENERIC_ATTACK_DAMAGE);
        if (damage != null) damage.setBaseValue(8.0 + globalThreat * 0.04);
        herald.setHealth(herald.getMaxHealth());
        world.spawnEntity(herald);
        eventMobs.add(herald.getUuid());
        objectiveRequired = 1;
        cosmeticLightning(world, origin);
    }

    private void prepareEventMob(MobEntity mob, boolean elite) {
        TrialMobAppearance.apply(mob, 1 + globalThreat / 25, elite);
        mob.addCommandTag(EVENT_MOB_TAG);
        mob.setPersistent();
        mob.addStatusEffect(new StatusEffectInstance(StatusEffects.GLOWING, currentEvent.durationTicks, 0, false, false));
        int amplifier = globalThreat >= 70 ? 1 : 0;
        mob.addStatusEffect(new StatusEffectInstance(StatusEffects.STRENGTH, currentEvent.durationTicks, amplifier, false, false));
        if (globalThreat >= 35 || elite) mob.addStatusEffect(new StatusEffectInstance(StatusEffects.SPEED, currentEvent.durationTicks, 0, false, false));
        if (currentEvent == WorldEventType.ECLIPSE_SANGRIENTO) {
            var attack = mob.getAttributeInstance(EntityAttributes.GENERIC_ATTACK_DAMAGE);
            if (attack != null) attack.setBaseValue(attack.getBaseValue() * 1.35);
            mob.addStatusEffect(new StatusEffectInstance(StatusEffects.STRENGTH, currentEvent.durationTicks, 1, false, false));
            mob.addStatusEffect(new StatusEffectInstance(StatusEffects.SPEED, currentEvent.durationTicks, 0, false, false));
        }
        ServerPlayerEntity target = nearestParticipant(mob);
        if (target != null) mob.setTarget(target);
    }

    private void finishEvent(MinecraftServer server, boolean success) {
        if (state != WorldEventState.ACTIVE && state != WorldEventState.COUNTDOWN) return;
        WorldEventType finished = currentEvent;
        Set<UUID> rewarded = new HashSet<>(participants);
        int fallenCount = fallenParticipants.size();
        cleanupRuntime(server);
        WorldEventVisualNetworking.broadcast(server, false);
        if (success) {
            adjustThreat(-Math.max(2, ModConfig.get().eventosMundo.amenazaReducidaVictoria - fallenCount));
            for (UUID uuid : rewarded) {
                ServerPlayerEntity player = server.getPlayerManager().getPlayer(uuid);
                if (player == null) continue;
                mod.getRewardManager().giveFragments(player, finished.fragmentReward + Math.min(4, globalThreat / 20));
                mod.getDailyMissionManager().onWorldEventSurvived(player);
                if (mod.getSkillTreeManager() != null) mod.getSkillTreeManager().recordWorldEventVictory(player, finished.name());
            }
            if (finished == WorldEventType.HORA_DE_CAZA && !pvpKills.isEmpty()) rewardPvpWinner(server);
            broadcast(server, "&aEvento superado: &e" + finished.displayName + "&a. La Amenaza descendio a &e" + globalThreat + "&a.");
        } else {
            adjustThreat(ModConfig.get().eventosMundo.amenazaPorFallo + Math.min(6, fallenCount * 2));
            broadcast(server, "&cEl evento se perdio: &e" + finished.displayName + "&c. La Amenaza aumento a &4" + globalThreat + "&c.");
        }
        enterCooldown(ModConfig.get().eventosMundo.cooldownEntreEventosMinutos * 60 * 20);
        persist();
    }

    private void rewardPvpWinner(MinecraftServer server) {
        UUID top = pvpKills.entrySet().stream().max(Comparator.comparingInt(Map.Entry::getValue)).map(Map.Entry::getKey).orElse(null);
        ServerPlayerEntity winner = top == null ? null : server.getPlayerManager().getPlayer(top);
        if (winner != null) mod.getRewardManager().giveHeart(winner, 1);
    }

    private void applyAtmosphere(MinecraftServer server) {
        if (timerTicks % 40 != 0) return;
        for (ServerPlayerEntity player : participantPlayers(server)) {
            ServerWorld world = player.getServerWorld();
            if (currentEvent == WorldEventType.LUNA_CORRUPTA) {
                player.addStatusEffect(new StatusEffectInstance(StatusEffects.WEAKNESS, 20 * 5, 0, false, true));
            } else {
                world.spawnParticles(ParticleTypes.CRIMSON_SPORE, player.getX(), player.getY() + 2.0, player.getZ(),
                    14, 3.0, 1.0, 3.0, 0.015);
            }
            world.spawnParticles(ParticleTypes.FALLING_OBSIDIAN_TEAR, player.getX(), player.getY() + 2.2, player.getZ(),
                8, 2.0, 0.3, 2.0, 0.02);
            for (HostileEntity hostile : world.getEntitiesByClass(HostileEntity.class, player.getBoundingBox().expand(32), Entity::isAlive)) {
                if (currentEvent == WorldEventType.ECLIPSE_SANGRIENTO) {
                    hostile.addStatusEffect(new StatusEffectInstance(StatusEffects.STRENGTH, 20 * 8, globalThreat >= 70 ? 2 : 1, false, true));
                    hostile.addStatusEffect(new StatusEffectInstance(StatusEffects.SPEED, 20 * 8, 0, false, true));
                } else {
                    hostile.addStatusEffect(new StatusEffectInstance(StatusEffects.GLOWING, 20 * 8, 0, false, true));
                }
            }
        }
    }

    private void spawnEclipseReinforcements(MinecraftServer server, ServerWorld world) {
        int remainingCapacity = ModConfig.get().eventosMundo.maxMobsGlobal - eventMobs.size();
        if (remainingCapacity <= 0) return;
        int waveSize = Math.min(remainingCapacity, Math.max(2, participants.size() * 2));
        spawnMixed(world, waveSize, EntityType.ZOMBIE, EntityType.SKELETON, EntityType.SPIDER,
            EntityType.HUSK, EntityType.CREEPER);
        broadcast(server, "&cLa luna roja intensifica la oleada. Llegan mas criaturas hostiles.");
    }

    private void corrodeParticipantEquipment(MinecraftServer server) {
        for (ServerPlayerEntity player : participantPlayers(server)) {
            boolean corroded = false;
            for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST,
                EquipmentSlot.LEGS, EquipmentSlot.FEET, EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND}) {
                ItemStack stack = player.getEquippedStack(slot);
                if (stack.isEmpty() || !stack.isDamageable()) continue;
                stack.damage(1, player, brokenPlayer -> brokenPlayer.sendEquipmentBreakStatus(slot));
                corroded = true;
            }
            if (corroded) player.sendMessage(Text.literal("§5La Luna corrupta consume la durabilidad de tu equipo."), true);
        }
    }

    private void buildTemporarySite(ServerWorld world) {
        if (!currentEvent.regional || !ModConfig.get().eventosMundo.terrenoTemporal) return;
        Block accent = switch (currentEvent) {
            case BRECHA_DEL_VACIO, CACERIA_DEL_HERALDO -> Blocks.CRYING_OBSIDIAN;
            case ASEDIO_DEL_REFUGIO -> Blocks.SOUL_SOIL;
            case LLUVIA_DE_FRAGMENTOS -> Blocks.AMETHYST_BLOCK;
            default -> Blocks.OBSIDIAN;
        };
        for (int i = 0; i < 16; i++) {
            double angle = Math.PI * 2.0 * i / 16.0;
            int radius = i % 2 == 0 ? 8 : 11;
            BlockPos base = findGround(world, origin.add((int) Math.round(Math.cos(angle) * radius), 0,
                (int) Math.round(Math.sin(angle) * radius))).up();
            placeTemporary(world, base, accent.getDefaultState());
            if (i % 4 == 0) {
                for (int y = 1; y <= 3; y++) {
                    placeTemporary(world, base.up(y), (y == 2 ? Blocks.CHISELED_DEEPSLATE : accent).getDefaultState());
                }
                placeTemporary(world, base.up(4), Blocks.SEA_LANTERN.getDefaultState());
                placeTemporary(world, base.up(5), Blocks.AMETHYST_BLOCK.getDefaultState());
                placeTemporary(world, base.up(6), Blocks.END_ROD.getDefaultState());
            }
        }
        cosmeticLightning(world, origin);
    }

    private void placeTemporary(ServerWorld world, BlockPos pos, BlockState stateToPlace) {
        if (!world.getBlockState(pos).isAir()) return;
        world.setBlockState(pos, stateToPlace, Block.NOTIFY_ALL);
        temporaryBlocks.add(encodeBlock(world, pos, stateToPlace.getBlock()));
    }

    private void cleanupRuntime(MinecraftServer server) {
        for (ServerWorld world : server.getWorlds()) {
            for (UUID uuid : new HashSet<>(eventMobs)) {
                Entity entity = world.getEntity(uuid);
                if (entity != null && entity.getCommandTags().contains(EVENT_MOB_TAG)) entity.discard();
            }
        }
        restoreTemporaryBlocks(server);
        eventMobs.clear();
        participants.clear();
        fallenParticipants.clear();
        pvpKills.clear();
        groupZombieKills = 0;
        objectiveProgress = 0;
        objectiveRequired = 0;
        stormStarted = false;
    }

    private void restoreTemporaryBlocks(MinecraftServer server) {
        for (String encoded : new HashSet<>(temporaryBlocks)) {
            DecodedBlock decoded = decodeBlock(encoded);
            if (decoded == null) continue;
            ServerWorld world = server.getWorld(RegistryKey.of(RegistryKeys.WORLD, new Identifier(decoded.worldId())));
            if (world == null) continue;
            BlockPos pos = new BlockPos(decoded.x(), decoded.y(), decoded.z());
            Block current = world.getBlockState(pos).getBlock();
            Identifier currentId = Registries.BLOCK.getId(current);
            if (decoded.expectedBlockId() != null && decoded.expectedBlockId().equals(currentId.toString())) {
                world.setBlockState(pos, Blocks.AIR.getDefaultState(), Block.NOTIFY_ALL);
            }
        }
        temporaryBlocks.clear();
    }

    private void pruneEventMobs(ServerWorld world) {
        Iterator<UUID> iterator = eventMobs.iterator();
        while (iterator.hasNext()) {
            UUID uuid = iterator.next();
            Entity entity = world.getEntity(uuid);
            if (entity != null && entity.isAlive() && !entity.isRemoved()) {
                if (currentEvent != null && currentEvent.regional && origin != null) {
                    int radius = ModConfig.get().eventosMundo.radioEventoRegional + 24;
                    if (entity.squaredDistanceTo(origin.getX() + 0.5, origin.getY(), origin.getZ() + 0.5) > radius * radius) {
                        BlockPos returnPos = findSpawn(world, origin, 18);
                        entity.teleport(returnPos.getX() + 0.5, returnPos.getY(), returnPos.getZ() + 0.5);
                    }
                }
                if (entity instanceof MobEntity mob && (mob.getTarget() == null || timerTicks % 100 == 0)) {
                    ServerPlayerEntity target = nearestParticipant(mob);
                    if (target != null) mob.setTarget(target);
                }
                continue;
            }
            iterator.remove();
            objectiveProgress++;
        }
    }

    private void refreshParticipants(MinecraftServer server, ServerWorld world) {
        int radius = ModConfig.get().eventosMundo.radioEventoRegional;
        participants.removeIf(uuid -> {
            ServerPlayerEntity player = server.getPlayerManager().getPlayer(uuid);
            return player == null || mod.getReviveTrialManager().isInTrial(uuid) || mod.getEventTrialManager().isParticipant(uuid);
        });
        for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
            if (!isEligible(player)) continue;
            if (currentEvent.regional) {
                if (player.getWorld() == world && player.squaredDistanceTo(origin.getX() + 0.5, origin.getY(), origin.getZ() + 0.5) <= radius * radius) {
                    participants.add(player.getUuid());
                }
            } else {
                participants.add(player.getUuid());
            }
        }
    }

    private List<ServerPlayerEntity> participantPlayers(MinecraftServer server) {
        List<ServerPlayerEntity> result = new ArrayList<>();
        for (UUID uuid : participants) {
            ServerPlayerEntity player = server.getPlayerManager().getPlayer(uuid);
            if (player != null) result.add(player);
        }
        return result;
    }

    private ServerPlayerEntity nearestParticipant(Entity source) {
        if (source.getServer() == null) return null;
        ServerPlayerEntity nearest = null;
        double distance = Double.MAX_VALUE;
        for (ServerPlayerEntity player : participantPlayers(source.getServer())) {
            if (player.getWorld() != source.getWorld() || !player.isAlive()) continue;
            double candidate = player.squaredDistanceTo(source);
            if (candidate < distance) {
                distance = candidate;
                nearest = player;
            }
        }
        return nearest;
    }

    private void updateActionBars(MinecraftServer server) {
        String objective = objectiveRequired <= 0 ? Math.max(1, timerTicks / 20) + "s"
            : Math.min(objectiveProgress, objectiveRequired) + "/" + objectiveRequired;
        for (ServerPlayerEntity player : participantPlayers(server)) {
            player.sendMessage(TextUtil.literal("&5" + currentEvent.displayName + " &8| &e" + objective
                + " &8| &cAmenaza " + globalThreat), true);
        }
    }

    private void adjustThreat(int delta) {
        globalThreat = clamp(globalThreat + delta, 0, 100);
        if (eventWorld != null && origin != null) {
            String key = regionKey(eventWorld, origin);
            regionalThreat.put(key, clamp(regionalThreat.getOrDefault(key, globalThreat) + delta, 0, 100));
        }
    }

    private int scaledObjective(WorldEventType type, int onlinePlayers) {
        int players = Math.max(1, Math.min(ModConfig.get().eventosMundo.maxParticipantesEscalado, onlinePlayers));
        if (type.baseObjective <= 1) return type.baseObjective;
        double scale = 1.0 + (players - 1) * 0.55 + globalThreat / 200.0;
        return Math.max(1, (int) Math.ceil(type.baseObjective * scale));
    }

    private double threatMobMultiplier() {
        return 1.0 + globalThreat / 200.0;
    }

    private boolean anyParticipantNear(MinecraftServer server, ServerWorld world, BlockPos center, int radius) {
        for (ServerPlayerEntity player : participantPlayers(server)) {
            if (player.getWorld() == world && player.squaredDistanceTo(center.getX() + 0.5, center.getY(), center.getZ() + 0.5) <= radius * radius) return true;
        }
        return false;
    }

    private boolean isSurvivalEvent() {
        return currentEvent == WorldEventType.ECLIPSE_SANGRIENTO || currentEvent == WorldEventType.TORMENTA_DE_HORDA
            || currentEvent == WorldEventType.HORA_DE_CAZA;
    }

    private String objectiveText() {
        if (objectiveRequired <= 0) return "&7Sobrevive hasta el final.";
        return currentEvent == WorldEventType.LLUVIA_DE_FRAGMENTOS
            ? "&7Estabiliza &e" + objectiveRequired + " pulsos&7 cerca del nucleo."
            : "&7Objetivo: &e" + objectiveRequired + " enemigos&7.";
    }

    private String objectiveSuffix() {
        return objectiveRequired <= 0 ? "" : " \u00A7e" + Math.min(objectiveProgress, objectiveRequired) + "/" + objectiveRequired;
    }

    private List<WorldEventType> availableEvents(ServerWorld overworld) {
        List<WorldEventType> result = new ArrayList<>(EnumSet.allOf(WorldEventType.class));
        result.removeIf(type -> !isAvailable(type, overworld));
        return result;
    }

    private boolean isAvailable(WorldEventType type, ServerWorld world) {
        return availabilityProblem(type, world, false) == null;
    }

    private StartResult availabilityProblem(WorldEventType type, ServerWorld world, boolean ignoreConditions) {
        ModConfig.EventosMundo config = ModConfig.get().eventosMundo;
        boolean enabled = switch (type) {
            case BRECHA_DEL_VACIO -> config.brechaVacioActivada;
            case ASEDIO_DEL_REFUGIO -> config.asedioRefugioActivado;
            case CACERIA_DEL_HERALDO -> config.caceriaHeraldoActivada;
            case LLUVIA_DE_FRAGMENTOS -> config.lluviaFragmentosActivada;
            case ECLIPSE_SANGRIENTO -> config.eclipseActivado;
            case TORMENTA_DE_HORDA -> config.tormentaActivado;
            case HORA_DE_CAZA -> config.horaCazaActivado;
            case LUNA_CORRUPTA -> config.lunaCorruptaActivado;
            case INVASION_INFERNAL -> config.invasionInfernalActivada;
            case CONVERGENCIA_DEL_END -> config.convergenciaEndActivada;
        };
        if (!enabled) return new StartResult(StartStatus.TYPE_DISABLED, type,
            "El evento " + type.commandName() + " esta desactivado en eventosMundo. Revisa /mce config list.");
        if (type == WorldEventType.HORA_DE_CAZA && !mod.getPvpScheduler().isPvpEnabled()) {
            return new StartResult(StartStatus.PVP_REQUIRED, type,
                "hunting_hour requiere PvP activo. Usa /mce pvp on antes de iniciarlo.");
        }
        boolean night = Math.floorMod(world.getTimeOfDay(), 24000L) >= 13000L;
        if (!ignoreConditions && (type == WorldEventType.ECLIPSE_SANGRIENTO || type == WorldEventType.LUNA_CORRUPTA) && !night) {
            return new StartResult(StartStatus.NIGHT_REQUIRED, type,
                type.commandName() + " requiere noche. Espera a la noche o usa /mce event start " + type.commandName() + " force.");
        }
        int requiredThreat = type == WorldEventType.INVASION_INFERNAL ? 25 : type == WorldEventType.CONVERGENCIA_DEL_END ? 45 : 0;
        if (!ignoreConditions && globalThreat < requiredThreat) {
            return new StartResult(StartStatus.THREAT_REQUIRED, type,
                type.commandName() + " requiere Amenaza " + requiredThreat + "/100; la actual es " + globalThreat
                    + "/100. Para invocarlo manualmente usa /mce event start " + type.commandName() + " force.");
        }
        return null;
    }

    private WorldEventType weightedEvent(ServerWorld world, List<WorldEventType> available) {
        List<WorldEventType> weighted = new ArrayList<>(available);
        if (globalThreat >= 45 && available.contains(WorldEventType.CONVERGENCIA_DEL_END)) weighted.add(WorldEventType.CONVERGENCIA_DEL_END);
        if (globalThreat >= 25 && available.contains(WorldEventType.INVASION_INFERNAL)) weighted.add(WorldEventType.INVASION_INFERNAL);
        return weighted.get(world.random.nextInt(weighted.size()));
    }

    private ServerWorld selectEventWorld(MinecraftServer server, WorldEventType type) {
        if (!type.regional) return server.getOverworld();
        List<ServerPlayerEntity> players = eligiblePlayers(server);
        if (players.isEmpty()) return server.getOverworld();
        return players.get(server.getOverworld().random.nextInt(players.size())).getServerWorld();
    }

    private ServerWorld getEventWorld(MinecraftServer server) {
        return eventWorld == null ? null : server.getWorld(eventWorld);
    }

    private BlockPos chooseOrigin(MinecraftServer server, ServerWorld world) {
        for (ServerPlayerEntity player : eligiblePlayers(server)) {
            if (player.getWorld() == world) {
                BlockPos offset = player.getBlockPos().add(48 + world.random.nextInt(33), 0, world.random.nextInt(65) - 32);
                return findGround(world, offset);
            }
        }
        return world.getSpawnPos();
    }

    private List<ServerPlayerEntity> eligiblePlayers(MinecraftServer server) {
        return server.getPlayerManager().getPlayerList().stream().filter(this::isEligible).toList();
    }

    private boolean isEligible(ServerPlayerEntity player) {
        return player.isAlive()
            && !player.isSpectator()
            && !mod.getReviveTrialManager().isInTrial(player.getUuid())
            && !mod.getEventTrialManager().isParticipant(player.getUuid());
    }

    private BlockPos findSpawn(ServerWorld world, BlockPos center, int radius) {
        for (int attempt = 0; attempt < 16; attempt++) {
            double angle = world.random.nextDouble() * Math.PI * 2.0;
            int r = Math.max(6, radius + world.random.nextInt(7) - 3);
            BlockPos candidate = center.add((int) Math.round(Math.cos(angle) * r), 0, (int) Math.round(Math.sin(angle) * r));
            BlockPos ground = findGround(world, candidate).up();
            if (world.getBlockState(ground).isAir() && world.getBlockState(ground.up()).isAir()) return ground;
        }
        return center.up(2);
    }

    private BlockPos findGround(ServerWorld world, BlockPos candidate) {
        return world.getTopPosition(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, candidate).down();
    }

    private void cosmeticLightning(ServerWorld world, BlockPos pos) {
        LightningEntity lightning = new LightningEntity(EntityType.LIGHTNING_BOLT, world);
        lightning.setCosmetic(true);
        lightning.refreshPositionAfterTeleport(pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5);
        world.spawnEntity(lightning);
    }

    private void restoreIfNeeded(MinecraftServer server) {
        if (restored) return;
        restored = true;
        DataManager.WorldEventSave save = mod.getDataManager().getWorldEvent();
        globalThreat = clamp(save == null ? ModConfig.get().eventosMundo.amenazaInicial : save.threat, 0, 100);
        regionalThreat.clear();
        if (save != null && save.regionalThreat != null) regionalThreat.putAll(save.regionalThreat);
        if (save != null && save.temporaryBlocks != null) temporaryBlocks.addAll(save.temporaryBlocks);
        restoreTemporaryBlocks(server);
        state = WorldEventState.IDLE;
        currentEvent = null;
        if (save != null && ("ACTIVE".equals(save.state) || "COUNTDOWN".equals(save.state))) {
            state = WorldEventState.COOLDOWN;
            cooldownTicks = 20 * 60;
            MCExtremo.LOGGER.warn("Evento interrumpido recuperado: actores descartados y terreno temporal restaurado.");
        }
        persist();
    }

    private void persist() {
        DataManager.WorldEventSave save = new DataManager.WorldEventSave();
        save.currentEvent = currentEvent == null ? null : currentEvent.name();
        save.state = state.name();
        save.ticksRemaining = Math.max(0, state == WorldEventState.COOLDOWN ? cooldownTicks : timerTicks);
        save.startTime = System.currentTimeMillis();
        save.endTime = save.startTime + save.ticksRemaining * 50L;
        save.threat = globalThreat;
        save.regionalThreat = new HashMap<>(regionalThreat);
        if (eventWorld != null) save.eventWorld = eventWorld.getValue().toString();
        if (origin != null) {
            save.originX = origin.getX();
            save.originY = origin.getY();
            save.originZ = origin.getZ();
        }
        save.temporaryBlocks = new ArrayList<>(temporaryBlocks);
        mod.getDataManager().setWorldEvent(save);
    }

    private void enterCooldown(int ticks) {
        state = WorldEventState.COOLDOWN;
        currentEvent = null;
        eventWorld = null;
        origin = null;
        timerTicks = 0;
        cooldownTicks = Math.max(20, ticks);
    }

    private void resetRuntime() {
        state = WorldEventState.IDLE;
        currentEvent = null;
        eventWorld = null;
        origin = null;
        timerTicks = 0;
        checkTicks = 0;
        cooldownTicks = 0;
        objectiveProgress = 0;
        objectiveRequired = 0;
        globalThreat = 0;
        restored = false;
        stormStarted = false;
        pvpKills.clear();
        regionalThreat.clear();
        participants.clear();
        eventMobs.clear();
        temporaryBlocks.clear();
        fallenParticipants.clear();
        groupZombieKills = 0;
    }

    private WorldEventType parseType(String typeName) {
        if (typeName == null) return null;
        String normalized = typeName.trim().replace('-', '_').replace(' ', '_');
        for (WorldEventType type : WorldEventType.values()) {
            if (type.commandName().equalsIgnoreCase(normalized)) return type;
        }
        return null;
    }

    private String encodeBlock(ServerWorld world, BlockPos pos, Block block) {
        return world.getRegistryKey().getValue() + "|" + pos.getX() + "|" + pos.getY() + "|" + pos.getZ()
            + "|" + Registries.BLOCK.getId(block);
    }

    private DecodedBlock decodeBlock(String encoded) {
        try {
            String[] parts = encoded.split("\\|");
            if (parts.length != 4 && parts.length != 5) return null;
            return new DecodedBlock(parts[0], Integer.parseInt(parts[1]), Integer.parseInt(parts[2]), Integer.parseInt(parts[3]),
                parts.length == 5 ? parts[4] : null);
        } catch (RuntimeException ignored) {
            return null;
        }
    }

    private String regionKey(RegistryKey<net.minecraft.world.World> world, BlockPos pos) {
        return world.getValue() + ":" + (pos.getX() >> 9) + ":" + (pos.getZ() >> 9);
    }

    private void broadcast(MinecraftServer server, String message) {
        for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) player.sendMessage(TextUtil.literal(message), false);
    }

    private String shortName(String value) {
        return value.length() <= 18 ? value : value.substring(0, 17) + ".";
    }

    private int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }

    private record DecodedBlock(String worldId, int x, int y, int z, String expectedBlockId) {
    }
}
