package com.astralclasses.data;

import net.minecraft.network.chat.Component;

public enum RpgAbility {
    // --- WARRIOR ---
    WARRIOR_SURGE("warrior_surge", "Боевой натиск", "Рывок силы и скорости на 6 сек.",
            RpgClass.WARRIOR, RpgArchetype.NONE, null, 0f, 280, 0xE05A47),
    SAMURAI_SPIRIT("samurai_spirit", "Боевой дух", "Даёт золотые сердца, силу и ускорение.",
            RpgClass.WARRIOR, RpgArchetype.SAMURAI, null, 0f, 300, 0xFF6B6B),
    SAMURAI_IAIDO("samurai_iaido", "Рассекающий рывок", "Стремительный выпад вперёд, рассекающий всех врагов на пути.",
            RpgClass.WARRIOR, RpgArchetype.SAMURAI, "samurai_iaido", 0f, 220, 0xFF4757),
    MYSTIC_SIGHT("mystic_sight", "Мистический прицел", "Подсвечивает и замедляет врагов в радиусе 18 блоков.",
            RpgClass.WARRIOR, RpgArchetype.MYSTIC_ARCHER, null, 20f, 240, 0x56CCF2),
    MYSTIC_VOLLEY("mystic_volley", "Мистический залп", "Выпускает веер из 5 светящихся магических стрел.",
            RpgClass.WARRIOR, RpgArchetype.MYSTIC_ARCHER, "archer_volley", 25f, 180, 0x38BDF8),
    BLADE_STANCE("blade_stance", "Стойка дуэлянта", "Сопротивление урону II и всплеск боевой мощи.",
            RpgClass.WARRIOR, RpgArchetype.BLADE_MASTER, null, 0f, 300, 0xE2B857),
    BLADE_WHIRLWIND("blade_whirlwind", "Вихрь клинков", "Круговой золотой удар, отбрасывающий и ранящий врагов вокруг.",
            RpgClass.WARRIOR, RpgArchetype.BLADE_MASTER, "blade_whirlwind", 0f, 220, 0xF59E0B),

    // --- BARBARIAN ---
    BARBARIAN_RAGE("barbarian_rage", "Ярость", "Включает боевую Ярость. У Великана увеличивает рост, у Громобоя бьёт молниями.",
            RpgClass.BARBARIAN, RpgArchetype.NONE, null, 0f, 360, 0xD9822B),
    GIANT_SLAM_HILL("giant_slam_hill", "Удар Великана: Холм", "Сотрясает землю, подбрасывает и оглушает врагов вокруг.",
            RpgClass.BARBARIAN, RpgArchetype.GIANT, "giant_slam_hill", 0f, 260, 0xC98A4B),
    GIANT_SLAM_STORM("giant_slam_storm", "Удар Великана: Гроза", "Громовой удар по земле с серией разрядов молний.",
            RpgClass.BARBARIAN, RpgArchetype.GIANT, "giant_slam_storm", 0f, 300, 0x38BDF8),
    GIANT_SLAM_FIRE("giant_slam_fire", "Удар Великана: Пламя", "Вулканическая волна, сжигающая всех врагов вокруг.",
            RpgClass.BARBARIAN, RpgArchetype.GIANT, "giant_slam_fire", 0f, 280, 0xFF5722),
    GIANT_SLAM_FROST("giant_slam_frost", "Удар Великана: Мороз", "Ледяной удар, сковывающий и замораживающий врагов.",
            RpgClass.BARBARIAN, RpgArchetype.GIANT, "giant_slam_frost", 0f, 280, 0x67E8F9),
    STORM_LEAP("storm_leap", "Громовой рывок", "Молниеносный прыжок вперёд с ударом грома при приземлении.",
            RpgClass.BARBARIAN, RpgArchetype.STORMCALLER, "storm_leap", 0f, 220, 0x60A5FA),
    RUNIC_TOTEM("runic_totem", "Рунный тотем", "Рисует рунический круг, дающий регенерацию, щит и огнестойкость.",
            RpgClass.BARBARIAN, RpgArchetype.RUNIC_SHAMAN, null, 30f, 300, 0x4ADE80),
    RUNIC_BURST("runic_burst", "Рунный взрыв", "Высвобождает столб древних рун, наносящий урон и усиливающий атаки.",
            RpgClass.BARBARIAN, RpgArchetype.RUNIC_SHAMAN, "shaman_rune_burst", 35f, 220, 0x34D399),

    // --- WIZARD (только базовый импульс + 1 фирменная способность архетипа; заклинания будут из мира) ---
    WIZARD_PULSE("wizard_pulse", "Арканный всплеск", "Руническая волна чистой энергии, отбрасывающая врагов вокруг.",
            RpgClass.WIZARD, RpgArchetype.NONE, null, 25f, 110, 0x60A5FA),
    ARCHIVIST_RESONANCE("archivist_resonance", "Арканный резонанс", "Восстанавливает 50% маны, раскрывает мандалу и поражает врагов волной рун.",
            RpgClass.WIZARD, RpgArchetype.ARCHIVIST, "archivist_resonance", 0f, 340, 0x818CF8),
    METAMAGE_SUPERNOVA("metamage_supernova", "Сверхновая Формула", "Мощнейший многослойный арканный взрыв с лучами энергии по всем врагам рядом.",
            RpgClass.WIZARD, RpgArchetype.METAMAGE, "metamage_supernova", 55f, 240, 0xF472B6),
    BARRIER_DOME("barrier_dome", "Зеркальный купол", "Создаёт 3D-сферу магии, даёт прочный барьер поглощения и отбрасывает врагов.",
            RpgClass.WIZARD, RpgArchetype.BARRIER_WARDEN, "barrier_dome", 45f, 300, 0x22D3EE),

    // --- STARCALLER (открывает заклинания духов и звёзд в своём древе) ---
    STARCALLER_CALL("starcaller_call", "Звёздный зов", "Лучи звёздного света поражают и подсвечивают врагов вокруг.",
            RpgClass.STARCALLER, RpgArchetype.NONE, null, 20f, 150, 0xC084FC),
    STAR_FALLING_STAR("star_falling_star", "Падающая звезда", "Обрушивает с неба метеорный луч в точку вашего взгляда.",
            RpgClass.STARCALLER, RpgArchetype.NONE, "star_falling_star", 30f, 160, 0xFDE047),
    TWILIGHT_VEIL("twilight_veil", "Слияние с сумерками", "Укрывает тенью: невидимость, скорость и ночное зрение.",
            RpgClass.STARCALLER, RpgArchetype.TWILIGHT_MIMIC, null, 25f, 280, 0x9575CD),
    TWILIGHT_STEP("twilight_step", "Шаг сквозь тень", "Мгновенный телепорт в точку взгляда с сумеречной вспышкой урона.",
            RpgClass.STARCALLER, RpgArchetype.TWILIGHT_MIMIC, "twilight_step", 25f, 160, 0xA855F7),
    TWILIGHT_NOVA("twilight_nova", "Гнев Сумерек", "Тёмно-звёздная мандала вытягивает жизненную силу из всех врагов рядом.",
            RpgClass.STARCALLER, RpgArchetype.TWILIGHT_MIMIC, "twilight_nova", 40f, 260, 0x7E22CE),
    HERALD_BIND("herald_bind", "Оковы Созвездия", "Звёздные цепи обездвиживают и ослабляют врагов в большом радиусе.",
            RpgClass.STARCALLER, RpgArchetype.CONSTELLATION_HERALD, "herald_bind", 30f, 240, 0xFACC15),
    HERALD_STARFALL("herald_starfall", "Звёздный дождь", "Обрушивает серию небесных лучей на всех ближайших противников.",
            RpgClass.STARCALLER, RpgArchetype.CONSTELLATION_HERALD, "herald_starfall", 45f, 280, 0xFEF08A),
    ECLIPSE_STANCE("eclipse_stance", "Смена Затмения", "Переключает стойку Солнца (огонь и мощь) и Луны (щит и холод).",
            RpgClass.STARCALLER, RpgArchetype.ECLIPSE_WEAVER, null, 0f, 100, 0xFB923C),
    ECLIPSE_FLARE("eclipse_flare", "Солнечная вспышка", "Выпускает солнечную корону, сжигая и ослепляя врагов вокруг.",
            RpgClass.STARCALLER, RpgArchetype.ECLIPSE_WEAVER, "eclipse_flare", 35f, 220, 0xFF7043),
    ECLIPSE_MOONFIELD("eclipse_moonfield", "Лунное затмение", "Лунное поле исцеляет вас, даёт барьер и сковывает врагов холодом.",
            RpgClass.STARCALLER, RpgArchetype.ECLIPSE_WEAVER, "eclipse_moonfield", 35f, 260, 0x7DD3FC);

    private final String id;
    private final String displayName;
    private final String description;
    private final RpgClass parentClass;
    private final RpgArchetype parentArchetype;
    private final String requiredSkillId;
    private final float manaCost;
    private final int cooldownTicks;
    private final int color;

    RpgAbility(String id, String displayName, String description,
               RpgClass parentClass, RpgArchetype parentArchetype, String requiredSkillId,
               float manaCost, int cooldownTicks, int color) {
        this.id = id;
        this.displayName = displayName;
        this.description = description;
        this.parentClass = parentClass;
        this.parentArchetype = parentArchetype;
        this.requiredSkillId = requiredSkillId;
        this.manaCost = manaCost;
        this.cooldownTicks = cooldownTicks;
        this.color = color;
    }

    public String getId() { return id; }
    public Component getDisplayName() { return Component.literal(displayName); }
    public Component getDescription() { return Component.literal(description); }
    public RpgClass getParentClass() { return parentClass; }
    public RpgArchetype getParentArchetype() { return parentArchetype; }
    public String getRequiredSkillId() { return requiredSkillId; }
    public float getManaCost() { return manaCost; }
    public int getCooldownTicks() { return cooldownTicks; }
    public int getColor() { return color; }

    public static RpgAbility fromName(String name) {
        if (name == null || name.isEmpty()) return null;
        for (RpgAbility value : values()) {
            if (value.name().equalsIgnoreCase(name) || value.id.equalsIgnoreCase(name)) {
                return value;
            }
        }
        return null;
    }
}
