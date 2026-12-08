package com.egologic.mcextremo.zombie.listener;

import com.egologic.mcextremo.MCExtremo;
import com.egologic.mcextremo.config.ModConfig;
import com.egologic.mcextremo.zombie.ai.ZombieBlockBreakGoal;
import com.egologic.mcextremo.zombie.ai.ZombieBuildGoal;
import com.egologic.mcextremo.zombie.ai.ZombieCoordinationGoal;
import com.egologic.mcextremo.zombie.ai.ZombieSightGoal;
import com.egologic.mcextremo.zombie.DifficultyPhase;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.minecraft.entity.ai.goal.BreakDoorGoal;
import net.minecraft.entity.ai.goal.GoalSelector;
import net.minecraft.entity.ai.goal.LongDoorInteractGoal;
import net.minecraft.entity.ai.goal.ZombieAttackGoal;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.mob.ZombieEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.world.Difficulty;

import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class ZombieGoalListener {
    private static final Set<UUID> initializedZombies = ConcurrentHashMap.newKeySet();

    public static void register(MCExtremo mod) {
        ServerEntityEvents.ENTITY_LOAD.register((entity, world) -> {
            if (entity instanceof ZombieEntity zombie) {
                initializeZombie(zombie, (ServerWorld) world, mod);
            }
        });
        ServerEntityEvents.ENTITY_UNLOAD.register((entity, world) -> {
            if (entity instanceof ZombieEntity zombie) initializedZombies.remove(zombie.getUuid());
        });
    }

    public static void initializeLoadedZombies(net.minecraft.server.MinecraftServer server, MCExtremo mod) {
        for (ServerWorld world : server.getWorlds()) {
            for (var entity : world.iterateEntities()) {
                if (entity instanceof ZombieEntity zombie) initializeZombie(zombie, world, mod);
            }
        }
    }

    public static void resetSession() {
        initializedZombies.clear();
    }

    private static void initializeZombie(ZombieEntity zombie, ServerWorld world, MCExtremo mod) {
        if (zombie.getCommandTags().contains("mcextremo_trial")) return;
        if (zombie.getCommandTags().contains("mcextremo_event_trial")) return;
        if (mod == null || !mod.isServerSessionReady(world.getServer())) return;
        if (!initializedZombies.add(zombie.getUuid())) return;
        int day = mod.getZombieManager().getDay(world);
        mod.getZombieManager().applyScaling(zombie, day);
        addGoals(zombie, mod);
    }

    private static void addGoals(ZombieEntity zombie, MCExtremo mod) {
        ModConfig config = ModConfig.get();
        if (config == null) return;
        ModConfig.Zombies zombies = config.zombies;
        if (zombies == null) return;
        int day = 0;
        if (mod != null && mod.getZombieManager() != null && zombie.getWorld() instanceof ServerWorld world) {
            day = mod.getZombieManager().getDay(world);
        }
        DifficultyPhase phase = mod.getZombieManager().getPhase(day);

        MobEntity mob = (MobEntity) zombie;
        GoalSelector goals = mob.goalSelector;

        if (zombies.inteligencia.activado) {
            if (phase.hasDoors() && zombies.inteligencia.romperPuertas) {
                goals.add(1, new BreakDoorGoal(zombie, difficulty ->
                    difficulty == Difficulty.HARD || difficulty == Difficulty.NORMAL));
            }

            if (phase.hasDoors() && zombies.inteligencia.abrirPuertas) {
                goals.add(2, new LongDoorInteractGoal(zombie, true));
            }

            if (zombies.inteligencia.saltarAlJugador) {
                goals.add(3, new ZombieAttackGoal(zombie, 1.2D, false));
            }

            if (phase.hasCoordination() && zombies.inteligencia.coordinarAtaque) {
                goals.add(1, new ZombieCoordinationGoal(zombie, zombies.inteligencia.rangoCoordinacion, mod.getZombieManager()));
            }
        }

        if (zombies.construirBloques.activado) {
            goals.add(1, new ZombieBuildGoal(zombie, zombies.construirBloques.alturaMaxima, mod.getZombieManager()));
        }

        if (zombies.romperBloques.activado) {
            int intelligence = mod != null && mod.getZombieManager() != null
                ? mod.getZombieManager().getIntelligenceLevel(day) : 0;
            int breakTime = mod != null && mod.getZombieManager() != null
                ? Math.min(zombies.romperBloques.tiempoBase, mod.getZombieManager().getBreakTimeForLevel(intelligence))
                : zombies.romperBloques.tiempoBase;
            goals.add(2, new ZombieBlockBreakGoal(zombie, breakTime, mod.getZombieManager()));
        }

        if (zombies.horda.activado) {
            goals.add(3, new ZombieSightGoal(zombie, mod.getReviveTrialManager(), mod.getZombieManager(), mod.getZombieHordeManager()));
        }
    }
}
