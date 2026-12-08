package com.egologic.mcextremo.zombie;

import com.egologic.mcextremo.MCExtremo;
import com.egologic.mcextremo.config.ModConfig;
import com.egologic.mcextremo.zombie.DifficultyPhase;
import com.egologic.mcextremo.util.TextUtil;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.mob.ZombieEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import com.egologic.mcextremo.data.DataManager;

public class ZombieManager {
    private final MCExtremo mod;
    private int announceTickCounter = 0;
    private DifficultyPhase lastAnnouncedPhase = null;

    public ZombieManager(MCExtremo mod) {
        this.mod = mod;
    }

    public int getDay(ServerWorld world) {
        DataManager dm = mod.getDataManager();
        int rawDay = Math.max(0, (int) (world.getTimeOfDay() / 24000L));
        int lastRawDay = dm.getLastObservedWorldDay();

        if (lastRawDay < 0) {
            if (dm.getRealDay() == 0 && rawDay > 0) {
                dm.setRealDay(rawDay);
            }
            dm.setLastObservedWorldDay(rawDay);
            return dm.getRealDay();
        }

        if (rawDay > lastRawDay) {
            dm.setRealDay(dm.getRealDay() + (rawDay - lastRawDay));
        }
        dm.setLastObservedWorldDay(rawDay);

        return dm.getRealDay();
    }

    public void skipDays(ServerWorld world, int days) {
        DataManager dm = mod.getDataManager();
        dm.setRealDay(dm.getRealDay() + days);
        dm.save();
    }

    public void tick(ServerWorld world) {
        announceTickCounter++;
        if (announceTickCounter < 200) return;
        announceTickCounter = 0;

        int day = getDay(world);
        DifficultyPhase phase = getPhase(day);
        if (lastAnnouncedPhase == null) {
            lastAnnouncedPhase = phase;
            return;
        }

        if (phase != lastAnnouncedPhase) {
            lastAnnouncedPhase = phase;
            broadcastThreatChange(phase);
        }
    }

    public void resetSession() {
        announceTickCounter = 0;
        lastAnnouncedPhase = null;
    }

    public DifficultyPhase getPhase(int day) {
        return DifficultyPhase.fromLevel(getProgressionLevel(day));
    }

    public double getMultiplier(int day) {
        return roundMultiplier(1.0 + getProgressionLevel(day) * 0.15);
    }

    public int getProgressionLevel(int day) {
        ModConfig.DificultadProgresiva config = ModConfig.get().dificultad;
        if (!config.activada) return 0;
        return Math.min(config.nivelMaximo, getDayProgressionLevel(day) + getExperienceProgressionLevel());
    }

    public int getDayProgressionLevel(int day) {
        ModConfig.DificultadProgresiva config = ModConfig.get().dificultad;
        if (!config.activada || day < config.diaInicio) return 0;
        return 1 + (day - config.diaInicio) / config.diasPorNivel;
    }

    public int getExperienceProgressionLevel() {
        ModConfig.DificultadProgresiva config = ModConfig.get().dificultad;
        if (!config.activada || config.aporteXpMaximo == 0) return 0;
        return Math.min(config.aporteXpMaximo,
            getHighestPlayerExperienceLevel() / config.nivelesXpPorNivel);
    }

    public int getHighestPlayerExperienceLevel() {
        var server = mod.getDataManager().getServer();
        if (server == null) return mod.getDataManager().getHighestPlayerExperienceLevel();
        int onlineHighest = server.getPlayerManager().getPlayerList().stream()
            .filter(player -> !player.isSpectator() && !player.isCreative())
            .mapToInt(player -> Math.max(0, player.experienceLevel))
            .max()
            .orElse(0);
        return mod.getDataManager().observeHighestPlayerExperienceLevel(onlineHighest);
    }

    public void applyScaling(ZombieEntity zombie, int day) {
        ModConfig.Zombies.Agresividad config = ModConfig.get().zombies.agresividad;
        if (!config.activado || !config.escalarPorDias) return;

        int level = getProgressionLevel(day);
        if (level <= 0) return;
        ModConfig.DificultadProgresiva difficulty = ModConfig.get().dificultad;

        var healthAttr = zombie.getAttributeInstance(EntityAttributes.GENERIC_MAX_HEALTH);
        if (healthAttr != null) {
            healthAttr.setBaseValue(20.0 * (1.0 + level * difficulty.vidaPorNivel));
            zombie.setHealth(zombie.getMaxHealth());
        }

        var damageAttr = zombie.getAttributeInstance(EntityAttributes.GENERIC_ATTACK_DAMAGE);
        if (damageAttr != null) {
            damageAttr.setBaseValue(3.0 * (1.0 + level * difficulty.danoPorNivel));
        }

        var speedAttr = zombie.getAttributeInstance(EntityAttributes.GENERIC_MOVEMENT_SPEED);
        if (speedAttr != null) {
            speedAttr.setBaseValue(0.23 + level * difficulty.velocidadPorNivel);
        }

        var followAttr = zombie.getAttributeInstance(EntityAttributes.GENERIC_FOLLOW_RANGE);
        if (followAttr != null) {
            followAttr.setBaseValue(16.0 + level * difficulty.alcancePorNivel);
        }

        var armorAttr = zombie.getAttributeInstance(EntityAttributes.GENERIC_ARMOR);
        if (armorAttr != null) {
            armorAttr.setBaseValue(level * difficulty.armaduraPorNivel);
        }
    }

    /** Apply shared day/XP progression to every hostile type used by Trial combat. */
    public void applyTrialScaling(MobEntity mob, int day) {
        int level = getProgressionLevel(day);
        if (level <= 0) return;

        ModConfig.DificultadProgresiva difficulty = ModConfig.get().dificultad;
        var health = mob.getAttributeInstance(EntityAttributes.GENERIC_MAX_HEALTH);
        if (health != null) {
            health.setBaseValue(Math.max(1.0, health.getBaseValue() * (1.0 + level * difficulty.vidaPorNivel)));
            mob.setHealth((float) health.getBaseValue());
        }
        var damage = mob.getAttributeInstance(EntityAttributes.GENERIC_ATTACK_DAMAGE);
        if (damage != null) damage.setBaseValue(Math.max(0.0, damage.getBaseValue() * (1.0 + level * difficulty.danoPorNivel)));
        var speed = mob.getAttributeInstance(EntityAttributes.GENERIC_MOVEMENT_SPEED);
        if (speed != null) speed.setBaseValue(Math.max(0.0, speed.getBaseValue() + level * difficulty.velocidadPorNivel));
        var follow = mob.getAttributeInstance(EntityAttributes.GENERIC_FOLLOW_RANGE);
        if (follow != null) follow.setBaseValue(Math.max(0.0, follow.getBaseValue() + level * difficulty.alcancePorNivel));
        var armor = mob.getAttributeInstance(EntityAttributes.GENERIC_ARMOR);
        if (armor != null) armor.setBaseValue(Math.max(0.0, armor.getBaseValue() + level * difficulty.armaduraPorNivel));
    }

    public void applyHordeSpeedBoost(ZombieEntity zombie) {
        var speedAttr = zombie.getAttributeInstance(EntityAttributes.GENERIC_MOVEMENT_SPEED);
        if (speedAttr != null) {
            double current = speedAttr.getBaseValue();
            speedAttr.setBaseValue(current * 1.15);
        }
    }

    public int getIntelligenceLevel(int day) {
        return getPhase(day).getIntelligenceLevel();
    }

    public int getBreakTimeForLevel(int level) {
        if (level <= 2) return 50;
        if (level <= 4) return 35;
        return 20;
    }

    public boolean canBreakBlocks(int day) {
        return ModConfig.get().zombies.romperBloques.activado
            && day >= ModConfig.get().zombies.romperBloques.diaInicio
            && getPhase(day).hasBlockBreaking();
    }

    public boolean canBuild(int day) {
        return ModConfig.get().zombies.construirBloques.activado
            && day >= ModConfig.get().zombies.construirBloques.diaInicio
            && getPhase(day).hasBuilding();
    }

    public boolean canUseHordes(int day) {
        return ModConfig.get().zombies.horda.activado
            && day >= ModConfig.get().zombies.horda.diaInicio
            && getPhase(day).hasHordes();
    }

    public String getThreatSummary(int day) {
        DifficultyPhase phase = getPhase(day);
        StringBuilder builder = new StringBuilder();
        builder.append(phase.getDisplayName()).append(" - ").append(phase.getDescription());
        if (canBreakBlocks(day)) builder.append(", rompe bloques");
        if (canBuild(day)) builder.append(", construye");
        if (canUseHordes(day)) builder.append(", hordas");
        return builder.toString();
    }

    public String getIntelligenceName(int level) {
        return switch (level) {
            case 0 -> "Inicio - Enemigos sin mejoras";
            case 1 -> "Caceria - Puertas y hordas iniciales";
            case 2 -> "Coordinacion - Ataques coordinados";
            case 3, 4 -> "Asedio - Presion avanzada";
            case 5 -> "Pesadilla - Presion alta";
            case 6 -> "Extremo - Presion maxima";
            default -> "Desconocido";
        };
    }

    private double roundMultiplier(double value) {
        return Math.round(value * 10.0) / 10.0;
    }

    private void broadcastThreatChange(DifficultyPhase phase) {
        if (mod.getDataManager().getServer() == null) return;

        String message = "&4\u2620 &cLos zombies han evolucionado: &e"
            + phase.getDisplayName() + " &7- " + phase.getDescription();
        for (ServerPlayerEntity player : mod.getDataManager().getServer().getPlayerManager().getPlayerList()) {
            player.sendMessage(TextUtil.literal(message), false);
        }
    }
}
