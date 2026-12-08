package com.egologic.mcextremo.trial.revive;

import com.egologic.mcextremo.MCExtremo;
import com.egologic.mcextremo.trial.visual.TrialArenaAtmosphere;
import com.egologic.mcextremo.trial.combat.ColossusCombat;
import com.egologic.mcextremo.trial.TrialArenaSafety;
import com.egologic.mcextremo.trial.visual.TrialMobAppearance;
import com.egologic.mcextremo.config.ModConfig;
import com.egologic.mcextremo.content.entity.ModEntities;
import com.egologic.mcextremo.content.entity.boss.TrialBossAnimations;
import com.egologic.mcextremo.content.entity.boss.TrialBossEntity;
import com.egologic.mcextremo.content.entity.boss.TrialBossState;
import com.egologic.mcextremo.network.TrialCinematicNetworking;
import com.egologic.mcextremo.progression.skill.SkillPassiveHandler;
import com.egologic.mcextremo.trial.TrialMutator;
import com.egologic.mcextremo.util.TextUtil;
import com.egologic.mcextremo.trial.visual.TrialVisualEvent;
import net.minecraft.block.Blocks;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.enchantment.Enchantments;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.ExperienceOrbEntity;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.boss.BossBar;
import net.minecraft.entity.boss.ServerBossBar;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.LightningEntity;
import net.minecraft.entity.mob.EndermanEntity;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.mob.ZombieEntity;
import net.minecraft.entity.projectile.FireworkRocketEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtList;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.potion.PotionUtil;
import net.minecraft.potion.Potions;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.GameMode;
import net.minecraft.world.World;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public class ReviveTrialManager {
    public static final String STATE_ALIVE = "ALIVE";
    public static final String STATE_TRIAL = "REVIVE_TRIAL";
    public static final String STATE_VOLUNTARY_TRIAL = "VOLUNTARY_TRIAL";
    public static final String STATE_RETRY = "REVIVE_RETRY";
    public static final String STATE_ELIMINATED = "ELIMINATED";

    private static final int WAVE_DELAY_TICKS = 4 * 20;
    private static final int BOSS_INTRO_TICKS = 80;

    private final MCExtremo mod;
    private final Map<UUID, Trial> activeTrials = new HashMap<>();
    private final Map<UUID, SavedInventory> savedInventories = new HashMap<>();

    private final ReviveTrialArenaBuilder islandBuilder = new ReviveTrialArenaBuilder();

    public ReviveTrialManager(MCExtremo mod) {
        this.mod = mod;
    }

    public boolean isInTrial(UUID uuid) {
        return activeTrials.containsKey(uuid);
    }

    public void startTrial(ServerPlayerEntity player) {
        int attempt = STATE_RETRY.equals(mod.getDataManager().getTrialState(player.getUuid())) ? 2 : 1;
        startTrialAttempt(player, attempt, false);
    }

    public boolean startVoluntaryTrial(ServerPlayerEntity player) {
        ModConfig.ReviveTrial config = ModConfig.get().reviveTrial;
        if (!config.activado || !config.trialVoluntarioActivado) {
            player.sendMessage(TextUtil.literal("&cLa prueba voluntaria esta deshabilitada."), false);
            return false;
        }
        if (isInTrial(player.getUuid())) {
            player.sendMessage(TextUtil.literal("&cYa estas dentro de una prueba."), false);
            return false;
        }
        if (mod.getLivesManager().getVidas(player.getUuid()) <= 0) {
            player.sendMessage(TextUtil.literal("&cNo puedes iniciar una prueba voluntaria estando eliminado."), false);
            return false;
        }
        int maxLives = mod.getLivesManager().getDefaultLives();
        if (mod.getLivesManager().getVidas(player.getUuid()) >= maxLives) {
            player.sendMessage(TextUtil.literal("&eYa tienes el maximo de vidas. No necesitas hacer esta prueba."), false);
            return false;
        }

        long now = System.currentTimeMillis();
        long cooldownUntil = mod.getDataManager().getVoluntaryTrialCooldownUntil(player.getUuid());
        if (cooldownUntil > now) {
            player.sendMessage(TextUtil.literal("&cDebes esperar &e" + formatCooldown(cooldownUntil - now) + " &cpara volver a iniciar la prueba."), false);
            return false;
        }

        long durationMs = config.trialVoluntarioCooldownMinutos * 60_000L;
        if (!startTrialAttempt(player, 1, true)) return false;
        mod.getDataManager().setVoluntaryTrialCooldownUntil(player.getUuid(), now + durationMs);
        return true;
    }

    private String formatCooldown(long millis) {
        long totalSeconds = Math.max(1L, millis / 1000L);
        long minutes = totalSeconds / 60L;
        long seconds = totalSeconds % 60L;
        if (minutes <= 0) {
            return seconds + "s";
        }
        return minutes + "m " + seconds + "s";
    }

    public void tick(MinecraftServer server) {
        if (activeTrials.isEmpty()) return;

        Iterator<Map.Entry<UUID, Trial>> iterator = activeTrials.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<UUID, Trial> entry = iterator.next();
            ServerPlayerEntity player = server.getPlayerManager().getPlayer(entry.getKey());
            Trial trial = entry.getValue();
            if (player == null) {
                cleanupTrial(server, trial);
                mod.getDataManager().setTrialState(entry.getKey(),
                    trial.voluntary() ? STATE_ALIVE : trial.attempt() < ModConfig.get().reviveTrial.maxIntentos ? STATE_RETRY : STATE_ELIMINATED);
                iterator.remove();
                continue;
            }

            trial = trial.tick();
            keepPlayerInsideArena(player, trial.center());
            removeEndermenInsideArena((ServerWorld) player.getWorld(), trial.center(), ModConfig.get().reviveTrial.radioArena);
            if (player.getWorld().getTime() % 40L == 0L) {
                spawnArenaAmbientEffects((ServerWorld) player.getWorld(), trial.center());
            }
            if (trial.victoryDelay()) {
                updateVictoryDelay(player, trial);
                if (trial.actionCooldown() <= 0) {
                    finishVictory(player, trial);
                    iterator.remove();
                } else {
                    entry.setValue(trial);
                }
                continue;
            }

            if (trial.wave() <= 0) {
                updateBossBar(player, trial, 0);
                if (trial.actionCooldown() <= 0) {
                    WaveSpawnResult spawn = spawnWave(player, trial.center(), 1);
                    trial = trial.nextWave(1, spawn.mobs(), null);
                }
                entry.setValue(trial);
                continue;
            }

            if (trial.wave() >= ModConfig.get().reviveTrial.oleadas) {
                trial = tickBossMechanics(player, trial);
            }
            keepTrialMobsInsideArena((ServerWorld) player.getWorld(), trial);

            int alive = countAliveMobs((ServerWorld) player.getWorld(), trial.mobIds());
            if (alive <= 0) {
                if (trial.wave() >= ModConfig.get().reviveTrial.oleadas) {
                    trial = startVictoryDelay(player, trial);
                    entry.setValue(trial);
                } else if (trial.actionCooldown() <= 0) {
                    int nextWave = trial.wave() + 1;
                    spawnWaveClearEffects((ServerWorld) player.getWorld(), trial.center(), trial.wave());
                    WaveSpawnResult spawn = spawnWave(player, trial.center(), nextWave);
                    UUID bossId = nextWave >= ModConfig.get().reviveTrial.oleadas && !spawn.mobs().isEmpty() ? spawn.mobs().iterator().next() : null;
                    trial = trial.nextWave(nextWave, spawn.mobs(), bossId).withBossCamera(spawn.bossCameraId());
                    entry.setValue(trial);
                } else {
                    updateBossBar(player, trial, 0);
                    entry.setValue(trial);
                }
            } else {
                updateBossBar(player, trial, alive);
                entry.setValue(trial);
            }
        }
    }

    public void failTrial(ServerPlayerEntity player) {
        Trial trial = activeTrials.remove(player.getUuid());
        if (trial != null) {
            cleanupTrial(player.getServer(), trial);
        }

        if (trial != null && trial.voluntary()) {
            mod.getDataManager().setTrialState(player.getUuid(), STATE_ALIVE);
            restoreInventory(player);
            mod.getLivesManager().restoreAfterRevive(player);
            player.sendMessage(TextUtil.literal("&cFallaste la prueba voluntaria. &7No pierdes vidas, pero el cooldown se mantiene."), false);
            return;
        }

        int attempt = trial != null ? trial.attempt() : getAttemptFromState(player.getUuid());
        if (attempt < ModConfig.get().reviveTrial.maxIntentos) {
            mod.getDataManager().setTrialState(player.getUuid(), STATE_RETRY);
            player.sendMessage(TextUtil.literal("&cHas fallado la prueba. &eTienes un ultimo intento."), false);
            startTrialAttempt(player, attempt + 1, false);
            return;
        }

        mod.getDataManager().setTrialState(player.getUuid(), STATE_ELIMINATED);
        player.changeGameMode(GameMode.SPECTATOR);
        restoreInventory(player);
        String eliminationMessage = mod.getLivesManager().shouldBanEliminatedPlayer(player.getServer())
            ? "&4Has fallado la prueba final. &7Seras expulsado del servidor."
            : "&4Has fallado la prueba final. &7Quedas en modo espectador en esta partida.";
        player.sendMessage(TextUtil.literal(eliminationMessage), false);
        if (ModConfig.get().reviveTrial.banAlFallar) {
            mod.getLivesManager().scheduleEliminationBan(player);
        }
    }

    public void handleDisconnect(ServerPlayerEntity player) {
        Trial trial = activeTrials.remove(player.getUuid());
        if (trial == null) return;

        cleanupTrial(player.getServer(), trial);
        if (trial.voluntary()) {
            mod.getDataManager().setTrialState(player.getUuid(), STATE_ALIVE);
            restoreInventory(player);
            return;
        }
        if (trial.attempt() < ModConfig.get().reviveTrial.maxIntentos) {
            restoreInventory(player);
            mod.getDataManager().setTrialState(player.getUuid(), STATE_RETRY);
            player.changeGameMode(GameMode.SURVIVAL);
            player.sendMessage(TextUtil.literal("&cPrueba interrumpida. &eSe restauro tu inventario; al volver tendras otro intento."), false);
        } else {
            mod.getDataManager().setTrialState(player.getUuid(), STATE_ELIMINATED);
            restoreInventory(player);
            if (ModConfig.get().reviveTrial.banAlFallar) {
                mod.getLivesManager().scheduleEliminationBan(player);
            }
        }
    }

    public void cancelTrialForRevive(ServerPlayerEntity player) {
        Trial trial = activeTrials.remove(player.getUuid());
        if (trial == null) {
            mod.getDataManager().setTrialState(player.getUuid(), STATE_ALIVE);
            mod.getDataManager().clearTrialInventory(player.getUuid());
            return;
        }

        cleanupTrial(player.getServer(), trial);
        restoreInventory(player);
        mod.getDataManager().setTrialState(player.getUuid(), STATE_ALIVE);
        mod.getDataManager().clearTrialInventory(player.getUuid());
    }

    public void setArena(ServerPlayerEntity player) {
        ModConfig.ReviveTrial config = ModConfig.get().reviveTrial;
        config.world = player.getWorld().getRegistryKey().getValue().toString();
        config.x = player.getX();
        config.y = player.getY();
        config.z = player.getZ();
        config.yaw = player.getYaw();
        config.pitch = player.getPitch();
        me.shedaniel.autoconfig.AutoConfig.getConfigHolder(ModConfig.class).save();
    }

    public boolean canResumeTrial(UUID uuid) {
        String state = mod.getDataManager().getTrialState(uuid);
        return STATE_RETRY.equals(state) || STATE_TRIAL.equals(state);
    }

    public boolean recoverInterruptedLivingTrial(ServerPlayerEntity player) {
        String state = mod.getDataManager().getTrialState(player.getUuid());
        if (!STATE_VOLUNTARY_TRIAL.equals(state) && !STATE_TRIAL.equals(state) && !STATE_RETRY.equals(state)) return false;
        if (mod.getLivesManager().getVidas(player.getUuid()) <= 0) return false;
        mod.getDataManager().setTrialState(player.getUuid(), STATE_ALIVE);
        restoreInventory(player);
        mod.getLivesManager().restoreAfterRevive(player);
        player.sendMessage(TextUtil.literal("&eTu prueba fue interrumpida. &7Se restauro tu inventario y volviste al spawn."), false);
        return true;
    }

    public void endSession() {
        for (Trial trial : activeTrials.values()) {
            trial.bossBar().clearPlayers();
        }
        activeTrials.clear();
        savedInventories.clear();
    }

    private boolean startTrialAttempt(ServerPlayerEntity player, int attempt, boolean voluntary) {
        ModConfig.ReviveTrial config = ModConfig.get().reviveTrial;
        if (!config.activado) {
            if (voluntary) {
                player.sendMessage(TextUtil.literal("&cLa prueba esta deshabilitada."), false);
            } else {
                mod.getLivesManager().scheduleEliminationBan(player);
            }
            return false;
        }

        Trial previous = activeTrials.remove(player.getUuid());
        if (previous != null) {
            cleanupTrial(player.getServer(), previous);
        }
        mod.getZombieHordeManager().removePlayer(player);

        ServerWorld world = getTrialWorld(player.getServer());
        BlockPos center = getIslandCenter(player.getUuid(), config, attempt);
        try {
            islandBuilder.generateIsland(world, center, config.radioArena);
        } catch (RuntimeException error) {
            MCExtremo.LOGGER.error("No se pudo generar la isla de Revive Trial", error);
            player.sendMessage(TextUtil.literal("&cNo se pudo construir la isla. Revisa las estructuras del mod o del datapack."), false);
            if (previous != null || savedInventories.containsKey(player.getUuid())) restoreInventory(player);
            // An interrupted automatic attempt stays recoverable rather than consuming an attempt.
            if (!voluntary) {
                mod.getLivesManager().restoreAfterRevive(player);
                mod.getDataManager().setTrialState(player.getUuid(), STATE_RETRY);
            }
            return false;
        }
        TrialMutator mutator = TrialMutator.resolve(center, mod.getDataManager().getRealDay(), false);

        mod.getDataManager().markTrialReturn(player.getUuid());
        mod.getDataManager().setTrialState(player.getUuid(), voluntary ? STATE_VOLUNTARY_TRIAL : STATE_TRIAL);
        player.changeGameMode(GameMode.SURVIVAL);
        BlockPos start = getPlayerStartPos(world, center);
        float yawToCenter = (float) Math.toDegrees(Math.atan2(center.getZ() - start.getZ(), center.getX() - start.getX())) - 90.0f;
        player.teleport(world, start.getX() + 0.5, start.getY(), start.getZ() + 0.5, yawToCenter, config.pitch);
        player.setHealth(player.getMaxHealth());
        player.getHungerManager().setFoodLevel(20);
        player.getHungerManager().setSaturationLevel(10.0f);
        saveAndHideInventory(player);
        giveTrialKit(player);

        ServerBossBar bossBar = new ServerBossBar(
            TextUtil.literal("&dPrueba de Revivir"),
            BossBar.Color.PURPLE,
            BossBar.Style.NOTCHED_10
        );
        bossBar.addPlayer(player);
        bossBar.setPercent(1.0f);

        int preparation = Math.max(20, config.preparacionSegundos * 20);
        activeTrials.put(player.getUuid(), new Trial(player.getUuid(), bossBar, center, attempt, 0, preparation, new HashSet<>(), false, null, 0, 0, false, false, false, false, 0, null, voluntary));
        TrialCinematicNetworking.sendVisualEvent(player, TrialVisualEvent.START_TRIAL, Vec3d.ofCenter(center), 60,
            voluntary ? "Prueba de Vidas" : "Prueba de Revivir",
            voluntary ? "Sobrevive para recuperar una vida" : "Gana tu regreso al mundo");
        if (mutator != TrialMutator.NONE) {
            player.sendMessage(TextUtil.literal("&dMutador: &e" + mutator.displayName + " &7- " + mutator.description), false);
        }
        if (voluntary) {
            player.sendMessage(TextUtil.literal("&5Has iniciado una prueba voluntaria. &eSobrevive para recuperar una vida."), false);
            player.sendMessage(TextUtil.literal("&7Cooldown: &e" + config.trialVoluntarioCooldownMinutos + " minuto(s)&7."), false);
        } else {
            player.sendMessage(TextUtil.literal("&5Has entrado a la isla del End. &eSobrevive 4 oleadas y derrota al Coloso para revivir."), false);
            player.sendMessage(TextUtil.literal("&7Intento &e" + attempt + "&7/" + config.maxIntentos + "&7."), false);
        }
        return true;
    }

    private Trial startVictoryDelay(ServerPlayerEntity player, Trial trial) {
        discardMobs(getTrialWorld(player.getServer()), trial.mobIds());
        spawnWaveClearEffects((ServerWorld) player.getWorld(), trial.center(), trial.wave());
        spawnVictoryFireworks((ServerWorld) player.getWorld(), trial.center());
        int delay = Math.max(20, ModConfig.get().reviveTrial.segundosAntesDeRevivir * 20);
        trial.bossBar().setPercent(1.0f);
        trial.bossBar().setName(TextUtil.literal("&aFelicidades, superaste la prueba"));
        player.sendMessage(TextUtil.literal("&aFelicidades, superaste la prueba. &ePronto reviviras."), false);
        TrialCinematicNetworking.sendVisualEvent(player, TrialVisualEvent.TRIAL_COMPLETE, Vec3d.ofCenter(trial.center()), 80,
            "Trial completado", "Tu vida vuelve a ti");
        return trial.startVictoryDelay(delay);
    }

    private void finishVictory(ServerPlayerEntity player, Trial trial) {
        cleanupTrial(player.getServer(), trial);
        mod.getDataManager().setTrialState(player.getUuid(), STATE_ALIVE);
        if (trial.voluntary()) {
            int currentLives = mod.getLivesManager().getVidas(player.getUuid());
            int maxLives = mod.getLivesManager().getDefaultLives();
            int reward = ModConfig.get().reviveTrial.vidasAlGanarVoluntario;
            mod.getLivesManager().setVidas(player.getUuid(), Math.min(maxLives, currentLives + reward));
        } else {
            mod.getLivesManager().setVidas(player.getUuid(), ModConfig.get().reviveTrial.vidasAlGanar);
        }
        restoreInventory(player);
        mod.getLivesManager().restoreAfterRevive(player);
        mod.getSkillPassiveHandler().applyTrialVictoryBuff(player);
        if (mod.getSkillTreeManager() != null) {
            mod.getSkillTreeManager().recordReviveTrialVictory(player);
        }
        mod.getDataManager().recordTrialVictories(java.util.List.of(player.getUuid()));
        mod.getDailyMissionManager().onTrialComplete(player);
        if (TrialMutator.resolve(trial.center(), mod.getDataManager().getRealDay(), false) != TrialMutator.NONE) {
            mod.getRewardManager().giveFragments(player, ModConfig.get().trialMutators.fragmentosBonus);
        }
        if (trial.voluntary()) {
            player.sendMessage(TextUtil.literal("&aGanaste la prueba voluntaria. &eRecuperaste una vida y tu inventario regreso."), false);
        } else {
            player.sendMessage(TextUtil.literal("&aHas revivido y tu inventario original ha regresado."), false);
        }
    }

    private void updateBossBar(ServerPlayerEntity player, Trial trial, int alive) {
        ModConfig.ReviveTrial config = ModConfig.get().reviveTrial;
        if (trial.wave() >= config.oleadas) {
            updateBossHealthBar(player, trial, alive);
            return;
        }
        trial.bossBar().setPercent(Math.min(1.0f, Math.max(0.05f, trial.wave() / (float) config.oleadas)));
        if (trial.wave() <= 0) {
            trial.bossBar().setName(Text.literal(getTrialTitle(trial) + " \u00A77- \u00A7fPreparacion "
                + Math.max(1, trial.actionCooldown() / 20) + "s"));
            player.sendMessage(Text.literal("\u00A7dLa oleada comenzara pronto..."), true);
        } else if (alive > 0) {
            trial.bossBar().setName(Text.literal(getTrialTitle(trial) + " \u00A77- \u00A7fOleada "
                + trial.wave() + "/" + config.oleadas + " \u00A78| \u00A7c" + alive + " enemigos"));
        } else {
            trial.bossBar().setName(Text.literal(getTrialTitle(trial) + " \u00A77- \u00A7fSiguiente oleada "
                + Math.max(1, trial.actionCooldown() / 20) + "s"));
            player.sendMessage(Text.literal("\u00A7ePreparate para la siguiente oleada..."), true);
        }
    }

    private String getTrialTitle(Trial trial) {
        return trial.voluntary() ? "\u00A7dPrueba de Vidas" : "\u00A7dPrueba de Revivir";
    }

    private void updateBossHealthBar(ServerPlayerEntity player, Trial trial, int alive) {
        ZombieEntity boss = getBoss(player.getServer(), trial);
        if (boss != null && boss.isAlive()) {
            float health = Math.max(0.0f, boss.getHealth());
            float maxHealth = Math.max(1.0f, boss.getMaxHealth());
            String phase = trial.bossPhaseTwoTriggered() ? " \u00A74- Fase 2" : "";
            trial.bossBar().setPercent(Math.max(0.03f, Math.min(1.0f, health / maxHealth)));
            trial.bossBar().setName(Text.literal("\u00A75Coloso del Vacio" + phase + " \u00A77| \u00A7c" + Math.round(health) + "\u00A77/\u00A7c" + Math.round(maxHealth) + " HP"));
        } else if (alive > 0) {
            trial.bossBar().setPercent(0.08f);
            trial.bossBar().setName(Text.literal("\u00A75Coloso derrotado \u00A77| \u00A7cRemata " + alive + " esbirro(s)"));
        } else {
            trial.bossBar().setPercent(0.03f);
            trial.bossBar().setName(Text.literal("\u00A7aColoso derrotado"));
        }
    }

    private void updateVictoryDelay(ServerPlayerEntity player, Trial trial) {
        int seconds = Math.max(1, trial.actionCooldown() / 20);
        int total = Math.max(1, ModConfig.get().reviveTrial.segundosAntesDeRevivir * 20);
        trial.bossBar().setPercent(Math.max(0.05f, trial.actionCooldown() / (float) total));
        trial.bossBar().setName(Text.literal("\u00A7aPronto reviviras \u00A77- \u00A7f" + seconds + "s"));
        player.sendMessage(Text.literal("\u00A7aFelicidades, superaste la prueba. \u00A7eReviviras en " + seconds + "s."), true);
    }

    private WaveSpawnResult spawnWave(ServerPlayerEntity player, BlockPos center, int wave) {
        ServerWorld world = (ServerWorld) player.getWorld();
        int amount = getWaveSize(wave);
        Set<UUID> mobs = new HashSet<>();
        spawnWaveStartEffects(world, center, wave);
        if (wave >= ModConfig.get().reviveTrial.oleadas) {
            giveBossWaveUpgrade(player);
            player.sendMessage(TextUtil.literal("&5Oleada final &7- &dEl Coloso del Vacio ha despertado"), false);
        } else {
            player.sendMessage(TextUtil.literal("&5Oleada &e" + wave + "&5/" + ModConfig.get().reviveTrial.oleadas + " &7- &c" + amount + " enemigos"), false);
        }

        for (int i = 0; i < amount; i++) {
            boolean finalWave = wave >= ModConfig.get().reviveTrial.oleadas;
            HostileEntity mob = finalWave ? ModEntities.TRIAL_BOSS.create(world) : createTrialWaveMob(world, wave, i);
            if (mob == null) continue;
            BlockPos spawn = finalWave
                ? center.add(0, 18, 0)
                : findSafeSpawnPos(world, getWaveSpawnPos(center, wave, i), center);
            double angle = Math.atan2(center.getZ() - spawn.getZ(), center.getX() - spawn.getX());
            mob.refreshPositionAndAngles(
                spawn.getX() + 0.5,
                spawn.getY(),
                spawn.getZ() + 0.5,
                (float) Math.toDegrees(angle) - 90.0f,
                0.0f
            );
            mob.addCommandTag(TrialMobAppearance.REVIVE_TRIAL_TAG);
            if (finalWave) TrialMobAppearance.markBoss(mob);
            mob.setTarget(finalWave ? null : player);
            equipTrialMob(mob, wave, i);
            if (!finalWave) {
                boolean elite = wave >= 4 && i % 6 == 0;
                TrialMobAppearance.apply(mob, wave, elite);
                if (elite) TrialMobAppearance.markElite(mob);
            }
            TrialMobAppearance.reveal(mob);
            TrialMobAppearance.arrival(mob);
            world.spawnEntity(mob);
            if (mob instanceof ZombieEntity zombie) {
                mod.getZombieManager().applyScaling(zombie, mod.getZombieManager().getDay(world));
            }
            TrialMutator.resolve(center, mod.getDataManager().getRealDay(), false).apply(mob);
            if (finalWave && mob instanceof ZombieEntity zombie) {
                equipBossZombie(zombie);
                if (mob instanceof TrialBossEntity boss) {
                    boss.playBossState(TrialBossState.SPAWNING, BOSS_INTRO_TICKS);
                }
                mob.setAiDisabled(true);
                mob.setVelocity(0.0, -0.25, 0.0);
                mob.velocityModified = true;
                TrialCinematicNetworking.sendVisualEvent(player, TrialVisualEvent.BOSS_INTRO, mob.getPos(), BOSS_INTRO_TICKS,
                    "Coloso del Vacio", "El jefe del trial despierta");
                TrialCinematicNetworking.sendBossAnimation(player, mob.getId(), TrialBossAnimations.SPAWN_INTRO, BOSS_INTRO_TICKS);
                TrialCinematicNetworking.sendBossIntro(player, mob.getId(), mob.getPos().add(0.0, mob.getHeight() * 0.75, 0.0), BOSS_INTRO_TICKS, "El Coloso del Vacio desciende");
            }
            mobs.add(mob.getUuid());
        }
        return new WaveSpawnResult(mobs, null);
    }

    private HostileEntity createTrialWaveMob(ServerWorld world, int wave, int index) {
        int roll = Math.floorMod(wave * 31 + index * 17 + world.random.nextInt(100), 100);
        if (wave <= 1) {
            if (roll < 20) return ModEntities.TRIAL_WEAVER.create(world);
            if (roll < 35) return EntityType.SKELETON.create(world);
            return EntityType.ZOMBIE.create(world);
        }
        if (wave == 2) {
            if (roll < 24) return ModEntities.TRIAL_WEAVER.create(world);
            if (roll < 46) return EntityType.SKELETON.create(world);
            if (roll < 60) return EntityType.HUSK.create(world);
            return EntityType.ZOMBIE.create(world);
        }
        if (wave == 3) {
            if (roll < 18) return ModEntities.TRIAL_VENOM_WEAVER.create(world);
            if (roll < 42) return EntityType.SKELETON.create(world);
            if (roll < 60) return ModEntities.TRIAL_WEAVER.create(world);
            if (roll < 76) return EntityType.HUSK.create(world);
            return EntityType.ZOMBIE.create(world);
        }
        if (roll < 18) return EntityType.STRAY.create(world);
        if (roll < 36) return ModEntities.TRIAL_VENOM_WEAVER.create(world);
        if (roll < 58) return EntityType.SKELETON.create(world);
        if (roll < 74) return ModEntities.TRIAL_WEAVER.create(world);
        if (roll < 88) return EntityType.HUSK.create(world);
        return EntityType.ZOMBIE.create(world);
    }

    private BlockPos getWaveSpawnPos(BlockPos center, int wave, int index) {
        int arenaRadius = ModConfig.get().reviveTrial.radioArena;
        int radius = Math.max(14, arenaRadius - 12);
        int diagonal = Math.max(12, (int) Math.round(radius * 0.72));
        int[][] anchors = {
            {radius, 0}, {-radius, 0}, {0, radius}, {0, -radius},
            {diagonal, diagonal}, {-diagonal, diagonal}, {diagonal, -diagonal}, {-diagonal, -diagonal}
        };
        int[] anchor = anchors[Math.floorMod(index + wave, anchors.length)];
        int lane = (index / anchors.length) % 3 - 1;
        return center.add(anchor[0] + lane * 2, 2, anchor[1] - lane * 2);
    }

    private BlockPos findSafeSpawnPos(ServerWorld world, BlockPos preferred, BlockPos center) {
        int[][] offsets = {
            {0, 0}, {1, 0}, {-1, 0}, {0, 1}, {0, -1},
            {2, 0}, {-2, 0}, {0, 2}, {0, -2},
            {2, 2}, {-2, 2}, {2, -2}, {-2, -2},
            {3, 0}, {-3, 0}, {0, 3}, {0, -3}
        };
        for (int[] offset : offsets) {
            BlockPos base = preferred.add(offset[0], 0, offset[1]);
            for (int y = center.getY() + 6; y >= center.getY() - 2; y--) {
                BlockPos feet = new BlockPos(base.getX(), y, base.getZ());
                if (isSpawnSafe(world, feet, center)) {
                    return feet;
                }
            }
        }
        return findFallbackArenaSpawn(world, center);
    }

    private boolean isSpawnSafe(ServerWorld world, BlockPos feet, BlockPos center) {
        return isInsideArena(feet, center, ModConfig.get().reviveTrial.radioArena - 6)
            && world.getBlockState(feet).isAir()
            && world.getBlockState(feet.up()).isAir()
            && !world.getBlockState(feet.down()).isAir()
            && !world.getBlockState(feet.down()).isOf(Blocks.BARRIER)
            && !world.getBlockState(feet.down()).isOf(Blocks.END_ROD);
    }

    private BlockPos getPlayerStartPos(ServerWorld world, BlockPos center) {
        int radius = Math.max(10, ModConfig.get().reviveTrial.radioArena / 3);
        int[][] offsets = {
            {0, radius}, {radius, 0}, {-radius, 0}, {0, -radius},
            {radius / 2, radius / 2}, {-radius / 2, radius / 2},
            {radius / 2, -radius / 2}, {-radius / 2, -radius / 2}
        };
        for (int[] offset : offsets) {
            BlockPos spawn = findSafeSpawnPos(world, center.add(offset[0], 3, offset[1]), center);
            if (spawn.getSquaredDistance(center) > 6 * 6) {
                return spawn;
            }
        }
        return findFallbackArenaSpawn(world, center);
    }

    private BlockPos findFallbackArenaSpawn(ServerWorld world, BlockPos center) {
        int max = Math.max(8, ModConfig.get().reviveTrial.radioArena - 10);
        for (int r = 8; r <= max; r += 2) {
            for (int i = 0; i < 16; i++) {
                double angle = Math.PI * 2.0 * i / 16.0;
                BlockPos preferred = center.add((int) Math.round(Math.cos(angle) * r), 3,
                    (int) Math.round(Math.sin(angle) * r));
                for (int y = center.getY() + 8; y >= center.getY() + 1; y--) {
                    BlockPos feet = new BlockPos(preferred.getX(), y, preferred.getZ());
                    if (isSpawnSafe(world, feet, center)) {
                        return feet;
                    }
                }
            }
        }
        return center.add(0, 9, 10);
    }

    private boolean isInsideArena(BlockPos pos, BlockPos center, int radius) {
        double dx = pos.getX() + 0.5 - (center.getX() + 0.5);
        double dz = pos.getZ() + 0.5 - (center.getZ() + 0.5);
        return dx * dx + dz * dz <= radius * radius;
    }

    private int getWaveSize(int wave) {
        ModConfig.ReviveTrial config = ModConfig.get().reviveTrial;
        return switch (wave) {
            case 1 -> config.zombiesOleada1;
            case 2 -> config.zombiesOleada2;
            case 3 -> config.zombiesOleada3;
            case 4 -> config.zombiesOleada4;
            default -> 1;
        };
    }

    private void equipTrialMob(HostileEntity mob, int wave, int index) {
        if (wave >= ModConfig.get().reviveTrial.oleadas) {
            return;
        }
        if (mob instanceof ZombieEntity zombie) {
            equipZombie(zombie, wave, index);
            return;
        }
        if (mob.getType() == EntityType.SKELETON || mob.getType() == EntityType.STRAY) {
            mob.equipStack(EquipmentSlot.MAINHAND, new ItemStack(Items.BOW));
            if (wave >= 3) {
                mob.equipStack(EquipmentSlot.HEAD, new ItemStack(Items.CHAINMAIL_HELMET));
                var health = mob.getAttributeInstance(EntityAttributes.GENERIC_MAX_HEALTH);
                if (health != null) {
                    health.setBaseValue(mob.getMaxHealth() + 8.0 + wave * 2.0);
                    mob.setHealth(mob.getMaxHealth());
                }
            }
            return;
        }
        if (mob instanceof net.minecraft.entity.mob.SpiderEntity) {
            var speed = mob.getAttributeInstance(EntityAttributes.GENERIC_MOVEMENT_SPEED);
            if (speed != null) {
                speed.setBaseValue(Math.min(0.34, speed.getBaseValue() + 0.025 + wave * 0.005));
            }
            var health = mob.getAttributeInstance(EntityAttributes.GENERIC_MAX_HEALTH);
            if (health != null && wave >= 2) {
                health.setBaseValue(mob.getMaxHealth() + 5.0 + wave * 2.0);
                mob.setHealth(mob.getMaxHealth());
            }
        }
    }

    private void equipZombie(ZombieEntity zombie, int wave, int index) {
        if (wave >= 2 && index % 2 == 0) {
            zombie.equipStack(EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_SWORD));
            zombie.equipStack(EquipmentSlot.HEAD, new ItemStack(Items.CHAINMAIL_HELMET));
        }
        if (wave >= 3) {
            zombie.equipStack(EquipmentSlot.CHEST, new ItemStack(index == 0 ? Items.DIAMOND_CHESTPLATE : Items.CHAINMAIL_CHESTPLATE));
            if (index == 0) {
                zombie.setCustomName(Text.literal("\u00A75Guardian del Vacio"));
                var health = zombie.getAttributeInstance(net.minecraft.entity.attribute.EntityAttributes.GENERIC_MAX_HEALTH);
                if (health != null) {
                    health.setBaseValue(zombie.getMaxHealth() + 20.0);
                    zombie.setHealth(zombie.getMaxHealth());
                }
            }
        }
    }

    private void giveBossWaveUpgrade(ServerPlayerEntity player) {
        mod.getSkillPassiveHandler().applyBossStartBuff(player);
        player.equipStack(EquipmentSlot.HEAD, enchantedArmor(Items.DIAMOND_HELMET));
        player.equipStack(EquipmentSlot.CHEST, enchantedArmor(Items.DIAMOND_CHESTPLATE));
        player.equipStack(EquipmentSlot.LEGS, enchantedArmor(Items.DIAMOND_LEGGINGS));
        player.equipStack(EquipmentSlot.FEET, enchantedArmor(Items.DIAMOND_BOOTS));
        player.getInventory().setStack(player.getInventory().selectedSlot, enchantedSword());
        player.getInventory().markDirty();
        player.sendMessage(TextUtil.literal("&bTu equipo se fortalece: &fDiamante Proteccion III &7+ &fFilo II&7."), false);
    }

    private ItemStack enchantedArmor(net.minecraft.item.Item item) {
        ItemStack stack = new ItemStack(item);
        Map<net.minecraft.enchantment.Enchantment, Integer> enchantments = new HashMap<>();
        enchantments.put(Enchantments.PROTECTION, 3);
        EnchantmentHelper.set(enchantments, stack);
        return stack;
    }

    private ItemStack enchantedSword() {
        ItemStack stack = new ItemStack(Items.DIAMOND_SWORD);
        Map<net.minecraft.enchantment.Enchantment, Integer> enchantments = new HashMap<>();
        enchantments.put(Enchantments.SHARPNESS, 2);
        EnchantmentHelper.set(enchantments, stack);
        return stack;
    }

    private void equipBossZombie(ZombieEntity zombie) {
        ModConfig.ReviveTrial config = ModConfig.get().reviveTrial;
        zombie.setCustomName(Text.literal("\u00A75Coloso del Vacio"));
        zombie.setCustomNameVisible(true);
        zombie.setPersistent();
        zombie.equipStack(EquipmentSlot.MAINHAND, new ItemStack(Items.NETHERITE_AXE));
        zombie.equipStack(EquipmentSlot.HEAD, new ItemStack(Items.NETHERITE_HELMET));
        zombie.equipStack(EquipmentSlot.CHEST, new ItemStack(Items.NETHERITE_CHESTPLATE));
        zombie.equipStack(EquipmentSlot.LEGS, new ItemStack(Items.NETHERITE_LEGGINGS));
        zombie.equipStack(EquipmentSlot.FEET, new ItemStack(Items.NETHERITE_BOOTS));
        zombie.addStatusEffect(new StatusEffectInstance(StatusEffects.RESISTANCE, 20 * 60 * 10, 1, false, true));
        zombie.addStatusEffect(new StatusEffectInstance(StatusEffects.STRENGTH, 20 * 60 * 10, 1, false, true));
        zombie.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 20 * 60 * 10, 0, false, false));

        var healthAttr = zombie.getAttributeInstance(EntityAttributes.GENERIC_MAX_HEALTH);
        if (healthAttr != null) {
            healthAttr.setBaseValue(zombie.getMaxHealth() + config.jefeOleada5VidaExtra);
            zombie.setHealth(zombie.getMaxHealth());
        }
        var damageAttr = zombie.getAttributeInstance(EntityAttributes.GENERIC_ATTACK_DAMAGE);
        if (damageAttr != null) {
            damageAttr.setBaseValue(damageAttr.getBaseValue() + config.jefeOleada5DanoExtra);
        }
        var armorAttr = zombie.getAttributeInstance(EntityAttributes.GENERIC_ARMOR);
        if (armorAttr != null) {
            armorAttr.setBaseValue(armorAttr.getBaseValue() + config.jefeOleada5ArmaduraExtra);
        }
        var followAttr = zombie.getAttributeInstance(EntityAttributes.GENERIC_FOLLOW_RANGE);
        if (followAttr != null) {
            followAttr.setBaseValue(Math.max(followAttr.getBaseValue(), 48.0));
        }
    }

    private Trial tickBossMechanics(ServerPlayerEntity player, Trial trial) {
        ServerWorld world = (ServerWorld) player.getWorld();
        Trial recoveredTrial = recoverMissingBoss(world, player, trial);
        ZombieEntity boss = getBoss(player.getServer(), recoveredTrial);
        if (!(boss instanceof TrialBossEntity colossus) || !boss.isAlive()) {
            return recoveredTrial;
        }

        if (recoveredTrial.bossIntroTicks() > 0 || boss.isAiDisabled()) {
            return tickBossIntro(world, player, boss, recoveredTrial);
        }

        float ratio = boss.getHealth() / Math.max(1.0f, boss.getMaxHealth());
        boolean earlyMinions = recoveredTrial.bossEarlyMinionsTriggered();
        boolean phaseTwo = recoveredTrial.bossPhaseTwoTriggered();
        boolean finalMinions = recoveredTrial.bossFinalMinionsTriggered();
        boolean recovered = recoveredTrial.bossRecovered();
        int cooldown = recoveredTrial.bossMechanicCooldown();
        int lightningCooldown = recoveredTrial.lightningCooldown();

        if (!earlyMinions && ratio > 0.50f && ratio <= 0.66f && !colossus.isActionAnimating()) {
            playBossAnimation(player, boss, TrialBossState.SUMMONING, TrialBossAnimations.SUMMON_MINIONS, 50);
            spawnBossMinions(world, player, recoveredTrial.center(), recoveredTrial.mobIds(), 2);
            boss.addStatusEffect(new StatusEffectInstance(StatusEffects.SPEED, 20 * 8, 0, false, true));
            player.sendMessage(TextUtil.literal("&5El Coloso llama refuerzos del vacio."), false);
            earlyMinions = true;
            cooldown = 12 * 20;
        }

        if (!phaseTwo && ratio <= 0.50f) {
            colossus.combat().cancel();
            earlyMinions = true;
            playBossAnimation(player, boss, TrialBossState.PHASE_TRANSITION, TrialBossAnimations.PHASE_TRANSITION, ModConfig.get().visuals.phaseTransitionDurationTicks);
            TrialCinematicNetworking.sendVisualEvent(player, TrialVisualEvent.BOSS_PHASE_CHANGE, boss.getPos(), ModConfig.get().visuals.phaseTransitionDurationTicks,
                "Fase 2", "El Coloso absorbe energia del vacio");
            spawnBossMinions(world, player, recoveredTrial.center(), recoveredTrial.mobIds(), 4);
            healBossForStageTwo(boss);
            empowerBossStageTwo(boss);
            spawnVisualLightning(world, boss.getBlockPos());
            player.sendMessage(TextUtil.literal("&4El Coloso entra en Fase 2 y absorbe energia del vacio."), false);
            phaseTwo = true;
            cooldown = 12 * 20;
            lightningCooldown = 6 * 20;
        }

        if (phaseTwo && !finalMinions && ratio <= 0.25f && !colossus.isActionAnimating()) {
            playBossAnimation(player, boss, TrialBossState.SUMMONING, TrialBossAnimations.SUMMON_MINIONS, 50);
            spawnBossMinions(world, player, recoveredTrial.center(), recoveredTrial.mobIds(), 3);
            boss.addStatusEffect(new StatusEffectInstance(StatusEffects.SPEED, 20 * 10, 1, false, true));
            player.sendMessage(TextUtil.literal("&4El Coloso abre una grieta final."), false);
            finalMinions = true;
            cooldown = 10 * 20;
        }

        double distanceToBoss = boss.squaredDistanceTo(player);
        double distanceToCenter = player.squaredDistanceTo(recoveredTrial.center().getX() + 0.5, recoveredTrial.center().getY() + 2.0, recoveredTrial.center().getZ() + 0.5);
        if (cooldown <= 0 && distanceToBoss > 12.0 * 12.0) {
            boss.addStatusEffect(new StatusEffectInstance(StatusEffects.SPEED, 20 * 5, 1, false, true));
            player.sendMessage(TextUtil.literal("&5El Coloso acelera para alcanzarte."), true);
            cooldown = 12 * 20;
        }

        int radius = ModConfig.get().reviveTrial.radioArena;
        if (phaseTwo && lightningCooldown <= 0 && colossus.combat().begin(colossus, player,
            ColossusCombat.Attack.FANGS, null, recoveredTrial.center(), radius)) {
            lightningCooldown = 14 * 20;
        }
        colossus.combat().tick(colossus, java.util.List.of(player), recoveredTrial.center(), radius, phaseTwo, false);

        if (phaseTwo && !colossus.combat().isActive() && distanceToCenter > 22.0 * 22.0) {
            double dx = (recoveredTrial.center().getX() + 0.5) - player.getX();
            double dz = (recoveredTrial.center().getZ() + 0.5) - player.getZ();
            double length = Math.max(0.1, Math.sqrt(dx * dx + dz * dz));
            player.addVelocity(dx / length * 0.25, 0.12, dz / length * 0.25);
            player.velocityModified = true;
            player.sendMessage(TextUtil.literal("&5La energia del Coloso te empuja al centro."), true);
        }

        return recoveredTrial.withBossMechanics(recoveredTrial.bossId(), cooldown, lightningCooldown, earlyMinions, phaseTwo, finalMinions, recovered);
    }

    private Trial tickBossIntro(ServerWorld world, ServerPlayerEntity player, ZombieEntity boss, Trial trial) {
        if (trial.bossIntroTicks() > 0) {
            lockPlayerForBossIntro(player);
            boss.setAiDisabled(true);
            boss.setNoGravity(false);
            boss.setTarget(null);
            if (!boss.isOnGround()) {
                boss.setVelocity(0.0, -0.35, 0.0);
                boss.velocityModified = true;
            }
            if (trial.bossIntroTicks() % 5 == 0) {
                world.spawnParticles(ParticleTypes.DRAGON_BREATH, boss.getX(), boss.getY() + 1.2, boss.getZ(), 18, 0.7, 0.7, 0.7, 0.02);
                world.spawnParticles(ParticleTypes.ELECTRIC_SPARK, boss.getX(), boss.getY() + 1.0, boss.getZ(), 10, 0.5, 0.5, 0.5, 0.05);
            }
            if (trial.bossIntroTicks() == BOSS_INTRO_TICKS - 10) {
                player.sendMessage(TextUtil.literal("&5El Coloso del Vacio desciende sobre la arena."), false);
            }
            return trial;
        }

        boss.setAiDisabled(false);
        boss.setTarget(player);
        playBossAnimation(player, boss, TrialBossState.ROARING, TrialBossAnimations.ROAR, 45);
        restoreBossCamera(world, player, trial);
        unlockPlayerAfterBossIntro(player);
        spawnBossImpactEffects(world, boss.getBlockPos(), trial.center());
        player.sendMessage(TextUtil.literal("&4El Coloso del Vacio ha descendido."), false);
        return trial.withBossIntroTicks(0).withBossCamera(null);
    }

    private void playBossAnimation(ServerPlayerEntity player, ZombieEntity boss, TrialBossState state, String animation, int durationTicks) {
        if (boss instanceof TrialBossEntity trialBoss) {
            trialBoss.playBossState(state, durationTicks);
        }
        TrialCinematicNetworking.sendBossAnimation(player, boss.getId(), animation, durationTicks);
    }

    private void lockPlayerForBossIntro(ServerPlayerEntity player) {
        player.setVelocity(0.0, 0.0, 0.0);
        player.velocityModified = true;
        player.fallDistance = 0.0f;
        player.setInvulnerable(true);
        player.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 30, 10, false, false));
        player.addStatusEffect(new StatusEffectInstance(StatusEffects.RESISTANCE, 30, 4, false, false));
    }

    private void unlockPlayerAfterBossIntro(ServerPlayerEntity player) {
        if (player.getCameraEntity() != player) {
            player.setCameraEntity(player);
        }
        player.setInvulnerable(false);
        player.fallDistance = 0.0f;
        player.removeStatusEffect(StatusEffects.SLOWNESS);
    }

    private void restoreBossCamera(ServerWorld world, ServerPlayerEntity player, Trial trial) {
        if (player.getCameraEntity() != player) {
            player.setCameraEntity(player);
        }
    }

    private void discardBossCamera(ServerWorld world, Trial trial) {
        if (trial.bossIntroCamera() == null) return;
        Entity camera = world.getEntity(trial.bossIntroCamera());
        if (camera != null) camera.discard();
    }

    private void healBossForStageTwo(ZombieEntity boss) {
        float maxHealth = Math.max(1.0f, boss.getMaxHealth());
        boss.setHealth(Math.min(maxHealth, boss.getHealth() + maxHealth * 0.5f));
    }

    private void empowerBossStageTwo(ZombieEntity boss) {
        boss.addStatusEffect(new StatusEffectInstance(StatusEffects.SPEED, 20 * 12, 1, false, true));
        boss.addStatusEffect(new StatusEffectInstance(StatusEffects.STRENGTH, 20 * 60 * 10, 2, false, true));
        var damageAttr = boss.getAttributeInstance(EntityAttributes.GENERIC_ATTACK_DAMAGE);
        if (damageAttr != null) {
            damageAttr.setBaseValue(damageAttr.getBaseValue() + 2.0);
        }
    }

    private void spawnVisualLightning(ServerWorld world, BlockPos pos) {
        LightningEntity lightning = EntityType.LIGHTNING_BOLT.create(world);
        if (lightning != null) {
            lightning.refreshPositionAfterTeleport(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
            lightning.setCosmetic(true);
            world.spawnEntity(lightning);
        }
        world.spawnParticles(ParticleTypes.ELECTRIC_SPARK, pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5, 32, 0.8, 1.2, 0.8, 0.08);
        world.playSound(null, pos, SoundEvents.ENTITY_LIGHTNING_BOLT_IMPACT, SoundCategory.HOSTILE, 0.8f, 1.2f);
    }

    private void spawnWaveStartEffects(ServerWorld world, BlockPos center, int wave) {
        int radius = Math.max(8, ModConfig.get().reviveTrial.radioArena - 8);
        int[][] anchors = {
            {radius, 0}, {-radius, 0}, {0, radius}, {0, -radius}
        };
        int strikes = wave >= ModConfig.get().reviveTrial.oleadas ? anchors.length : Math.min(wave + 1, anchors.length);
        for (int i = 0; i < strikes; i++) {
            int[] anchor = anchors[Math.floorMod(i + wave, anchors.length)];
            spawnVisualLightning(world, center.add(anchor[0], 3, anchor[1]));
        }
        world.spawnParticles(ParticleTypes.DRAGON_BREATH, center.getX() + 0.5, center.getY() + 3.4, center.getZ() + 0.5, 70, 5.5, 0.9, 5.5, 0.03);
        world.playSound(null, center, SoundEvents.ENTITY_WITHER_SPAWN, SoundCategory.HOSTILE, 0.45f, 1.25f);
    }

    private void spawnWaveClearEffects(ServerWorld world, BlockPos center, int wave) {
        world.spawnParticles(ParticleTypes.END_ROD, center.getX() + 0.5, center.getY() + 3.0, center.getZ() + 0.5, 80, 6.0, 1.2, 6.0, 0.06);
        world.spawnParticles(ParticleTypes.ELECTRIC_SPARK, center.getX() + 0.5, center.getY() + 3.4, center.getZ() + 0.5, 55, 4.5, 0.8, 4.5, 0.08);
        world.playSound(null, center, SoundEvents.BLOCK_BEACON_ACTIVATE, SoundCategory.PLAYERS, 0.8f, 1.0f + Math.min(0.4f, wave * 0.08f));
    }

    private void spawnBossImpactEffects(ServerWorld world, BlockPos bossPos, BlockPos center) {
        spawnVisualLightning(world, bossPos);
        int[][] offsets = {{4, 0}, {-4, 0}, {0, 4}, {0, -4}};
        for (int[] offset : offsets) {
            spawnVisualLightning(world, center.add(offset[0], 3, offset[1]));
        }
        world.spawnParticles(ParticleTypes.EXPLOSION, bossPos.getX() + 0.5, bossPos.getY() + 1.0, bossPos.getZ() + 0.5, 4, 0.8, 0.4, 0.8, 0.02);
        world.spawnParticles(ParticleTypes.DRAGON_BREATH, bossPos.getX() + 0.5, bossPos.getY() + 1.0, bossPos.getZ() + 0.5, 90, 2.5, 0.8, 2.5, 0.04);
        world.playSound(null, bossPos, SoundEvents.ENTITY_GENERIC_EXPLODE, SoundCategory.HOSTILE, 0.9f, 0.65f);
    }

    private void spawnVictoryFireworks(ServerWorld world, BlockPos center) {
        int[][] offsets = {
            {0, 0}, {5, 0}, {-5, 0}, {0, 5}, {0, -5}, {4, 4}, {-4, -4}
        };
        for (int i = 0; i < offsets.length; i++) {
            int[] offset = offsets[i];
            ItemStack rocket = createVictoryRocket(i);
            FireworkRocketEntity firework = new FireworkRocketEntity(
                world,
                rocket,
                center.getX() + 0.5 + offset[0],
                center.getY() + 5.0,
                center.getZ() + 0.5 + offset[1],
                true
            );
            world.spawnEntity(firework);
        }
        world.playSound(null, center, SoundEvents.ENTITY_FIREWORK_ROCKET_LAUNCH, SoundCategory.PLAYERS, 1.0f, 1.0f);
    }

    private ItemStack createVictoryRocket(int index) {
        ItemStack rocket = new ItemStack(Items.FIREWORK_ROCKET);
        NbtCompound fireworks = rocket.getOrCreateSubNbt("Fireworks");
        fireworks.putByte("Flight", (byte) 2);

        int[][] palettes = {
            {0xAA00FF, 0xFFD700, 0x55FF55},
            {0x55FFFF, 0xFF55FF, 0xFFFFFF},
            {0xFF5555, 0xFFFF55, 0x5555FF}
        };
        int[] colors = palettes[Math.floorMod(index, palettes.length)];
        NbtCompound explosion = new NbtCompound();
        explosion.putByte("Type", (byte) (index % 2 == 0 ? 1 : 2));
        explosion.putIntArray("Colors", colors);
        explosion.putBoolean("Flicker", true);
        explosion.putBoolean("Trail", true);

        NbtList explosions = new NbtList();
        explosions.add(explosion);
        fireworks.put("Explosions", explosions);
        return rocket;
    }

    private void spawnArenaAmbientEffects(ServerWorld world, BlockPos center) {
        TrialArenaAtmosphere.emit(world, center, ModConfig.get().reviveTrial.radioArena, false);
    }

    private ZombieEntity getBoss(MinecraftServer server, Trial trial) {
        if (trial.bossId() == null) return null;
        Entity entity = getTrialWorld(server).getEntity(trial.bossId());
        return entity instanceof ZombieEntity zombie ? zombie : null;
    }

    private Trial recoverMissingBoss(ServerWorld world, ServerPlayerEntity player, Trial trial) {
        if (trial.bossId() == null || trial.bossRecovered()) {
            return trial;
        }
        Entity current = world.getEntity(trial.bossId());
        if (current instanceof ZombieEntity) {
            return trial;
        }

        ZombieEntity boss = ModEntities.TRIAL_BOSS.create(world);
        if (boss == null) {
            return trial.withBossMechanics(trial.bossId(), trial.bossMechanicCooldown(), trial.lightningCooldown(), trial.bossEarlyMinionsTriggered(), trial.bossPhaseTwoTriggered(), trial.bossFinalMinionsTriggered(), true);
        }
        BlockPos spawn = findSafeSpawnPos(world, trial.center().add(0, 2, 0), trial.center());
        boss.refreshPositionAndAngles(spawn.getX() + 0.5, spawn.getY(), spawn.getZ() + 0.5, player.getYaw(), 0.0f);
        boss.addCommandTag(TrialMobAppearance.REVIVE_TRIAL_TAG);
        TrialMobAppearance.markBoss(boss);
        boss.setTarget(player);
        TrialMobAppearance.reveal(boss);
        world.spawnEntity(boss);
        mod.getZombieManager().applyScaling(boss, mod.getZombieManager().getDay(world));
        equipBossZombie(boss);
        trial.mobIds().add(boss.getUuid());
        player.sendMessage(TextUtil.literal("&5El Coloso vuelve al campo de batalla."), false);
        return trial.withBossMechanics(boss.getUuid(), 8 * 20, 8 * 20, trial.bossEarlyMinionsTriggered(), trial.bossPhaseTwoTriggered(), trial.bossFinalMinionsTriggered(), true);
    }

    private void keepTrialMobsInsideArena(ServerWorld world, Trial trial) {
        for (UUID uuid : new HashSet<>(trial.mobIds())) {
            Entity entity = world.getEntity(uuid);
            if (entity == null || !entity.isAlive()) continue;
            if (TrialArenaSafety.outside(entity, trial.center(), ModConfig.get().reviveTrial.radioArena)
                || entity.getY() > trial.center().getY() + 24) {
                teleportMobToArena(world, entity, trial.center());
            }
        }
    }

    private void teleportMobToArena(ServerWorld world, Entity entity, BlockPos center) {
        BlockPos safe = getMobReturnPos(world, center);
        entity.refreshPositionAndAngles(safe.getX() + 0.5, safe.getY(), safe.getZ() + 0.5, entity.getYaw(), entity.getPitch());
        TrialArenaSafety.resetFall(entity);
        if (entity instanceof TrialBossEntity colossus) colossus.combat().interrupt(colossus);
        if (entity instanceof com.egologic.mcextremo.trial.combat.TrialWaveActor actor) actor.mcextremo$cancelAction();
        if (entity instanceof HostileEntity hostile) {
            if (world.getClosestPlayer(hostile, 64.0) instanceof ServerPlayerEntity player) {
                hostile.setTarget(player);
            }
        }
    }

    private BlockPos getMobReturnPos(ServerWorld world, BlockPos center) {
        int radius = Math.max(12, ModConfig.get().reviveTrial.radioArena - 14);
        for (int i = 0; i < 16; i++) {
            double angle = Math.PI * 2.0 * i / 16.0;
            BlockPos preferred = center.add((int) Math.round(Math.cos(angle) * radius), 3,
                (int) Math.round(Math.sin(angle) * radius));
            BlockPos safe = findSafeSpawnPos(world, preferred, center);
            if (safe.getSquaredDistance(center) > 8 * 8) {
                return safe;
            }
        }
        return findFallbackArenaSpawn(world, center);
    }

    private void spawnBossMinions(ServerWorld world, ServerPlayerEntity player, BlockPos center, Set<UUID> mobIds, int count) {
        for (int i = 0; i < count; i++) {
            ZombieEntity zombie = EntityType.ZOMBIE.create(world);
            if (zombie == null) continue;
            BlockPos preferred = center.add((i % 2 == 0 ? 10 : -10), 2, (i - 1) * 5);
            BlockPos spawn = findSafeSpawnPos(world, preferred, center);
            spawnVisualLightning(world, spawn);
            double angle = Math.atan2(center.getZ() - spawn.getZ(), center.getX() - spawn.getX());
            zombie.refreshPositionAndAngles(spawn.getX() + 0.5, spawn.getY(), spawn.getZ() + 0.5, (float) Math.toDegrees(angle) - 90.0f, 0.0f);
            zombie.addCommandTag(TrialMobAppearance.REVIVE_TRIAL_TAG);
            TrialMobAppearance.markElite(zombie);
            zombie.setTarget(player);
            zombie.equipStack(EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_SWORD));
            zombie.equipStack(EquipmentSlot.HEAD, new ItemStack(Items.CHAINMAIL_HELMET));
            TrialMobAppearance.apply(zombie, 5, true);
            TrialMobAppearance.reveal(zombie);
            TrialMobAppearance.arrival(zombie);
            world.spawnEntity(zombie);
            mod.getZombieManager().applyScaling(zombie, mod.getZombieManager().getDay(world));
            mobIds.add(zombie.getUuid());
        }
    }

    private int countAliveMobs(ServerWorld world, Set<UUID> mobIds) {
        int alive = 0;
        for (UUID uuid : mobIds) {
            Entity entity = world.getEntity(uuid);
            if (entity != null && entity.isAlive()) {
                alive++;
            }
        }
        return alive;
    }

    private void cleanupTrial(MinecraftServer server, Trial trial) {
        trial.bossBar().clearPlayers();
        ServerWorld world = getTrialWorld(server);
        ServerPlayerEntity player = server.getPlayerManager().getPlayer(trial.uuid());
        if (player != null) {
            restoreBossCamera(world, player, trial);
        } else {
            discardBossCamera(world, trial);
        }
        discardMobs(world, trial.mobIds());
        cleanupArenaEntities(world, trial.center(), ModConfig.get().reviveTrial.radioArena);
        if (ModConfig.get().reviveTrial.limpiarIslaAlTerminar) {
            islandBuilder.clearIsland(world, trial.center(), ModConfig.get().reviveTrial.radioArena);
        }
    }

    private void cleanupArenaEntities(ServerWorld world, BlockPos center, int radius) {
        Box box = arenaBox(center, radius);
        for (Entity entity : world.getEntitiesByClass(Entity.class, box, entity -> shouldCleanupArenaEntity(entity, center, radius))) {
            entity.discard();
        }
    }

    private boolean shouldCleanupArenaEntity(Entity entity, BlockPos center, int radius) {
        if (entity instanceof ServerPlayerEntity) return false;
        if (!isInsideArena(entity, center, radius + 8)) return false;
        return entity instanceof ItemEntity
            || entity instanceof ExperienceOrbEntity
            || entity instanceof EndermanEntity
            || entity instanceof HostileEntity;
    }

    private void removeEndermenInsideArena(ServerWorld world, BlockPos center, int radius) {
        for (EndermanEntity enderman : world.getEntitiesByClass(EndermanEntity.class, arenaBox(center, radius), enderman -> isInsideArena(enderman, center, radius + 8))) {
            enderman.discard();
        }
    }

    private Box arenaBox(BlockPos center, int radius) {
        int clearRadius = radius + 16;
        return new Box(
            center.getX() - clearRadius, center.getY() - 10, center.getZ() - clearRadius,
            center.getX() + clearRadius, center.getY() + 24, center.getZ() + clearRadius
        );
    }

    private boolean isInsideArena(Entity entity, BlockPos center, int radius) {
        double dx = entity.getX() - (center.getX() + 0.5);
        double dz = entity.getZ() - (center.getZ() + 0.5);
        return dx * dx + dz * dz <= radius * radius
            && entity.getY() >= center.getY() - 10
            && entity.getY() <= center.getY() + 24;
    }

    private void discardMobs(ServerWorld world, Set<UUID> mobIds) {
        for (UUID uuid : mobIds) {
            Entity entity = world.getEntity(uuid);
            if (entity != null) {
                entity.discard();
            }
        }
    }

    private void keepPlayerInsideArena(ServerPlayerEntity player, BlockPos center) {
        ServerWorld world = getTrialWorld(player.getServer());
        if (world == null) return;
        if (player.getWorld() == world && !TrialArenaSafety.outside(player, center, ModConfig.get().reviveTrial.radioArena)) return;
        BlockPos safe = findSafeSpawnPos(world, center.add(9, 3, 0), center);
        player.teleport(world, safe.getX() + .5, safe.getY(), safe.getZ() + .5, player.getYaw(), player.getPitch());
        TrialArenaSafety.resetFall(player);
        player.sendMessage(TextUtil.literal("&cLa isla no te deja escapar."), true);
    }

    private void giveTrialKit(ServerPlayerEntity player) {
        player.getInventory().insertStack(enchantedTrialSword());
        player.getInventory().insertStack(new ItemStack(Items.SHIELD));
        player.equipStack(EquipmentSlot.HEAD, enchantedTrialArmor(Items.IRON_HELMET));
        player.equipStack(EquipmentSlot.CHEST, enchantedTrialArmor(Items.IRON_CHESTPLATE));
        player.equipStack(EquipmentSlot.LEGS, enchantedTrialArmor(Items.IRON_LEGGINGS));
        player.equipStack(EquipmentSlot.FEET, enchantedTrialArmor(Items.IRON_BOOTS));
        player.getInventory().insertStack(new ItemStack(Items.BREAD, 48));
        player.getInventory().insertStack(new ItemStack(Items.COOKED_BEEF, 32));
        player.getInventory().insertStack(new ItemStack(Items.GOLDEN_APPLE, 16));
        ItemStack healing = PotionUtil.setPotion(new ItemStack(Items.SPLASH_POTION, 8), Potions.HEALING);
        player.getInventory().insertStack(healing);
    }

    private ItemStack enchantedTrialArmor(net.minecraft.item.Item item) {
        ItemStack stack = new ItemStack(item);
        Map<net.minecraft.enchantment.Enchantment, Integer> enchantments = new HashMap<>();
        enchantments.put(Enchantments.PROTECTION, 2);
        enchantments.put(Enchantments.UNBREAKING, 1);
        EnchantmentHelper.set(enchantments, stack);
        return stack;
    }

    private ItemStack enchantedTrialSword() {
        ItemStack stack = new ItemStack(Items.IRON_SWORD);
        Map<net.minecraft.enchantment.Enchantment, Integer> enchantments = new HashMap<>();
        enchantments.put(Enchantments.SHARPNESS, 2);
        enchantments.put(Enchantments.UNBREAKING, 1);
        EnchantmentHelper.set(enchantments, stack);
        return stack;
    }

    private void saveAndHideInventory(ServerPlayerEntity player) {
        savedInventories.computeIfAbsent(player.getUuid(), uuid -> {
            if (mod.getDataManager().hasTrialInventory(uuid)) {
                List<ItemStack> persisted = mod.getDataManager().loadTrialInventory(uuid, player.getInventory().size());
                return new SavedInventory(persisted != null ? persisted : List.of());
            }

            List<ItemStack> slots = new ArrayList<>();
            for (int i = 0; i < player.getInventory().size(); i++) {
                slots.add(player.getInventory().getStack(i).copy());
            }
            mod.getDataManager().saveTrialInventory(uuid, slots);
            return new SavedInventory(slots);
        });
        clearPlayerInventory(player);
    }

    private void restoreInventory(ServerPlayerEntity player) {
        SavedInventory saved = savedInventories.remove(player.getUuid());
        List<ItemStack> persisted = mod.getDataManager().loadTrialInventory(player.getUuid(), player.getInventory().size());
        List<ItemStack> slots = saved != null && !saved.slots().isEmpty() ? saved.slots() : persisted;
        if (slots == null) {
            mod.getDataManager().clearTrialInventory(player.getUuid());
            return;
        }

        clearPlayerInventory(player);
        for (int i = 0; i < player.getInventory().size() && i < slots.size(); i++) {
            player.getInventory().setStack(i, slots.get(i).copy());
        }
        player.getInventory().markDirty();
        player.getServer().getPlayerManager().savePlayerData(player);
        mod.getDataManager().clearTrialInventory(player.getUuid());
    }

    private void clearPlayerInventory(ServerPlayerEntity player) {
        for (int i = 0; i < player.getInventory().size(); i++) {
            player.getInventory().setStack(i, ItemStack.EMPTY);
        }
        player.getInventory().markDirty();
    }

    private BlockPos getIslandCenter(UUID uuid, ModConfig.ReviveTrial config, int attempt) {
        int slot = Math.floorMod(uuid.hashCode(), 10_000);
        int gridX = slot % 100;
        int gridZ = slot / 100;
        int spacing = config.distanciaEntreIslas;
        int attemptOffset = (attempt - 1) * spacing / 3;
        int x = (int) Math.round(config.x) + (gridX - 50) * spacing + attemptOffset;
        int z = (int) Math.round(config.z) + (gridZ - 50) * spacing + attemptOffset;
        int y = (int) Math.round(config.y);
        return new BlockPos(x, y, z);
    }







































    private int getAttemptFromState(UUID uuid) {
        return STATE_RETRY.equals(mod.getDataManager().getTrialState(uuid)) ? 2 : 1;
    }

    private ServerWorld getTrialWorld(MinecraftServer server) {
        String configured = ModConfig.get().reviveTrial.world;
        if ("nether".equalsIgnoreCase(configured) || "minecraft:the_nether".equalsIgnoreCase(configured)) {
            ServerWorld nether = server.getWorld(World.NETHER);
            return nether != null ? nether : server.getOverworld();
        }
        if ("end".equalsIgnoreCase(configured) || "minecraft:the_end".equalsIgnoreCase(configured)) {
            ServerWorld end = server.getWorld(World.END);
            return end != null ? end : server.getOverworld();
        }
        for (ServerWorld world : server.getWorlds()) {
            if (world.getRegistryKey().getValue().toString().equals(configured)) return world;
        }
        ServerWorld end = server.getWorld(World.END);
        return end != null ? end : server.getOverworld();
    }
}
