package com.egologic.mcextremo;

import com.egologic.mcextremo.command.ModCommands;
import com.egologic.mcextremo.config.ModConfig;
import com.egologic.mcextremo.content.entity.ModEntities;
import com.egologic.mcextremo.content.item.ModItems;
import com.egologic.mcextremo.data.DataManager;
import com.egologic.mcextremo.event.world.WorldEventManager;
import com.egologic.mcextremo.network.JournalNetworking;
import com.egologic.mcextremo.network.ConfigMenuNetworking;
import com.egologic.mcextremo.network.SkillTreeNetworking;
import com.egologic.mcextremo.network.VersionNetworking;
import com.egologic.mcextremo.network.listener.ClientRequirementListener;
import com.egologic.mcextremo.player.HardcoreManager;
import com.egologic.mcextremo.player.LivesManager;
import com.egologic.mcextremo.player.PvPScheduler;
import com.egologic.mcextremo.player.ScoreboardManager;
import com.egologic.mcextremo.player.listener.DeathListener;
import com.egologic.mcextremo.player.listener.JoinListener;
import com.egologic.mcextremo.progression.mission.DailyMissionManager;
import com.egologic.mcextremo.progression.reward.RewardManager;
import com.egologic.mcextremo.progression.skill.SkillPassiveHandler;
import com.egologic.mcextremo.progression.skill.SkillTreeManager;
import com.egologic.mcextremo.progression.skill.listener.SkillTreeListener;
import com.egologic.mcextremo.progression.upgrade.ArmorUpgradeManager;
import com.egologic.mcextremo.trial.event.EventTrialManager;
import com.egologic.mcextremo.trial.dungeon.DungeonTrialManager;
import com.egologic.mcextremo.trial.revive.ReviveTrialManager;
import com.egologic.mcextremo.util.UpdateChecker;
import com.egologic.mcextremo.zombie.ZombieHordeManager;
import com.egologic.mcextremo.zombie.ZombieManager;
import com.egologic.mcextremo.zombie.listener.ZombieGoalListener;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import software.bernie.geckolib.GeckoLib;

public class MCExtremo implements ModInitializer {
    public static final String MOD_ID = "mcextremo";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    private static MCExtremo instance;
    private LivesManager livesManager;
    private PvPScheduler pvpScheduler;
    private ScoreboardManager scoreboardManager;
    private HardcoreManager hardcoreManager;
    private ZombieManager zombieManager;
    private DataManager dataManager;
    private ZombieHordeManager zombieHordeManager;
    private SkillTreeManager skillTreeManager;
    private RewardManager rewardManager;
    private ArmorUpgradeManager armorUpgradeManager;
    private ReviveTrialManager reviveTrialManager;
    private EventTrialManager eventTrialManager;
    private DungeonTrialManager dungeonTrialManager;
    private DailyMissionManager dailyMissionManager;
    private WorldEventManager worldEventManager;
    private SkillPassiveHandler skillPassiveHandler;
    private UpdateChecker updateChecker;
    private com.egologic.mcextremo.player.WelcomeGuideManager welcomeGuideManager;
    private MinecraftServer activeServer;
    private boolean serverSessionReady;
    private long serverSessionId;

    @Override
    public void onInitialize() {
        instance = this;

        GeckoLib.initialize();
        ModConfig.register();
        ModEntities.register();
        ModItems.register();

        dataManager = new DataManager(this);
        livesManager = new LivesManager(this);
        pvpScheduler = new PvPScheduler(this);
        scoreboardManager = new ScoreboardManager(this);
        hardcoreManager = new HardcoreManager(this);
        zombieManager = new ZombieManager(this);
        zombieHordeManager = new ZombieHordeManager(this);
        rewardManager = new RewardManager(this);
        armorUpgradeManager = new ArmorUpgradeManager(this);
        reviveTrialManager = new ReviveTrialManager(this);
        eventTrialManager = new EventTrialManager(this);
        dungeonTrialManager = new DungeonTrialManager(this);
        dailyMissionManager = new DailyMissionManager(this);
        worldEventManager = new WorldEventManager(this);
        updateChecker = new UpdateChecker();
        welcomeGuideManager = new com.egologic.mcextremo.player.WelcomeGuideManager(this);

        if (ModConfig.get().skillTree.activado) {
            skillTreeManager = new SkillTreeManager(this);
        }
        skillPassiveHandler = new SkillPassiveHandler(this);

        rewardManager.registerEvents();

        ServerLifecycleEvents.SERVER_STARTED.register(this::startServerSession);

        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (!isServerSessionReady(server)) return;
            livesManager.tick(server);
            reviveTrialManager.tick(server);
            eventTrialManager.tick(server);
            dungeonTrialManager.tick(server);
            zombieManager.tick(server.getOverworld());
            pvpScheduler.tick(server);
            scoreboardManager.tick(server);
            zombieHordeManager.tick(server.getOverworld());
            dailyMissionManager.tick(server);
            worldEventManager.tick(server);
            welcomeGuideManager.tick(server);
            if (skillTreeManager != null) {
                skillTreeManager.tick(server);
            }
        });

        ServerLifecycleEvents.SERVER_STOPPING.register(this::stopServerSession);

        registerPvpCancellation();
        com.egologic.mcextremo.trial.TrialArenaSafety.register(this);
        skillPassiveHandler.register();
        dailyMissionManager.registerEvents();
        SkillTreeNetworking.registerServer(this);
        JournalNetworking.registerServer(this);
        ConfigMenuNetworking.registerServer(this);
        com.egologic.mcextremo.network.UpgradeMenuNetworking.registerServer(this);
        VersionNetworking.registerServer();

        ClientRequirementListener.register(this);
        DeathListener.register(this);
        JoinListener.register(this);
        ZombieGoalListener.register(this);
        SkillTreeListener.register(this);
        ModCommands.register(this);

        LOGGER.info("MCExtremo initialized!");
    }

    private void startServerSession(MinecraftServer server) {
        serverSessionReady = false;
        activeServer = server;
        long sessionId = ++serverSessionId;

        resetTransientState(server);
        livesManager.clearLegacyIntegratedHostBan(server);
        boolean dataLoaded = dataManager.openSession(server);
        boolean skillsLoaded = skillTreeManager == null || skillTreeManager.openSession(server);
        if (!dataLoaded || !skillsLoaded) {
            LOGGER.error("MCExtremo no inicio la sesion: no se pudieron cargar los datos sin riesgo de sobrescritura.");
            return;
        }

        dataManager.recordTrialVictories(SkillTreeManager.readLegacyTrialVictors(server));
        hardcoreManager.apply(server);
        if (ModConfig.get().pvpProgramado.activado) {
            pvpScheduler.start(server);
        }
        updateChecker.startSession();
        serverSessionReady = true;
        ZombieGoalListener.initializeLoadedZombies(server, this);

        updateChecker.checkAsync(false).thenAccept(info -> {
            if (!isServerSessionReady(server, sessionId)) return;
            server.execute(() -> {
                if (!isServerSessionReady(server, sessionId)) return;
                if (info.updateAvailable()) {
                    LOGGER.warn("MCExtremo v" + info.latestVersion() + " disponible. Descarga: " + info.downloadUrl());
                } else if (!info.failed()) {
                    LOGGER.info("MCExtremo actualizado. Version local: " + info.currentVersion());
                }
            });
        });
        LOGGER.info("MCExtremo habilitado en " + (server.isDedicated() ? "servidor dedicado" : "servidor integrado")
            + ". Vidas: " + livesManager.getDefaultLives());
    }

    private void stopServerSession(MinecraftServer server) {
        if (activeServer != server) return;
        serverSessionReady = false;
        serverSessionId++;

        eventTrialManager.endSession(server);
        dungeonTrialManager.endSession(server);
        reviveTrialManager.endSession();
        zombieHordeManager.endSession();
        pvpScheduler.resetSession();
        livesManager.resetSession();
        dailyMissionManager.resetSession();
        worldEventManager.endSession(server);
        zombieManager.resetSession();
        hardcoreManager.resetSession();
        scoreboardManager.resetSession();
        skillPassiveHandler.resetSession();
        ClientRequirementListener.resetSession();
        ZombieGoalListener.resetSession();

        if (skillTreeManager != null) {
            skillTreeManager.closeSession();
        }
        dataManager.closeSession();
        updateChecker.endSession();
        activeServer = null;
    }

    private void resetTransientState(MinecraftServer server) {
        eventTrialManager.endSession(server);
        dungeonTrialManager.endSession(server);
        reviveTrialManager.endSession();
        zombieHordeManager.endSession();
        pvpScheduler.resetSession();
        livesManager.resetSession();
        dailyMissionManager.resetSession();
        worldEventManager.endSession(server);
        zombieManager.resetSession();
        hardcoreManager.resetSession();
        scoreboardManager.resetSession();
        skillPassiveHandler.resetSession();
        ClientRequirementListener.resetSession();
        ZombieGoalListener.resetSession();
    }

    public boolean isServerSessionReady(MinecraftServer server) {
        return serverSessionReady && activeServer == server;
    }

    private boolean isServerSessionReady(MinecraftServer server, long sessionId) {
        return isServerSessionReady(server) && serverSessionId == sessionId;
    }

    private void registerPvpCancellation() {
        ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, damageSource, amount) -> {
            var attacker = damageSource.getAttacker();
            var source = damageSource.getSource();
            if (eventTrialManager != null
                && eventTrialManager.isProtectedVeilBoss(entity)
                && (attacker instanceof PlayerEntity || source instanceof net.minecraft.entity.projectile.ProjectileEntity)) {
                return false;
            }
            boolean dungeonMob = entity.getCommandTags().contains(com.egologic.mcextremo.trial.visual.TrialMobAppearance.DUNGEON_TRIAL_TAG);
            if ((entity.getCommandTags().contains(EventTrialManager.MOB_TAG) || dungeonMob)
                && ((attacker != null && (attacker.getCommandTags().contains(EventTrialManager.MOB_TAG)
                    || attacker.getCommandTags().contains(com.egologic.mcextremo.trial.visual.TrialMobAppearance.DUNGEON_TRIAL_TAG)))
                    || (source != null && (source.getCommandTags().contains(EventTrialManager.MOB_TAG)
                    || source.getCommandTags().contains(com.egologic.mcextremo.trial.visual.TrialMobAppearance.DUNGEON_TRIAL_TAG))))) {
                return false;
            }
            if (entity instanceof ServerPlayerEntity victim) {
                if (attacker instanceof ServerPlayerEntity && !pvpScheduler.isPvpEnabled()) {
                    return false;
                }
            }
            return true;
        });
    }

    public static MCExtremo getInstance() {
        return instance;
    }

    public LivesManager getLivesManager() { return livesManager; }
    public PvPScheduler getPvpScheduler() { return pvpScheduler; }
    public ScoreboardManager getScoreboardManager() { return scoreboardManager; }
    public HardcoreManager getHardcoreManager() { return hardcoreManager; }
    public ZombieManager getZombieManager() { return zombieManager; }
    public DataManager getDataManager() { return dataManager; }
    public ZombieHordeManager getZombieHordeManager() { return zombieHordeManager; }
    public SkillTreeManager getSkillTreeManager() { return skillTreeManager; }
    public RewardManager getRewardManager() { return rewardManager; }
    public ArmorUpgradeManager getArmorUpgradeManager() { return armorUpgradeManager; }
    public ReviveTrialManager getReviveTrialManager() { return reviveTrialManager; }
    public EventTrialManager getEventTrialManager() { return eventTrialManager; }
    public DungeonTrialManager getDungeonTrialManager() { return dungeonTrialManager; }
    public boolean isTrialParticipant(java.util.UUID uuid) {
        return (reviveTrialManager != null && reviveTrialManager.isInTrial(uuid))
            || (eventTrialManager != null && eventTrialManager.isParticipant(uuid))
            || (dungeonTrialManager != null && dungeonTrialManager.isInTrial(uuid));
    }
    public DailyMissionManager getDailyMissionManager() { return dailyMissionManager; }
    public WorldEventManager getWorldEventManager() { return worldEventManager; }
    public SkillPassiveHandler getSkillPassiveHandler() { return skillPassiveHandler; }
    public com.egologic.mcextremo.player.WelcomeGuideManager getWelcomeGuideManager() { return welcomeGuideManager; }
    public UpdateChecker getUpdateChecker() { return updateChecker; }
}
