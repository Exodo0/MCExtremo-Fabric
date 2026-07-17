package com.egologic.mcextremo.trial;

import com.egologic.mcextremo.config.ModConfig;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.util.math.BlockPos;

public enum TrialMutator {
    NONE("Sin mutador", "Combate estandar"),
    RELENTLESS("Implacables", "Los enemigos se mueven mas rapido"),
    BULWARK("Coraza del Vacio", "Los enemigos tienen armadura adicional"),
    BLOOD_MOON("Luna de Sangre", "Los enemigos infligen mas dano"),
    VEIL_TOUCHED("Tocados por el Velo", "Los enemigos resisten y brillan en la oscuridad");

    public final String displayName;
    public final String description;

    TrialMutator(String displayName, String description) {
        this.displayName = displayName;
        this.description = description;
    }

    public static TrialMutator resolve(BlockPos center, int day, boolean eventTrial) {
        if (!ModConfig.get().trialMutators.activado || day < ModConfig.get().trialMutators.diaMinimo) return NONE;
        TrialMutator[] pool = {RELENTLESS, BULWARK, BLOOD_MOON, VEIL_TOUCHED};
        int hash = center.getX() * 31 + center.getZ() * 17 + day * 13 + (eventTrial ? 97 : 0);
        return pool[Math.floorMod(hash, pool.length)];
    }

    public void apply(MobEntity mob) {
        switch (this) {
            case RELENTLESS -> mob.addStatusEffect(new StatusEffectInstance(StatusEffects.SPEED, 20 * 60 * 30, 0, false, false));
            case BULWARK -> {
                var armor = mob.getAttributeInstance(EntityAttributes.GENERIC_ARMOR);
                if (armor != null) armor.setBaseValue(armor.getBaseValue() + 3.0);
            }
            case BLOOD_MOON -> mob.addStatusEffect(new StatusEffectInstance(StatusEffects.STRENGTH, 20 * 60 * 30, 0, false, false));
            case VEIL_TOUCHED -> {
                mob.addStatusEffect(new StatusEffectInstance(StatusEffects.RESISTANCE, 20 * 60 * 30, 0, false, false));
                mob.addStatusEffect(new StatusEffectInstance(StatusEffects.GLOWING, 20 * 60 * 30, 0, false, true));
            }
            case NONE -> {
            }
        }
    }
}
