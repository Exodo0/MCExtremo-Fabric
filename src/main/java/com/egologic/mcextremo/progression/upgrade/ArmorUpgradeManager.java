package com.egologic.mcextremo.progression.upgrade;

import com.egologic.mcextremo.MCExtremo;
import com.egologic.mcextremo.config.ModConfig;
import com.egologic.mcextremo.progression.skill.Skill;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.enchantment.Enchantments;
import net.minecraft.item.*;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class ArmorUpgradeManager {
    public enum Tier {
        BASIC, ADVANCED, MAXIMUM
    }

    public record Choice(Enchantment enchantment, int level) {
        public Text name() { return enchantment.getName(level); }

        Tier tier() {
            if (level == enchantment.getMaxLevel()) return Tier.MAXIMUM;
            return level >= 3 ? Tier.ADVANCED : Tier.BASIC;
        }
    }

    public record Offer(Tier tier, int cost, int requiredDay, boolean needsTrial, List<Choice> choices) {}

    private final MCExtremo mod;

    public ArmorUpgradeManager(MCExtremo mod) {
        this.mod = mod;
    }

    public boolean canUpgrade(ServerPlayerEntity player) {
        return mod.isServerSessionReady(player.getServer()) && ModConfig.get().mejoras.activado
            && player.isAlive() && !player.isSpectator() && player.currentScreenHandler == player.playerScreenHandler
            && !mod.getReviveTrialManager().isInTrial(player.getUuid())
            && !mod.getEventTrialManager().isParticipant(player.getUuid());
    }

    public boolean isUpgradeable(ItemStack stack) {
        var item = stack.getItem();
        return item instanceof ArmorItem || item instanceof SwordItem || item instanceof AxeItem || item instanceof PickaxeItem
            || item instanceof ShovelItem || item instanceof HoeItem || item instanceof BowItem || item instanceof CrossbowItem;
    }

    public List<Offer> offers(ServerPlayerEntity player, ItemStack stack) {
        if (!isUpgradeable(stack)) return List.of();
        ModConfig.Mejoras config = ModConfig.get().mejoras;
        Map<Enchantment, Integer> enchantments = EnchantmentHelper.get(stack);
        List<Choice> choices = new ArrayList<>(3);
        if (stack.getItem() instanceof ArmorItem) add(choices, enchantments, Enchantments.PROTECTION, config.nivelMaxProteccion);
        if (stack.getItem() instanceof SwordItem || stack.getItem() instanceof AxeItem) {
            add(choices, enchantments, Enchantments.SHARPNESS, config.nivelMaxFilo);
        }
        if (stack.getItem() instanceof MiningToolItem) add(choices, enchantments, Enchantments.EFFICIENCY, config.nivelMaxEficiencia);
        if (stack.getItem() instanceof BowItem) add(choices, enchantments, Enchantments.POWER, config.nivelMaxPoder);
        if (stack.getItem() instanceof CrossbowItem) add(choices, enchantments, Enchantments.QUICK_CHARGE, config.nivelMaxCargaRapida);
        add(choices, enchantments, Enchantments.UNBREAKING, config.nivelMaxIrrompibilidad);
        List<Offer> offers = new ArrayList<>(3);
        for (Tier tier : Tier.values()) {
            List<Choice> pool = choices.stream().filter(choice -> choice.tier() == tier).toList();
            if (pool.isEmpty()) continue;
            int cost = config.materialesPorNivel * switch (tier) {
                case BASIC -> 1;
                case ADVANCED -> config.multiplicadorAvanzada;
                case MAXIMUM -> config.multiplicadorMaxima;
            };
            int day = switch (tier) {
                case BASIC -> 0;
                case ADVANCED -> config.diaMejoraAvanzada;
                case MAXIMUM -> config.diaMejoraMaxima;
            };
            boolean needsTrial = tier == Tier.MAXIMUM && !mod.getDataManager().hasTrialVictory(player.getUuid());
            if (mod.getSkillTreeManager() != null) cost = mod.getSkillTreeManager().getUpgradeCost(player, cost);
            offers.add(new Offer(tier, cost, day, needsTrial, pool));
        }
        return List.copyOf(offers);
    }

    private static void add(List<Choice> choices, Map<Enchantment, Integer> present, Enchantment enchantment, int limit) {
        int current = present.getOrDefault(enchantment, 0);
        if (current >= Math.min(limit, enchantment.getMaxLevel())) return;
        if (present.keySet().stream().anyMatch(other -> other != enchantment && !enchantment.canCombine(other))) return;
        choices.add(new Choice(enchantment, current + 1));
    }

    public Text purchase(ServerPlayerEntity player, ItemStack stack, Offer offer) {
        if (!canUpgrade(player) || !offers(player, stack).contains(offer)) return Text.literal("La oferta cambió.");
        if (offer.needsTrial() || mod.getDataManager().getRealDay() < offer.requiredDay()) {
            return Text.literal("Todavía no cumples los requisitos.");
        }
        if (mod.getRewardManager().countMaterials(player) < offer.cost()) {
            return Text.literal("No tienes suficientes Fragmentos de Horda.");
        }

        Choice result = offer.choices().get(player.getRandom().nextInt(offer.choices().size()));
        Map<Enchantment, Integer> enchantments = new HashMap<>(EnchantmentHelper.get(stack));
        List<Choice> maintenance = new ArrayList<>(1);
        if (result.enchantment() != Enchantments.UNBREAKING && mod.getSkillPassiveHandler().hasSkill(player, Skill.ARTIFICER_DURABILITY)) {
            add(maintenance, enchantments, Enchantments.UNBREAKING, ModConfig.get().mejoras.nivelMaxIrrompibilidad);
        }
        enchantments.put(result.enchantment(), result.level());
        boolean bonus = !maintenance.isEmpty() && maintenance.get(0).tier() == Tier.BASIC
            && player.getRandom().nextDouble() < (mod.getSkillPassiveHandler().hasSkill(player, Skill.ARTIFICER_DURABILITY_ADV) ? .65 : .35);
        if (bonus) enchantments.put(Enchantments.UNBREAKING, maintenance.get(0).level());

        if (!mod.getRewardManager().removeMaterials(player, offer.cost())) return Text.literal("El saldo cambió.");
        EnchantmentHelper.set(enchantments, stack);
        player.getInventory().markDirty();
        player.playerScreenHandler.sendContentUpdates();
        if (mod.getSkillTreeManager() != null) mod.getSkillTreeManager().recordEquipmentUpgrade(player);
        mod.getDailyMissionManager().onEquipmentUpgraded(player);
        return Text.literal("Mejora aplicada: ").append(result.name())
            .append(bonus ? " + Irrompibilidad de Artífice" : "");
    }
}
