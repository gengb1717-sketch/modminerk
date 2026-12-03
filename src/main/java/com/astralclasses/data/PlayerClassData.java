package com.astralclasses.data;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class PlayerClassData {
    public static final int MAX_CLASS_LEVEL = 30;

    private RpgClass rpgClass;
    private RpgArchetype archetype;
    private int classLevel;
    private int classXp;
    private int skillPoints;
    private float mana;
    private int abilityCooldownTicks;
    private int rageTicks;
    private boolean eclipseSolarStance;
    private String selectedAbilityId;
    private final Map<String, Integer> skillRanks;
    private final Map<String, Integer> schoolProgress;

    public PlayerClassData() {
        this(RpgClass.NONE, RpgArchetype.NONE, 1, 0, 1, 0.0f, 0, 0, true, "", new HashMap<>(), new HashMap<>());
    }

    public PlayerClassData(
            RpgClass rpgClass,
            RpgArchetype archetype,
            int classLevel,
            int classXp,
            int skillPoints,
            float mana,
            int abilityCooldownTicks,
            int rageTicks,
            boolean eclipseSolarStance,
            String selectedAbilityId,
            Map<String, Integer> skillRanks,
            Map<String, Integer> schoolProgress
    ) {
        this.rpgClass = rpgClass == null ? RpgClass.NONE : rpgClass;
        this.archetype = archetype == null ? RpgArchetype.NONE : archetype;
        this.classLevel = Math.max(1, Math.min(MAX_CLASS_LEVEL, classLevel));
        this.classXp = Math.max(0, classXp);
        this.skillPoints = Math.max(0, skillPoints);
        this.mana = Math.max(0.0f, mana);
        this.abilityCooldownTicks = Math.max(0, abilityCooldownTicks);
        this.rageTicks = Math.max(0, rageTicks);
        this.eclipseSolarStance = eclipseSolarStance;
        this.selectedAbilityId = selectedAbilityId == null ? "" : selectedAbilityId;
        this.skillRanks = new HashMap<>(skillRanks == null ? Map.of() : skillRanks);
        this.schoolProgress = new HashMap<>(schoolProgress == null ? Map.of() : schoolProgress);
    }

    private static PlayerClassData fromCodec(
            String className, String archetypeName, int classLevel, int classXp, int skillPoints,
            float mana, int cooldown, int rageTicks, boolean solar, String selectedAbility,
            Map<String, Integer> skillRanks, Map<String, Integer> schools
    ) {
        return new PlayerClassData(
                RpgClass.fromName(className), RpgArchetype.fromName(archetypeName),
                classLevel, classXp, skillPoints, mana, cooldown, rageTicks,
                solar, selectedAbility, skillRanks, schools
        );
    }

    public static final Codec<PlayerClassData> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.STRING.fieldOf("rpg_class").forGetter(d -> d.rpgClass.name()),
            Codec.STRING.fieldOf("archetype").forGetter(d -> d.archetype.name()),
            Codec.INT.optionalFieldOf("class_level", 1).forGetter(d -> d.classLevel),
            Codec.INT.optionalFieldOf("class_xp", 0).forGetter(d -> d.classXp),
            Codec.INT.optionalFieldOf("skill_points", 1).forGetter(d -> d.skillPoints),
            Codec.FLOAT.optionalFieldOf("mana", 0.0f).forGetter(d -> d.mana),
            Codec.INT.optionalFieldOf("ability_cooldown", 0).forGetter(d -> d.abilityCooldownTicks),
            Codec.INT.optionalFieldOf("rage_ticks", 0).forGetter(d -> d.rageTicks),
            Codec.BOOL.optionalFieldOf("eclipse_solar", true).forGetter(d -> d.eclipseSolarStance),
            Codec.STRING.optionalFieldOf("selected_ability", "").forGetter(d -> d.selectedAbilityId),
            Codec.unboundedMap(Codec.STRING, Codec.INT).optionalFieldOf("skill_ranks", Map.of()).forGetter(d -> d.skillRanks),
            Codec.unboundedMap(Codec.STRING, Codec.INT).optionalFieldOf("school_progress", Map.of()).forGetter(d -> d.schoolProgress)
    ).apply(instance, PlayerClassData::fromCodec));

    public static final StreamCodec<RegistryFriendlyByteBuf, PlayerClassData> STREAM_CODEC = new StreamCodec<>() {
        @Override
        public PlayerClassData decode(RegistryFriendlyByteBuf buf) {
            RpgClass rpgClass = RpgClass.fromName(buf.readUtf());
            RpgArchetype archetype = RpgArchetype.fromName(buf.readUtf());
            int level = buf.readVarInt();
            int xp = buf.readVarInt();
            int points = buf.readVarInt();
            float mana = buf.readFloat();
            int cooldown = buf.readVarInt();
            int rageTicks = buf.readVarInt();
            boolean solar = buf.readBoolean();
            String selected = buf.readUtf();

            int skillSize = buf.readVarInt();
            Map<String, Integer> skills = new HashMap<>();
            for (int i = 0; i < skillSize; i++) {
                skills.put(buf.readUtf(), buf.readVarInt());
            }

            int schoolSize = buf.readVarInt();
            Map<String, Integer> schools = new HashMap<>();
            for (int i = 0; i < schoolSize; i++) {
                schools.put(buf.readUtf(), buf.readVarInt());
            }
            return new PlayerClassData(rpgClass, archetype, level, xp, points, mana, cooldown, rageTicks, solar, selected, skills, schools);
        }

        @Override
        public void encode(RegistryFriendlyByteBuf buf, PlayerClassData data) {
            buf.writeUtf(data.rpgClass.name());
            buf.writeUtf(data.archetype.name());
            buf.writeVarInt(data.classLevel);
            buf.writeVarInt(data.classXp);
            buf.writeVarInt(data.skillPoints);
            buf.writeFloat(data.mana);
            buf.writeVarInt(data.abilityCooldownTicks);
            buf.writeVarInt(data.rageTicks);
            buf.writeBoolean(data.eclipseSolarStance);
            buf.writeUtf(data.selectedAbilityId);

            buf.writeVarInt(data.skillRanks.size());
            for (Map.Entry<String, Integer> entry : data.skillRanks.entrySet()) {
                buf.writeUtf(entry.getKey());
                buf.writeVarInt(entry.getValue());
            }

            buf.writeVarInt(data.schoolProgress.size());
            for (Map.Entry<String, Integer> entry : data.schoolProgress.entrySet()) {
                buf.writeUtf(entry.getKey());
                buf.writeVarInt(entry.getValue());
            }
        }
    };

    public RpgClass getRpgClass() { return rpgClass; }
    public RpgArchetype getArchetype() { return archetype; }
    public boolean hasClass() { return rpgClass != RpgClass.NONE; }
    public boolean hasArchetype() { return archetype != RpgArchetype.NONE; }

    public void setRpgClass(RpgClass rpgClass) {
        this.rpgClass = rpgClass;
        this.archetype = RpgArchetype.NONE;
        this.classLevel = 1;
        this.classXp = 0;
        this.skillPoints = 1;
        this.rageTicks = 0;
        this.abilityCooldownTicks = 0;
        this.skillRanks.clear();
        this.mana = getMaxMana();
        List<RpgAbility> unlocked = getUnlockedAbilities();
        this.selectedAbilityId = unlocked.isEmpty() ? "" : unlocked.get(0).getId();
    }

    public void setArchetype(RpgArchetype archetype) {
        this.archetype = archetype;
        this.skillPoints += 1; // Бонусное очко при выборе архетипа
        this.mana = Math.min(getMaxMana(), this.mana + 30.0f);
    }

    // --- CLASS LEVEL & XP ---

    public int getClassLevel() { return classLevel; }
    public int getClassXp() { return classXp; }
    public int getSkillPoints() { return skillPoints; }
    public void addSkillPoints(int amount) { this.skillPoints = Math.max(0, this.skillPoints + amount); }

    public int getXpForNextLevel() {
        if (classLevel >= MAX_CLASS_LEVEL) return 0;
        int n = classLevel - 1;
        return 80 + n * 45 + n * n * 8;
    }

    /**
     * Добавляет опыт класса. Возвращает количество полученных уровней.
     */
    public int addClassXp(int amount) {
        if (!hasClass() || classLevel >= MAX_CLASS_LEVEL || amount <= 0) return 0;
        this.classXp += amount;
        int levelsGained = 0;
        while (classLevel < MAX_CLASS_LEVEL) {
            int needed = getXpForNextLevel();
            if (this.classXp >= needed) {
                this.classXp -= needed;
                this.classLevel++;
                this.skillPoints++;
                levelsGained++;
            } else {
                break;
            }
        }
        if (classLevel >= MAX_CLASS_LEVEL) {
            this.classXp = 0;
        }
        return levelsGained;
    }

    // --- SKILL TREE ---

    public int getSkillRank(String skillId) {
        return skillRanks.getOrDefault(skillId, 0);
    }

    public boolean canUpgradeSkill(SkillNode node) {
        if (node == null || !hasClass()) return false;
        if (skillPoints <= 0) return false;
        if (node.getParentClass() != rpgClass) return false;
        if (node.isArchetypeNode() && node.getParentArchetype() != archetype) return false;
        if (getSkillRank(node.getId()) >= node.getMaxRank()) return false;
        if (node.getPrerequisiteId() != null && getSkillRank(node.getPrerequisiteId()) <= 0) return false;
        return true;
    }

    public boolean upgradeSkill(SkillNode node) {
        if (!canUpgradeSkill(node)) return false;
        int nextRank = getSkillRank(node.getId()) + 1;
        skillRanks.put(node.getId(), nextRank);
        skillPoints--;
        if (node.getUnlocksAbility() != null) {
            this.selectedAbilityId = node.getUnlocksAbility().getId();
        }
        this.mana = Math.min(getMaxMana(), this.mana + 15.0f);
        return true;
    }

    public Map<String, Integer> getSkillRanksView() {
        return Collections.unmodifiableMap(skillRanks);
    }

    // --- ABILITIES ---

    public List<RpgAbility> getUnlockedAbilities() {
        if (!hasClass()) return List.of();
        List<RpgAbility> list = new ArrayList<>();
        for (RpgAbility ability : RpgAbility.values()) {
            if (ability.getParentClass() != rpgClass) continue;
            if (ability.getParentArchetype() != RpgArchetype.NONE && ability.getParentArchetype() != archetype) continue;
            if (ability.getRequiredSkillId() != null && getSkillRank(ability.getRequiredSkillId()) <= 0) continue;
            list.add(ability);
        }
        return list;
    }

    public RpgAbility getSelectedAbility() {
        List<RpgAbility> unlocked = getUnlockedAbilities();
        if (unlocked.isEmpty()) return null;
        RpgAbility current = RpgAbility.fromName(selectedAbilityId);
        if (current != null && unlocked.contains(current)) {
            return current;
        }
        this.selectedAbilityId = unlocked.get(0).getId();
        return unlocked.get(0);
    }

    public boolean setSelectedAbility(RpgAbility ability) {
        if (ability == null) return false;
        if (getUnlockedAbilities().contains(ability)) {
            this.selectedAbilityId = ability.getId();
            return true;
        }
        return false;
    }

    public RpgAbility cycleSelectedAbility() {
        List<RpgAbility> unlocked = getUnlockedAbilities();
        if (unlocked.isEmpty()) return null;
        RpgAbility current = getSelectedAbility();
        int idx = unlocked.indexOf(current);
        RpgAbility next = unlocked.get((idx + 1) % unlocked.size());
        this.selectedAbilityId = next.getId();
        return next;
    }

    // --- MANA & TIMERS ---

    public float getMaxMana() {
        float base = rpgClass.getBaseMaxMana();
        if (archetype == RpgArchetype.MYSTIC_ARCHER || archetype == RpgArchetype.RUNIC_SHAMAN) base += 50.0f;
        else if (archetype == RpgArchetype.ARCHIVIST) base += 60.0f;
        else if (archetype == RpgArchetype.METAMAGE) base += 30.0f;
        else if (archetype == RpgArchetype.BARRIER_WARDEN) base += 20.0f;

        base += getSkillRank("wiz_mana") * 35.0f;
        base += getSkillRank("archivist_pool") * 40.0f;
        base += getSkillRank("meta_eff") * 25.0f;
        base += getSkillRank("warden_armor") * 20.0f;
        base += getSkillRank("archer_mana") * 25.0f;
        base += getSkillRank("shaman_mana") * 30.0f;
        base += getSkillRank("star_mana") * 25.0f;
        base += getSkillRank("herald_focus") * 20.0f;
        base += getSkillRank("eclipse_mastery") * 20.0f;
        return base;
    }

    public float getCooldownMultiplier() {
        float reduction = getSkillRank("wiz_cdr") * 0.10f
                + getSkillRank("archivist_cd") * 0.12f
                + getSkillRank("war_shield") * 0.12f
                + getSkillRank("star_vitality") * 0.08f;
        return Math.max(0.40f, 1.0f - reduction);
    }

    public float getMagicPowerMultiplier() {
        return 1.0f
                + getSkillRank("wiz_power") * 0.15f
                + getSkillRank("meta_amp") * 0.20f
                + getSkillRank("herald_focus") * 0.15f;
    }

    public float getMana() { return mana; }
    public void setMana(float mana) { this.mana = Math.max(0.0f, Math.min(getMaxMana(), mana)); }
    public boolean consumeMana(float amount) {
        if (this.mana < amount) return false;
        this.mana -= amount;
        return true;
    }
    public void addMana(float amount) { setMana(this.mana + amount); }

    public int getAbilityCooldownTicks() { return abilityCooldownTicks; }
    public void setAbilityCooldownTicks(int ticks) { this.abilityCooldownTicks = Math.max(0, ticks); }
    public int getRageTicks() { return rageTicks; }
    public void setRageTicks(int ticks) { this.rageTicks = Math.max(0, ticks); }
    public boolean isRaging() { return rageTicks > 0; }
    public boolean isEclipseSolarStance() { return eclipseSolarStance; }
    public void toggleEclipseStance() { this.eclipseSolarStance = !this.eclipseSolarStance; }

    public int getSchoolProgress(String schoolId) { return schoolProgress.getOrDefault(schoolId, 0); }
    public void setSchoolProgress(String schoolId, int value) { schoolProgress.put(schoolId, Math.max(0, Math.min(100, value))); }
    public Map<String, Integer> getSchoolProgressView() { return Collections.unmodifiableMap(schoolProgress); }

    public void resetAll() {
        this.rpgClass = RpgClass.NONE;
        this.archetype = RpgArchetype.NONE;
        this.classLevel = 1;
        this.classXp = 0;
        this.skillPoints = 1;
        this.mana = 0.0f;
        this.abilityCooldownTicks = 0;
        this.rageTicks = 0;
        this.eclipseSolarStance = true;
        this.selectedAbilityId = "";
        this.skillRanks.clear();
        this.schoolProgress.clear();
    }
}
