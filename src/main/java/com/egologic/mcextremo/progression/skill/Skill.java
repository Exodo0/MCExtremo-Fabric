package com.egologic.mcextremo.progression.skill;

import net.minecraft.entity.attribute.EntityAttribute;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.item.Item;
import net.minecraft.item.Items;

import java.util.ArrayList;
import java.util.List;

public enum Skill {
    ROOT("root", SkillBranch.CORE, "\u00A7e\u2605 \u00A7lConvergencia", Items.NETHER_STAR, 0, 0,
        null, null, null, "Punto de origen de todas las especializaciones", null, 0.0, false),

    CORE_HEALTH("core_health", SkillBranch.CORE, "\u00A7cCorazon Firme", Items.GOLDEN_APPLE, 1, 1,
        ROOT, null, null, "+2 vida maxima", EntityAttributes.GENERIC_MAX_HEALTH, 2.0, false),
    CORE_DAMAGE("core_damage", SkillBranch.CORE, "\u00A74Golpe Entrenado", Items.IRON_SWORD, 1, 1,
        ROOT, null, null, "+0.5 dano", EntityAttributes.GENERIC_ATTACK_DAMAGE, 0.5, false),
    CORE_ARMOR("core_armor", SkillBranch.CORE, "\u00A7bPiel Curtida", Items.IRON_CHESTPLATE, 1, 1,
        ROOT, null, null, "+1 armadura", EntityAttributes.GENERIC_ARMOR, 1.0, false),
    CORE_SPEED("core_speed", SkillBranch.CORE, "\u00A7aPaso Seguro", Items.FEATHER, 1, 1,
        ROOT, null, null, "+1.5% velocidad", EntityAttributes.GENERIC_MOVEMENT_SPEED, 0.0015, false),
    CORE_ATTACK_SPEED("core_attack_speed", SkillBranch.CORE, "\u00A76Ritmo de Combate", Items.CLOCK, 1, 1,
        ROOT, null, null, "+3% velocidad de ataque", EntityAttributes.GENERIC_ATTACK_SPEED, 0.12, false),
    CORE_FORTITUDE("core_fortitude", SkillBranch.CORE, "\u00A7dVoluntad", Items.AMETHYST_SHARD, 1, 1,
        ROOT, null, null, "+0.5 dureza de armadura", EntityAttributes.GENERIC_ARMOR_TOUGHNESS, 0.5, false),

    VANGUARD_ENTRY("vanguard_entry", SkillBranch.VANGUARD, "\u00A7bLinea Frontal", Items.SHIELD, 1, 1,
        CORE_HEALTH, null, null, "+2 vida y acceso a Vanguardia", EntityAttributes.GENERIC_MAX_HEALTH, 2.0, false),
    VANGUARD_SHIELD("vanguard_shield", SkillBranch.VANGUARD, "\u00A7bMuro de Hierro", Items.IRON_CHESTPLATE, 2, 2,
        VANGUARD_ENTRY, null, null, "+2 armadura", EntityAttributes.GENERIC_ARMOR, 2.0, false),
    VANGUARD_TAUNT("vanguard_taunt", SkillBranch.VANGUARD, "\u00A7bPresencia", Items.GOAT_HORN, 2, 2,
        VANGUARD_ENTRY, null, VANGUARD_SHIELD, "Los hostiles a 8 bloques priorizan atacarte", null, 0.0, false),
    VANGUARD_SHIELD_ADV("vanguard_shield_adv", SkillBranch.VANGUARD, "\u00A73Placas Reforzadas", Items.DIAMOND_CHESTPLATE, 3, 2,
        VANGUARD_SHIELD, null, null, "+1.5 dureza de armadura", EntityAttributes.GENERIC_ARMOR_TOUGHNESS, 1.5, false),
    VANGUARD_TAUNT_ADV("vanguard_taunt_adv", SkillBranch.VANGUARD, "\u00A73Desafio", Items.TARGET, 3, 2,
        VANGUARD_TAUNT, null, null, "Baluarte obtiene Resistencia II", null, 0.0, false),
    VANGUARD_ACTIVE("vanguard_active", SkillBranch.VANGUARD, "\u00A7b\u00A7lBaluarte", Items.OBSIDIAN, 4, 3,
        VANGUARD_SHIELD_ADV, VANGUARD_TAUNT_ADV, null, "Activa: resistencia y provocacion durante 8s", null, 0.0, true),
    VANGUARD_CAPSTONE("vanguard_capstone", SkillBranch.VANGUARD, "\u00A73\u00A7lUltimo Muro", Items.TOTEM_OF_UNDYING, 5, 4,
        VANGUARD_ACTIVE, null, null, "Obtienes absorcion bajo 20% de vida con cooldown prolongado", null, 0.0, false),

    FURY_ENTRY("fury_entry", SkillBranch.FURY, "\u00A7cInstinto Brutal", Items.IRON_AXE, 1, 1,
        CORE_DAMAGE, null, null, "+1 dano y acceso a Furia", EntityAttributes.GENERIC_ATTACK_DAMAGE, 1.0, false),
    FURY_SPEED("fury_speed", SkillBranch.FURY, "\u00A7cCadencia", Items.GOLDEN_SWORD, 2, 2,
        FURY_ENTRY, null, null, "+6% velocidad de ataque", EntityAttributes.GENERIC_ATTACK_SPEED, 0.24, false),
    FURY_SUSTAIN("fury_sustain", SkillBranch.FURY, "\u00A7cSed de Batalla", Items.GLISTERING_MELON_SLICE, 2, 2,
        FURY_ENTRY, null, FURY_SPEED, "Las bajas hostiles recuperan vida con cooldown", null, 0.0, false),
    FURY_SPEED_ADV("fury_speed_adv", SkillBranch.FURY, "\u00A74Cadena de Golpes", Items.NETHERITE_SWORD, 3, 2,
        FURY_SPEED, null, null, "Las bajas reducen el cooldown de Frenesi", null, 0.0, false),
    FURY_SUSTAIN_ADV("fury_sustain_adv", SkillBranch.FURY, "\u00A74Sin Miedo", Items.FERMENTED_SPIDER_EYE, 3, 2,
        FURY_SUSTAIN, null, null, "+15% dano cuando estas bajo 40% de vida", null, 0.0, false),
    FURY_ACTIVE("fury_active", SkillBranch.FURY, "\u00A7c\u00A7lFrenesi", Items.BLAZE_POWDER, 4, 3,
        FURY_SPEED_ADV, FURY_SUSTAIN_ADV, null, "Activa: fuerza y velocidad por 10s a cambio de hambre", null, 0.0, true),
    FURY_CAPSTONE("fury_capstone", SkillBranch.FURY, "\u00A74\u00A7lImparable", Items.NETHERITE_AXE, 5, 4,
        FURY_ACTIVE, null, null, "Las bajas durante Frenesi extienden su duracion", null, 0.0, false),

    HUNTER_ENTRY("hunter_entry", SkillBranch.HUNTER, "\u00A7aOjo del Cazador", Items.BOW, 1, 1,
        CORE_ATTACK_SPEED, null, null, "+10% EXP al completar hordas", null, 0.0, false),
    HUNTER_AMMO("hunter_ammo", SkillBranch.HUNTER, "\u00A7aCarcaj Eficiente", Items.ARROW, 2, 2,
        HUNTER_ENTRY, null, null, "15% de recuperar una flecha al derrotar hostiles", null, 0.0, false),
    HUNTER_PRECISION("hunter_precision", SkillBranch.HUNTER, "\u00A7aPunto Debil", Items.SPYGLASS, 2, 2,
        HUNTER_ENTRY, null, HUNTER_AMMO, "Revela los dos ultimos enemigos de una horda", null, 0.0, false),
    HUNTER_AMMO_ADV("hunter_ammo_adv", SkillBranch.HUNTER, "\u00A72Provision de Guerra", Items.SPECTRAL_ARROW, 3, 2,
        HUNTER_AMMO, null, null, "Las hordas entregan municion adicional", null, 0.0, false),
    HUNTER_PRECISION_ADV("hunter_precision_adv", SkillBranch.HUNTER, "\u00A72Verdugo", Items.CROSSBOW, 3, 2,
        HUNTER_PRECISION, null, null, "Obtienes Fuerza breve al comenzar un boss", null, 0.0, false),
    HUNTER_ACTIVE("hunter_active", SkillBranch.HUNTER, "\u00A7a\u00A7lMarcar Presa", Items.COMPASS, 4, 3,
        HUNTER_AMMO_ADV, HUNTER_PRECISION_ADV, null, "Activa: marca un objetivo y aumenta 20% el dano grupal", null, 0.0, true),
    HUNTER_CAPSTONE("hunter_capstone", SkillBranch.HUNTER, "\u00A72\u00A7lCaza Mayor", Items.DRAGON_BREATH, 5, 4,
        HUNTER_ACTIVE, null, null, "Derrotar una presa marcada reduce el cooldown a la mitad", null, 0.0, false),

    EXPLORER_ENTRY("explorer_entry", SkillBranch.EXPLORER, "\u00A7ePies Ligeros", Items.RABBIT_FOOT, 1, 1,
        CORE_SPEED, null, null, "+2% velocidad y acceso a Explorador", EntityAttributes.GENERIC_MOVEMENT_SPEED, 0.002, false),
    EXPLORER_DASH("explorer_dash", SkillBranch.EXPLORER, "\u00A7eImpulso", Items.FIREWORK_ROCKET, 2, 2,
        EXPLORER_ENTRY, null, null, "Paso Espectral recarga mas rapido", null, 0.0, false),
    EXPLORER_FALL("explorer_fall", SkillBranch.EXPLORER, "\u00A7eAterrizaje", Items.FEATHER, 2, 2,
        EXPLORER_ENTRY, null, EXPLORER_DASH, "Anula una caida peligrosa cada 45 segundos", null, 0.0, false),
    EXPLORER_DASH_ADV("explorer_dash_adv", SkillBranch.EXPLORER, "\u00A76Inercia", Items.SUGAR, 3, 2,
        EXPLORER_DASH, null, null, "Ganas velocidad breve despues del impulso", null, 0.0, false),
    EXPLORER_FALL_ADV("explorer_fall_adv", SkillBranch.EXPLORER, "\u00A76Paso del Vacio", Items.ENDER_PEARL, 3, 2,
        EXPLORER_FALL, null, null, "Paso Espectral limpia lentitud y levitacion", null, 0.0, false),
    EXPLORER_ACTIVE("explorer_active", SkillBranch.EXPLORER, "\u00A7e\u00A7lPaso Espectral", Items.ELYTRA, 4, 3,
        EXPLORER_DASH_ADV, EXPLORER_FALL_ADV, null, "Activa: impulso dirigido y proteccion de caida", null, 0.0, true),
    EXPLORER_CAPSTONE("explorer_capstone", SkillBranch.EXPLORER, "\u00A76\u00A7lSin Ataduras", Items.PHANTOM_MEMBRANE, 5, 4,
        EXPLORER_ACTIVE, null, null, "Paso Espectral obtiene una segunda carga", null, 0.0, false),

    ARTIFICER_ENTRY("artificer_entry", SkillBranch.ARTIFICER, "\u00A7dManos Expertas", Items.ANVIL, 1, 1,
        CORE_FORTITUDE, null, null, "Las mejoras cuestan un fragmento menos", null, 0.0, false),
    ARTIFICER_SHARDS("artificer_shards", SkillBranch.ARTIFICER, "\u00A7dRecuperador", Items.AMETHYST_SHARD, 2, 2,
        ARTIFICER_ENTRY, null, null, "+15% fragmentos de hordas y eventos", null, 0.0, false),
    ARTIFICER_DURABILITY("artificer_durability", SkillBranch.ARTIFICER, "\u00A7dMantenimiento", Items.GRINDSTONE, 2, 2,
        ARTIFICER_ENTRY, null, ARTIFICER_SHARDS, "Las mejoras pueden agregar Irrompibilidad adicional", null, 0.0, false),
    ARTIFICER_SHARDS_ADV("artificer_shards_adv", SkillBranch.ARTIFICER, "\u00A75Despiece", Items.SMITHING_TABLE, 3, 2,
        ARTIFICER_SHARDS, null, null, "Los elites pueden soltar un fragmento adicional", null, 0.0, false),
    ARTIFICER_DURABILITY_ADV("artificer_durability_adv", SkillBranch.ARTIFICER, "\u00A75Ingeniero de Campo", Items.PISTON, 3, 2,
        ARTIFICER_DURABILITY, null, null, "Aumenta la probabilidad de Irrompibilidad adicional", null, 0.0, false),
    ARTIFICER_ACTIVE("artificer_active", SkillBranch.ARTIFICER, "\u00A7d\u00A7lSobrecarga", Items.REDSTONE, 4, 3,
        ARTIFICER_SHARDS_ADV, ARTIFICER_DURABILITY_ADV, null, "Activa: prisa y velocidad de ataque durante 12s", null, 0.0, true),
    ARTIFICER_CAPSTONE("artificer_capstone", SkillBranch.ARTIFICER, "\u00A75\u00A7lObra Maestra", Items.NETHERITE_UPGRADE_SMITHING_TEMPLATE, 5, 4,
        ARTIFICER_ACTIVE, null, null, "La primera mejora diaria cuesta la mitad", null, 0.0, false),

    GUARDIAN_ENTRY("guardian_entry", SkillBranch.GUARDIAN, "\u00A79Lazo Vital", Items.GHAST_TEAR, 1, 1,
        CORE_ARMOR, null, null, "+2 vida y acceso a Guardian", EntityAttributes.GENERIC_MAX_HEALTH, 2.0, false),
    GUARDIAN_HEAL("guardian_heal", SkillBranch.GUARDIAN, "\u00A79Sanador", Items.GLISTERING_MELON_SLICE, 2, 2,
        GUARDIAN_ENTRY, null, null, "Las bajas restauran hambre a aliados cercanos", null, 0.0, false),
    GUARDIAN_WARD("guardian_ward", SkillBranch.GUARDIAN, "\u00A79Custodio", Items.SHIELD, 2, 2,
        GUARDIAN_ENTRY, null, GUARDIAN_HEAL, "Compartes resistencia al recibir un golpe fuerte", null, 0.0, false),
    GUARDIAN_HEAL_ADV("guardian_heal_adv", SkillBranch.GUARDIAN, "\u00A71Pulso Vital", Items.GOLDEN_APPLE, 3, 2,
        GUARDIAN_HEAL, null, null, "Reagrupar cura una cantidad adicional", null, 0.0, false),
    GUARDIAN_WARD_ADV("guardian_ward_adv", SkillBranch.GUARDIAN, "\u00A71Vinculo Protector", Items.TURTLE_HELMET, 3, 2,
        GUARDIAN_WARD, null, null, "Reagrupar tambien concede resistencia", null, 0.0, false),
    GUARDIAN_ACTIVE("guardian_active", SkillBranch.GUARDIAN, "\u00A79\u00A7lReagrupar", Items.HEART_OF_THE_SEA, 4, 3,
        GUARDIAN_HEAL_ADV, GUARDIAN_WARD_ADV, null, "Activa: regeneracion y absorcion para aliados en 10 bloques", null, 0.0, true),
    GUARDIAN_CAPSTONE("guardian_capstone", SkillBranch.GUARDIAN, "\u00A71\u00A7lPacto Vital", Items.TOTEM_OF_UNDYING, 5, 4,
        GUARDIAN_ACTIVE, null, null, "Una vez por evento evitas la muerte de un aliado cercano", null, 0.0, false);

    private final String id;
    private final SkillBranch branch;
    private final String displayName;
    private final Item icon;
    private final int tier;
    private final int cost;
    private final Skill prerequisite;
    private final Skill alternatePrerequisite;
    private final Skill exclusiveWith;
    private final String description;
    private final EntityAttribute attribute;
    private final double attributeValue;
    private final boolean active;

    Skill(String id, SkillBranch branch, String displayName, Item icon, int tier, int cost,
          Skill prerequisite, Skill alternatePrerequisite, Skill exclusiveWith, String description,
          EntityAttribute attribute, double attributeValue, boolean active) {
        this.id = id;
        this.branch = branch;
        this.displayName = displayName;
        this.icon = icon;
        this.tier = tier;
        this.cost = cost;
        this.prerequisite = prerequisite;
        this.alternatePrerequisite = alternatePrerequisite;
        this.exclusiveWith = exclusiveWith;
        this.description = description;
        this.attribute = attribute;
        this.attributeValue = attributeValue;
        this.active = active;
    }

    public String getId() { return id; }
    public SkillBranch getBranch() { return branch; }
    public String getDisplayName() { return displayName; }
    public Item getIcon() { return icon; }
    public int getTier() { return tier; }
    public int getCost() { return cost; }
    public Skill getPrerequisite() { return prerequisite; }
    public Skill getAlternatePrerequisite() { return alternatePrerequisite; }
    public Skill getExclusiveWith() { return exclusiveWith; }
    public String getDescription() { return description; }
    public EntityAttribute getAttribute() { return attribute; }
    public double getAttributeValue() { return attributeValue; }
    public boolean isActive() { return active; }
    public boolean isRoot() { return this == ROOT; }

    public List<Skill> getPrerequisites() {
        List<Skill> result = new ArrayList<>(2);
        if (prerequisite != null) result.add(prerequisite);
        if (alternatePrerequisite != null) result.add(alternatePrerequisite);
        return result;
    }

    public static Skill fromId(String id) {
        if (id == null) return null;
        for (Skill skill : values()) {
            if (skill.id.equals(id)) return skill;
        }
        return null;
    }
}
