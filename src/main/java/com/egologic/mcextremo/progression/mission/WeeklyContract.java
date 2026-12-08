package com.egologic.mcextremo.progression.mission;

public enum WeeklyContract {
    HORDE_BREAKER("horde_breaker", "Completa 5 hordas", 5),
    EVENT_VETERAN("event_veteran", "Supera 3 eventos mundiales", 3),
    EXTERMINATOR("exterminator", "Derrota 150 criaturas hostiles", 150),
    TRIAL_MASTER("trial_master", "Completa 2 Trials", 2),
    SHARD_HUNTER("shard_hunter", "Consigue 80 fragmentos", 80);

    public final String id;
    public final String description;
    public final int objective;

    WeeklyContract(String id, String description, int objective) {
        this.id = id;
        this.description = description;
        this.objective = objective;
    }

    public static WeeklyContract byId(String id) {
        for (WeeklyContract contract : values()) if (contract.id.equals(id)) return contract;
        return null;
    }
}
