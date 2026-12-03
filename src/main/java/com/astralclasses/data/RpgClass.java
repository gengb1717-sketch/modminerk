package com.astralclasses.data;

import net.minecraft.network.chat.Component;

import java.util.Arrays;
import java.util.List;

public enum RpgClass {
    NONE("none", 20.0, 0.0f, 0.0f, 0xAAAAAA),
    WARRIOR("warrior", 22.0, 0.0f, 0.0f, 0xE05A47),
    BARBARIAN("barbarian", 26.0, 40.0f, 0.15f, 0xD9822B),
    WIZARD("wizard", 16.0, 120.0f, 0.45f, 0x4E8DF5),
    STARCALLER("starcaller", 18.0, 80.0f, 0.35f, 0xA86BF0);

    private final String id;
    private final double baseMaxHealth;
    private final float baseMaxMana;
    private final float baseManaRegenPerSecond;
    private final int color;

    RpgClass(String id, double baseMaxHealth, float baseMaxMana, float baseManaRegenPerSecond, int color) {
        this.id = id;
        this.baseMaxHealth = baseMaxHealth;
        this.baseMaxMana = baseMaxMana;
        this.baseManaRegenPerSecond = baseManaRegenPerSecond;
        this.color = color;
    }

    public String getId() {
        return id;
    }

    public double getBaseMaxHealth() {
        return baseMaxHealth;
    }

    public float getBaseMaxMana() {
        return baseMaxMana;
    }

    public float getBaseManaRegenPerSecond() {
        return baseManaRegenPerSecond;
    }

    public int getColor() {
        return color;
    }

    public Component getDisplayName() {
        return Component.translatable("class.astralclasses." + id);
    }

    public Component getDescription() {
        return Component.translatable("class.astralclasses." + id + ".desc");
    }

    public List<RpgArchetype> getArchetypes() {
        return Arrays.stream(RpgArchetype.values())
                .filter(a -> a.getParentClass() == this)
                .toList();
    }

    public static RpgClass fromName(String name) {
        for (RpgClass value : values()) {
            if (value.name().equalsIgnoreCase(name) || value.id.equalsIgnoreCase(name)) {
                return value;
            }
        }
        return NONE;
    }
}
