package com.egologic.mcextremo.trial.visual;

import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.mob.AbstractSkeletonEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.mob.ZombieEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.item.ArmorItem;
import net.minecraft.item.DyeableArmorItem;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtList;
import net.minecraft.item.Item;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;

/** Cosmetic identity shared by Trial waves and world events. Existing armour keeps its attributes. */
public final class TrialMobAppearance {
    public static final String REVIVE_TRIAL_TAG = "mcextremo_trial";
    public static final String EVENT_TRIAL_TAG = "mcextremo_event_trial";
    public static final String DUNGEON_TRIAL_TAG = "mcextremo_dungeon_trial";
    public static final String ELITE_TAG = "mcextremo_trial_elite";
    public static final String BOSS_TAG = "mcextremo_trial_boss";

    private TrialMobAppearance() {}

    /** Spectral-arrow outline, kept hidden from the entity effect HUD. */
    public static void reveal(MobEntity mob) {
        if (!mob.hasStatusEffect(StatusEffects.GLOWING)) {
            mob.addStatusEffect(new StatusEffectInstance(StatusEffects.GLOWING, Integer.MAX_VALUE, 0, false, false));
        }
    }

    public static void markElite(MobEntity mob) {
        mob.addCommandTag(ELITE_TAG);
    }

    public static void markBoss(MobEntity mob) {
        mob.addCommandTag(BOSS_TAG);
    }

    public static void apply(MobEntity mob, int wave, boolean elite) {
        if (!(mob instanceof ZombieEntity || mob instanceof AbstractSkeletonEntity)) return;
        int color = elite ? 0xC78CE8 : wave >= 4 ? 0x715199 : wave >= 2 ? 0x306F7C : 0x3D475F;
        if (mob.getCustomName() == null) {
            String role = mob instanceof AbstractSkeletonEntity ? "Vigía del Velo" : elite ? "Custodio del Velo" : "Legionario del Velo";
            mob.setCustomName(Text.literal((elite ? "§d" : "§b") + role));
            // Names appear when aimed at, rather than floating above an entire horde.
            mob.setCustomNameVisible(false);
        }
        cosmeticArmor(mob, EquipmentSlot.CHEST, Items.LEATHER_CHESTPLATE, color);
        cosmeticArmor(mob, EquipmentSlot.LEGS, Items.LEATHER_LEGGINGS, color);
        cosmeticArmor(mob, EquipmentSlot.FEET, Items.LEATHER_BOOTS, elite ? 0x524175 : 0x202333);
        cosmeticArmor(mob, EquipmentSlot.HEAD, elite ? Items.NETHERITE_HELMET : wave >= 3 ? Items.IRON_HELMET : Items.CHAINMAIL_HELMET, color);
        for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
            ItemStack armor = mob.getEquippedStack(slot);
            if (!(armor.getItem() instanceof ArmorItem)) continue;
            NbtCompound trim = new NbtCompound();
            trim.putString("pattern", "minecraft:" + (elite ? "eye" : "sentry"));
            trim.putString("material", "minecraft:" + (elite || wave >= 4 ? "amethyst" : "diamond"));
            armor.getOrCreateNbt().put("Trim", trim);
        }
    }

    private static void cosmeticArmor(MobEntity mob, EquipmentSlot slot, Item item, int color) {
        if (!mob.getEquippedStack(slot).isEmpty()) return;
        ItemStack armor = new ItemStack(item);
        if (item instanceof DyeableArmorItem dyeable) dyeable.setColor(armor, color);
        armor.getOrCreateNbt().put("AttributeModifiers", new NbtList());
        mob.equipStack(slot, armor);
        mob.setEquipmentDropChance(slot, 0);
    }

    public static void arrival(MobEntity mob) {
        if (!(mob.getWorld() instanceof ServerWorld world)) return;
        if (mob instanceof com.egologic.mcextremo.trial.combat.TrialWaveActor actor) actor.mcextremo$arrive();
        world.spawnParticles(ParticleTypes.REVERSE_PORTAL, mob.getX(), mob.getY() + .8, mob.getZ(), 12, .4, .7, .4, .035);
        world.spawnParticles(ParticleTypes.SOUL_FIRE_FLAME, mob.getX(), mob.getY() + .1, mob.getZ(), 5, .3, .1, .3, .01);
    }
}
