package com.astralclasses.data;

import net.minecraft.network.chat.Component;

public enum RpgArchetype {
    NONE("none", RpgClass.NONE, 0xAAAAAA),

    // Warrior
    SAMURAI("samurai", RpgClass.WARRIOR, 0xFF6B6B),
    MYSTIC_ARCHER("mystic_archer", RpgClass.WARRIOR, 0x56CCF2),
    BLADE_MASTER("blade_master", RpgClass.WARRIOR, 0xE2B857),

    // Barbarian
    GIANT("giant", RpgClass.BARBARIAN, 0xC96A3B),
    STORMCALLER("stormcaller", RpgClass.BARBARIAN, 0x4FC3F7),
    RUNIC_SHAMAN("runic_shaman", RpgClass.BARBARIAN, 0x66BB6A),

    // Wizard
    ARCHIVIST("archivist", RpgClass.WIZARD, 0x7BA7FF),
    METAMAGE("metamage", RpgClass.WIZARD, 0xFF70A6),
    BARRIER_WARDEN("barrier_warden", RpgClass.WIZARD, 0x4DD0E1),

    // Starcaller
    TWILIGHT_MIMIC("twilight_mimic", RpgClass.STARCALLER, 0x9575CD),
    CONSTELLATION_HERALD("constellation_herald", RpgClass.STARCALLER, 0xFFD54F),
    ECLIPSE_WEAVER("eclipse_weaver", RpgClass.STARCALLER, 0xFF8A65);

    public static final int UNLOCK_LEVEL = 10;

    private final String id;
    private final RpgClass parentClass;
    private final int color;

    RpgArchetype(String id, RpgClass parentClass, int color) {
        this.id = id;
        this.parentClass = parentClass;
        this.color = color;
    }

    public String getId() {
        return id;
    }

    public RpgClass getParentClass() {
        return parentClass;
    }

    public int getColor() {
        return color;
    }

    public Component getDisplayName() {
        return Component.translatable("archetype.astralclasses." + id);
    }

    public Component getDescription() {
        return Component.translatable("archetype.astralclasses." + id + ".desc");
    }

    public static RpgArchetype fromName(String name) {
        for (RpgArchetype value : values()) {
            if (value.name().equalsIgnoreCase(name) || value.id.equalsIgnoreCase(name)) {
                return value;
            }
        }
        return NONE;
    }
}
