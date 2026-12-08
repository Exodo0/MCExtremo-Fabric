package com.egologic.mcextremo.progression.skill;

public enum SkillBranch {
    CORE("Nucleo", 0xFFD6A84B),
    VANGUARD("Vanguardia", 0xFF5FC4D8),
    FURY("Furia", 0xFFE25D4F),
    HUNTER("Cazador", 0xFF70B85A),
    EXPLORER("Explorador", 0xFFE8C65A),
    ARTIFICER("Artifice", 0xFFC887E8),
    GUARDIAN("Guardian", 0xFF6EA0E8);

    private final String displayName;
    private final int color;

    SkillBranch(String displayName, int color) {
        this.displayName = displayName;
        this.color = color;
    }

    public String getDisplayName() {
        return displayName;
    }

    public int getColor() {
        return color;
    }
}
