package com.astralclasses.logic;

public enum VfxType {
    LIGHTNING_BOLT,
    LIGHTNING_STORM_RING,
    FROST_NOVA,
    ICE_SHATTER,
    FLAME_NOVA,
    EARTH_SLAM,
    ARCANE_MANDALA,
    CELESTIAL_BEAM,
    ENERGY_DOME,
    SLASH_ARC,
    ENERGY_STREAM,
    WIND_VORTEX;

    public static VfxType byId(int ordinal) {
        VfxType[] values = values();
        if (ordinal < 0 || ordinal >= values.length) {
            return ARCANE_MANDALA;
        }
        return values[ordinal];
    }
}
