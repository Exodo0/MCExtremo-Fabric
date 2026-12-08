package com.egologic.mcextremo.event.world;

public enum WorldEventType {
    BRECHA_DEL_VACIO("Brecha del Vacio", true, 12 * 60 * 20, 7, 14),
    ASEDIO_DEL_REFUGIO("Asedio del Refugio", true, 14 * 60 * 20, 8, 18),
    CACERIA_DEL_HERALDO("Caceria del Heraldo", true, 12 * 60 * 20, 9, 1),
    LLUVIA_DE_FRAGMENTOS("Lluvia de Fragmentos", true, 10 * 60 * 20, 7, 5),
    ECLIPSE_SANGRIENTO("Eclipse Sangriento", false, 15 * 60 * 20, 6, 0),
    TORMENTA_DE_HORDA("Tormenta de Horda", false, 15 * 60 * 20, 6, 0),
    LUNA_CORRUPTA("Luna Corrupta", false, 15 * 60 * 20, 7, 75),
    INVASION_INFERNAL("Invasion Infernal", false, 15 * 60 * 20, 9, 24),
    CONVERGENCIA_DEL_END("Convergencia del End", false, 16 * 60 * 20, 10, 28),
    HORA_DE_CAZA("Hora de Caza", false, 10 * 60 * 20, 5, 0);

    public String commandName() {
        return switch (this) {
            case BRECHA_DEL_VACIO -> "void_breach";
            case ASEDIO_DEL_REFUGIO -> "refuge_siege";
            case CACERIA_DEL_HERALDO -> "herald_hunt";
            case LLUVIA_DE_FRAGMENTOS -> "shard_rain";
            case ECLIPSE_SANGRIENTO -> "blood_eclipse";
            case TORMENTA_DE_HORDA -> "horde_storm";
            case LUNA_CORRUPTA -> "corrupt_moon";
            case INVASION_INFERNAL -> "infernal_invasion";
            case CONVERGENCIA_DEL_END -> "end_convergence";
            case HORA_DE_CAZA -> "hunting_hour";
        };
    }

    public final String displayName;
    public final boolean regional;
    public final int durationTicks;
    public final int fragmentReward;
    public final int baseObjective;

    WorldEventType(String displayName, boolean regional, int durationTicks, int fragmentReward, int baseObjective) {
        this.displayName = displayName;
        this.regional = regional;
        this.durationTicks = durationTicks;
        this.fragmentReward = fragmentReward;
        this.baseObjective = baseObjective;
    }
}
