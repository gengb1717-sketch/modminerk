package com.astralclasses.data;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

public class PlayerClassData {
    private RpgClass rpgClass;
    private RpgArchetype archetype;
    private float mana;
    private int abilityCooldownTicks;
    private int rageTicks;
    private boolean eclipseSolarStance;

    /**
     * Stage 2 foundation: stores mastery progress (0..100) for elemental & legendary magic schools
     * (e.g., "fire", "ice", "lightning", "wind", "earth", "nature", "lava", "gravity", "time").
     */
    private final Map<String, Integer> schoolProgress;

    public PlayerClassData() {
        this(RpgClass.NONE, RpgArchetype.NONE, 0.0f, 0, 0, true, new HashMap<>());
    }

    public PlayerClassData(
            RpgClass rpgClass,
            RpgArchetype archetype,
            float mana,
            int abilityCooldownTicks,
            int rageTicks,
            boolean eclipseSolarStance,
            Map<String, Integer> schoolProgress
    ) {
        this.rpgClass = rpgClass == null ? RpgClass.NONE : rpgClass;
        this.archetype = archetype == null ? RpgArchetype.NONE : archetype;
        this.mana = Math.max(0.0f, mana);
        this.abilityCooldownTicks = Math.max(0, abilityCooldownTicks);
        this.rageTicks = Math.max(0, rageTicks);
        this.eclipseSolarStance = eclipseSolarStance;
        this.schoolProgress = new HashMap<>(schoolProgress == null ? Map.of() : schoolProgress);
    }

    private static PlayerClassData fromCodec(
            String className,
            String archetypeName,
            float mana,
            int cooldown,
            int rageTicks,
            boolean solar,
            Map<String, Integer> schools
    ) {
        return new PlayerClassData(
                RpgClass.fromName(className),
                RpgArchetype.fromName(archetypeName),
                mana,
                cooldown,
                rageTicks,
                solar,
                schools
        );
    }

    public static final Codec<PlayerClassData> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.STRING.fieldOf("rpg_class").forGetter(d -> d.rpgClass.name()),
            Codec.STRING.fieldOf("archetype").forGetter(d -> d.archetype.name()),
            Codec.FLOAT.fieldOf("mana").forGetter(d -> d.mana),
            Codec.INT.fieldOf("ability_cooldown").forGetter(d -> d.abilityCooldownTicks),
            Codec.INT.fieldOf("rage_ticks").forGetter(d -> d.rageTicks),
            Codec.BOOL.fieldOf("eclipse_solar").forGetter(d -> d.eclipseSolarStance),
            Codec.unboundedMap(Codec.STRING, Codec.INT)
                    .optionalFieldOf("school_progress", Map.of())
                    .forGetter(d -> d.schoolProgress)
    ).apply(instance, PlayerClassData::fromCodec));

    public static final StreamCodec<RegistryFriendlyByteBuf, PlayerClassData> STREAM_CODEC = new StreamCodec<>() {
        @Override
        public PlayerClassData decode(RegistryFriendlyByteBuf buf) {
            RpgClass rpgClass = RpgClass.fromName(buf.readUtf());
            RpgArchetype archetype = RpgArchetype.fromName(buf.readUtf());
            float mana = buf.readFloat();
            int cooldown = buf.readVarInt();
            int rageTicks = buf.readVarInt();
            boolean solar = buf.readBoolean();
            int size = buf.readVarInt();
            Map<String, Integer> schools = new HashMap<>();
            for (int i = 0; i < size; i++) {
                schools.put(buf.readUtf(), buf.readVarInt());
            }
            return new PlayerClassData(rpgClass, archetype, mana, cooldown, rageTicks, solar, schools);
        }

        @Override
        public void encode(RegistryFriendlyByteBuf buf, PlayerClassData data) {
            buf.writeUtf(data.rpgClass.name());
            buf.writeUtf(data.archetype.name());
            buf.writeFloat(data.mana);
            buf.writeVarInt(data.abilityCooldownTicks);
            buf.writeVarInt(data.rageTicks);
            buf.writeBoolean(data.eclipseSolarStance);
            buf.writeVarInt(data.schoolProgress.size());
            for (Map.Entry<String, Integer> entry : data.schoolProgress.entrySet()) {
                buf.writeUtf(entry.getKey());
                buf.writeVarInt(entry.getValue());
            }
        }
    };

    public RpgClass getRpgClass() {
        return rpgClass;
    }

    public void setRpgClass(RpgClass rpgClass) {
        this.rpgClass = rpgClass;
        this.archetype = RpgArchetype.NONE;
        this.rageTicks = 0;
        this.abilityCooldownTicks = 0;
        this.mana = getMaxMana();
    }

    public RpgArchetype getArchetype() {
        return archetype;
    }

    public void setArchetype(RpgArchetype archetype) {
        this.archetype = archetype;
        this.mana = Math.min(getMaxMana(), this.mana + 25.0f);
    }

    public boolean hasClass() {
        return rpgClass != RpgClass.NONE;
    }

    public boolean hasArchetype() {
        return archetype != RpgArchetype.NONE;
    }

    public float getMaxMana() {
        float base = rpgClass.getBaseMaxMana();
        if (archetype == RpgArchetype.MYSTIC_ARCHER) {
            base += 50.0f;
        } else if (archetype == RpgArchetype.RUNIC_SHAMAN) {
            base += 50.0f;
        } else if (archetype == RpgArchetype.ARCHIVIST) {
            base += 60.0f;
        } else if (archetype == RpgArchetype.METAMAGE) {
            base += 30.0f;
        } else if (archetype == RpgArchetype.BARRIER_WARDEN) {
            base += 20.0f;
        }
        return base;
    }

    public float getMana() {
        return mana;
    }

    public void setMana(float mana) {
        this.mana = Math.max(0.0f, Math.min(getMaxMana(), mana));
    }

    public boolean consumeMana(float amount) {
        if (this.mana < amount) {
            return false;
        }
        this.mana -= amount;
        return true;
    }

    public void addMana(float amount) {
        setMana(this.mana + amount);
    }

    public int getAbilityCooldownTicks() {
        return abilityCooldownTicks;
    }

    public void setAbilityCooldownTicks(int ticks) {
        this.abilityCooldownTicks = Math.max(0, ticks);
    }

    public int getRageTicks() {
        return rageTicks;
    }

    public void setRageTicks(int ticks) {
        this.rageTicks = Math.max(0, ticks);
    }

    public boolean isRaging() {
        return rageTicks > 0;
    }

    public boolean isEclipseSolarStance() {
        return eclipseSolarStance;
    }

    public void toggleEclipseStance() {
        this.eclipseSolarStance = !this.eclipseSolarStance;
    }

    public int getSchoolProgress(String schoolId) {
        return schoolProgress.getOrDefault(schoolId, 0);
    }

    public void setSchoolProgress(String schoolId, int value) {
        schoolProgress.put(schoolId, Math.max(0, Math.min(100, value)));
    }

    public Map<String, Integer> getSchoolProgressView() {
        return Collections.unmodifiableMap(schoolProgress);
    }

    public void resetAll() {
        this.rpgClass = RpgClass.NONE;
        this.archetype = RpgArchetype.NONE;
        this.mana = 0.0f;
        this.abilityCooldownTicks = 0;
        this.rageTicks = 0;
        this.eclipseSolarStance = true;
        this.schoolProgress.clear();
    }
}
