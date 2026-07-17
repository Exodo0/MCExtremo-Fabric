package com.egologic.mcextremo.skilltree;

import com.egologic.mcextremo.MCExtremo;
import net.fabricmc.fabric.api.entity.event.v1.ServerEntityCombatEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.entity.damage.DamageTypes;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.MinecraftServer;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;

public final class SkillPassiveHandler {
    private static final Map<UUID, Map<Skill, Integer>> cooldowns = new HashMap<>();
    private static int passiveTicks;

    private SkillPassiveHandler() {
    }

    public static void register() {
        ServerTickEvents.END_SERVER_TICK.register(SkillPassiveHandler::tickPassives);
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> cooldowns.remove(handler.getPlayer().getUuid()));

        ServerEntityCombatEvents.AFTER_KILLED_OTHER_ENTITY.register((world, entity, killedEntity) -> {
            if (!(entity instanceof ServerPlayerEntity player) || !(killedEntity instanceof HostileEntity)) return;

            if (hasSkill(player, Skill.FURY_SUSTAIN) && consumeCooldown(player, Skill.FURY_SUSTAIN, 8 * 20)) {
                player.heal(1.0f);
            }
            if (hasSkill(player, Skill.FURY_SPEED_ADV)) {
                MCExtremo.getInstance().getSkillTreeManager().reduceActiveCooldown(player, 2_000L);
            }
            if (hasSkill(player, Skill.FURY_CAPSTONE) && player.hasStatusEffect(StatusEffects.STRENGTH)) {
                extendEffect(player, StatusEffects.STRENGTH, 40, 15 * 20);
                extendEffect(player, StatusEffects.SPEED, 40, 15 * 20);
            }
            if (hasSkill(player, Skill.GUARDIAN_HEAL)) {
                for (ServerPlayerEntity ally : player.getServerWorld().getPlayers(ally -> ally.isAlive()
                    && ally.squaredDistanceTo(player) <= 100.0)) {
                    ally.getHungerManager().setFoodLevel(Math.min(20, ally.getHungerManager().getFoodLevel() + 1));
                }
            }
            if (hasSkill(player, Skill.ARTIFICER_SHARDS_ADV) && player.getRandom().nextFloat() < 0.08f) {
                MCExtremo.getInstance().getRewardManager().giveFragments(player, 1);
            }
            if (hasSkill(player, Skill.HUNTER_AMMO) && player.getRandom().nextFloat() < 0.15f) {
                player.getInventory().insertStack(new ItemStack(Items.ARROW));
            }
        });

        ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) -> {
            if (!(entity instanceof ServerPlayerEntity player)) return true;

            if (source.isOf(DamageTypes.FALL)
                && hasSkill(player, Skill.EXPLORER_FALL)
                && consumeCooldown(player, Skill.EXPLORER_FALL, 45 * 20)) {
                player.fallDistance = 0.0f;
                player.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOW_FALLING, 3 * 20, 0, false, true));
                return false;
            }
            if (amount >= 6.0f && hasSkill(player, Skill.VANGUARD_SHIELD_ADV)
                && consumeCooldown(player, Skill.VANGUARD_SHIELD_ADV, 35 * 20)) {
                player.addStatusEffect(new StatusEffectInstance(StatusEffects.RESISTANCE, 5 * 20, 0, false, true));
            }
            if (amount >= 6.0f && hasSkill(player, Skill.GUARDIAN_WARD)
                && consumeCooldown(player, Skill.GUARDIAN_WARD, 45 * 20)) {
                for (ServerPlayerEntity ally : player.getServerWorld().getPlayers(ally -> ally != player && ally.isAlive()
                    && ally.squaredDistanceTo(player) <= 100.0)) {
                    ally.addStatusEffect(new StatusEffectInstance(StatusEffects.RESISTANCE, 4 * 20, 0, false, true));
                }
            }
            if (player.getHealth() <= player.getMaxHealth() * 0.2f && hasSkill(player, Skill.VANGUARD_CAPSTONE)
                && consumeCooldown(player, Skill.VANGUARD_CAPSTONE, 5 * 60 * 20)) {
                player.addStatusEffect(new StatusEffectInstance(StatusEffects.ABSORPTION, 12 * 20, 2, false, true));
            }
            if (player.getHealth() <= player.getMaxHealth() * 0.4f && hasSkill(player, Skill.FURY_SUSTAIN_ADV)) {
                player.addStatusEffect(new StatusEffectInstance(StatusEffects.STRENGTH, 3 * 20, 0, false, true));
            }
            return true;
        });

        ServerLivingEntityEvents.ALLOW_DEATH.register((entity, source, amount) -> {
            if (!(entity instanceof ServerPlayerEntity endangered)) return true;
            for (ServerPlayerEntity guardian : endangered.getServerWorld().getPlayers(player -> player.isAlive()
                && player.squaredDistanceTo(endangered) <= 100.0)) {
                if (!hasSkill(guardian, Skill.GUARDIAN_CAPSTONE)
                    || !consumeCooldown(guardian, Skill.GUARDIAN_CAPSTONE, 8 * 60 * 20)) continue;
                endangered.setHealth(Math.max(1.0f, endangered.getMaxHealth() * 0.25f));
                endangered.addStatusEffect(new StatusEffectInstance(StatusEffects.REGENERATION, 8 * 20, 1, false, true));
                endangered.addStatusEffect(new StatusEffectInstance(StatusEffects.ABSORPTION, 10 * 20, 1, false, true));
                return false;
            }
            return true;
        });
    }

    public static void resetSession() {
        cooldowns.clear();
        passiveTicks = 0;
    }

    public static boolean hasSkill(ServerPlayerEntity player, Skill skill) {
        MCExtremo mod = MCExtremo.getInstance();
        return mod != null && mod.getSkillTreeManager() != null && mod.getSkillTreeManager().hasSkill(player.getUuid(), skill);
    }

    public static void applyBossStartBuff(ServerPlayerEntity player) {
        if (hasSkill(player, Skill.HUNTER_PRECISION_ADV)) {
            player.addStatusEffect(new StatusEffectInstance(StatusEffects.STRENGTH, 20 * 20, 0, false, true));
        }
    }

    public static void applyTrialVictoryBuff(ServerPlayerEntity player) {
        if (hasSkill(player, Skill.GUARDIAN_WARD_ADV)) {
            player.addStatusEffect(new StatusEffectInstance(StatusEffects.RESISTANCE, 30 * 20, 0, false, true));
            player.addStatusEffect(new StatusEffectInstance(StatusEffects.REGENERATION, 12 * 20, 0, false, true));
        }
    }

    private static void extendEffect(ServerPlayerEntity player, net.minecraft.entity.effect.StatusEffect effect,
                                     int extraTicks, int maximumTicks) {
        StatusEffectInstance current = player.getStatusEffect(effect);
        if (current == null) return;
        player.addStatusEffect(new StatusEffectInstance(effect, Math.min(maximumTicks, current.getDuration() + extraTicks),
            current.getAmplifier(), false, true));
    }

    private static boolean consumeCooldown(ServerPlayerEntity player, Skill skill, int ticks) {
        Map<Skill, Integer> playerCooldowns = cooldowns.computeIfAbsent(player.getUuid(), uuid -> new HashMap<>());
        if (playerCooldowns.getOrDefault(skill, 0) > 0) return false;
        playerCooldowns.put(skill, ticks);
        return true;
    }

    private static void tickCooldowns() {
        Iterator<Map.Entry<UUID, Map<Skill, Integer>>> playerIterator = cooldowns.entrySet().iterator();
        while (playerIterator.hasNext()) {
            Map<Skill, Integer> playerCooldowns = playerIterator.next().getValue();
            playerCooldowns.replaceAll((skill, ticks) -> Math.max(0, ticks - 1));
            playerCooldowns.entrySet().removeIf(entry -> entry.getValue() <= 0);
            if (playerCooldowns.isEmpty()) playerIterator.remove();
        }
    }

    private static void tickPassives(MinecraftServer server) {
        tickCooldowns();
        if (++passiveTicks % 40 != 0) return;
        for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
            if (!hasSkill(player, Skill.VANGUARD_TAUNT)) continue;
            for (HostileEntity hostile : player.getServerWorld().getEntitiesByClass(HostileEntity.class,
                player.getBoundingBox().expand(8.0), entity -> entity.isAlive() && entity.canTarget(player))) {
                hostile.setTarget(player);
            }
        }
    }
}
