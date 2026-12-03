package com.astralclasses.data;

import net.minecraft.network.chat.Component;

import java.util.Arrays;
import java.util.List;

public enum SkillNode {
    // ================= WARRIOR: CLASS TREE =================
    WAR_BLADE("war_blade", "Искусство клинка", "+10% урона мечами за каждый ранг.",
            RpgClass.WARRIOR, RpgArchetype.NONE, null, 3, 0, 0, 0xE05A47, null),
    WAR_CRIT("war_crit", "Смертельный выпад", "+15% к урону критических ударов за ранг.",
            RpgClass.WARRIOR, RpgArchetype.NONE, "war_blade", 2, 0, 1, 0xFF6B6B, null),
    WAR_BOW("war_bow", "Меткий стрелок", "+10% урона из лука за каждый ранг.",
            RpgClass.WARRIOR, RpgArchetype.NONE, null, 3, 1, 0, 0x56CCF2, null),
    WAR_VITALITY("war_vitality", "Закалка воина", "+2 макс. ХП и +1 броня за ранг.",
            RpgClass.WARRIOR, RpgArchetype.NONE, null, 3, 2, 0, 0xE2B857, null),
    WAR_SHIELD("war_shield", "Бастион", "-12% КД способностей и повышенная стойкость щита.",
            RpgClass.WARRIOR, RpgArchetype.NONE, "war_vitality", 2, 2, 1, 0xF59E0B, null),

    // WARRIOR: ARCHETYPES
    SAMURAI_SPEED("samurai_speed", "Быстрый клинок", "+10% скорости атаки за каждый ранг.",
            RpgClass.WARRIOR, RpgArchetype.SAMURAI, null, 3, 0, 0, 0xFF6B6B, null),
    SAMURAI_FOCUS("samurai_focus", "Концентрация", "+1.5 урона в ближнем бою за ранг.",
            RpgClass.WARRIOR, RpgArchetype.SAMURAI, null, 2, 1, 0, 0xFB7185, null),
    SAMURAI_IAIDO("samurai_iaido", "Скилл: Рассекающий рывок", "Открывает активный рывок с рассечением всех врагов на линии.",
            RpgClass.WARRIOR, RpgArchetype.SAMURAI, "samurai_speed", 1, 0, 1, 0xFF4757, RpgAbility.SAMURAI_IAIDO),

    ARCHER_MANA("archer_mana", "Эфирный колчан", "+25 макс. маны и +20% регена маны за ранг.",
            RpgClass.WARRIOR, RpgArchetype.MYSTIC_ARCHER, null, 3, 0, 0, 0x56CCF2, null),
    ARCHER_PIERCE("archer_pierce", "Чародейские стрелы", "+12% урона из лука и усиленное замедление.",
            RpgClass.WARRIOR, RpgArchetype.MYSTIC_ARCHER, null, 3, 1, 0, 0x38BDF8, null),
    ARCHER_VOLLEY("archer_volley", "Скилл: Мистический залп", "Открывает веерный залп из 5 магических стрел.",
            RpgClass.WARRIOR, RpgArchetype.MYSTIC_ARCHER, "archer_pierce", 1, 1, 1, 0x0EA5E9, RpgAbility.MYSTIC_VOLLEY),

    BLADE_ARMOR("blade_armor", "Латный мастер", "+2 брони и +2 макс. ХП за каждый ранг.",
            RpgClass.WARRIOR, RpgArchetype.BLADE_MASTER, null, 3, 0, 0, 0xE2B857, null),
    BLADE_THORNS("blade_thorns", "Контратака щитом", "+20% к отражению урона при блоке щитом.",
            RpgClass.WARRIOR, RpgArchetype.BLADE_MASTER, null, 2, 1, 0, 0xFBBF24, null),
    BLADE_WHIRLWIND("blade_whirlwind", "Скилл: Вихрь клинков", "Открывает круговой золотой удар по всем врагам вокруг.",
            RpgClass.WARRIOR, RpgArchetype.BLADE_MASTER, "blade_armor", 1, 0, 1, 0xF59E0B, RpgAbility.BLADE_WHIRLWIND),

    // ================= BARBARIAN: CLASS TREE =================
    BARB_RAGE_DUR("barb_rage_dur", "Неудержимая Ярость", "+3 сек к длительности Ярости за ранг.",
            RpgClass.BARBARIAN, RpgArchetype.NONE, null, 3, 0, 0, 0xD9822B, null),
    BARB_LIFESTEAL("barb_lifesteal", "Жажда битвы", "+8% вампиризма во время Ярости за ранг.",
            RpgClass.BARBARIAN, RpgArchetype.NONE, "barb_rage_dur", 2, 0, 1, 0xEF4444, null),
    BARB_TANK("barb_tank", "Каменная кожа", "+3 макс. ХП и +1 броня за каждый ранг.",
            RpgClass.BARBARIAN, RpgArchetype.NONE, null, 3, 1, 0, 0xC96A3B, null),
    BARB_MIGHT("barb_might", "Дикая мощь", "+1.2 базового урона в ближнем бою за ранг.",
            RpgClass.BARBARIAN, RpgArchetype.NONE, null, 3, 2, 0, 0xF97316, null),

    // BARBARIAN: ARCHETYPES
    GIANT_SIZE("giant_size", "Гигантизм", "Увеличивает рост в Ярости (до 1.77x) и дальность удара.",
            RpgClass.BARBARIAN, RpgArchetype.GIANT, null, 3, 0, 0, 0xC96A3B, null),
    GIANT_COLOSSUS("giant_colossus", "Тело Колосса", "+4 ХП, +1.5 брони и сопротивление отбрасыванию.",
            RpgClass.BARBARIAN, RpgArchetype.GIANT, null, 3, 1, 0, 0xA8A29E, null),
    GIANT_MIGHT("giant_might", "Сокрушитель", "+2 урона и усиленное отбрасывание в Ярости.",
            RpgClass.BARBARIAN, RpgArchetype.GIANT, null, 2, 2, 0, 0xEA580C, null),
    GIANT_SLAM_HILL("giant_slam_hill", "Удар: Холмовой", "Открывает Удар Холмового Великана (землетрясение и подброс).",
            RpgClass.BARBARIAN, RpgArchetype.GIANT, "giant_size", 1, 0, 1, 0xC98A4B, RpgAbility.GIANT_SLAM_HILL),
    GIANT_SLAM_STORM("giant_slam_storm", "Удар: Грозовой", "Открывает Удар Грозового Великана (молнии и шок).",
            RpgClass.BARBARIAN, RpgArchetype.GIANT, "giant_size", 1, 1, 1, 0x38BDF8, RpgAbility.GIANT_SLAM_STORM),
    GIANT_SLAM_FIRE("giant_slam_fire", "Удар: Огненный", "Открывает Удар Огненного Великана (вулканическое кольцо).",
            RpgClass.BARBARIAN, RpgArchetype.GIANT, "giant_size", 1, 2, 1, 0xFF5722, RpgAbility.GIANT_SLAM_FIRE),
    GIANT_SLAM_FROST("giant_slam_frost", "Удар: Морозный", "Открывает Удар Морозного Великана (ледяная волна).",
            RpgClass.BARBARIAN, RpgArchetype.GIANT, "giant_size", 1, 3, 1, 0x67E8F9, RpgAbility.GIANT_SLAM_FROST),

    STORM_CHANCE("storm_chance", "Гнев бури", "+10% шанс вызвать молнию при ударе за ранг.",
            RpgClass.BARBARIAN, RpgArchetype.STORMCALLER, null, 3, 0, 0, 0x4FC3F7, null),
    STORM_SPEED("storm_speed", "Искра скорости", "+10% скорости атаки и +1.5 урона за ранг.",
            RpgClass.BARBARIAN, RpgArchetype.STORMCALLER, null, 2, 1, 0, 0x60A5FA, null),
    STORM_LEAP("storm_leap", "Скилл: Громовой рывок", "Открывает рывок вперёд с ударом грома.",
            RpgClass.BARBARIAN, RpgArchetype.STORMCALLER, "storm_chance", 1, 0, 1, 0x38BDF8, RpgAbility.STORM_LEAP),

    SHAMAN_MANA("shaman_mana", "Рунный источник", "+30 макс. маны и +25% регена за ранг.",
            RpgClass.BARBARIAN, RpgArchetype.RUNIC_SHAMAN, null, 3, 0, 0, 0x66BB6A, null),
    SHAMAN_WARD("shaman_ward", "Духовная защита", "+2 ХП и +2 брони за каждый ранг.",
            RpgClass.BARBARIAN, RpgArchetype.RUNIC_SHAMAN, null, 2, 1, 0, 0x4ADE80, null),
    SHAMAN_RUNE_BURST("shaman_rune_burst", "Скилл: Рунный взрыв", "Открывает столб древних рун и усиление атак.",
            RpgClass.BARBARIAN, RpgArchetype.RUNIC_SHAMAN, "shaman_mana", 1, 0, 1, 0x34D399, RpgAbility.RUNIC_BURST),

    // ================= WIZARD: CLASS TREE (БЕЗ ЗАКЛИНАНИЙ) =================
    WIZ_MANA("wiz_mana", "Резервуар маны", "+35 к максимальному запасу маны за ранг.",
            RpgClass.WIZARD, RpgArchetype.NONE, null, 4, 0, 0, 0x4E8DF5, null),
    WIZ_REGEN("wiz_regen", "Поток эфира", "+25% к скорости восстановления маны за ранг.",
            RpgClass.WIZARD, RpgArchetype.NONE, "wiz_mana", 3, 0, 1, 0x60A5FA, null),
    WIZ_POWER("wiz_power", "Тайная мощь", "+15% к урону магических умений за ранг.",
            RpgClass.WIZARD, RpgArchetype.NONE, null, 3, 1, 0, 0xA78BFA, null),
    WIZ_CDR("wiz_cdr", "Арканный разум", "-10% к перезарядке умений за каждый ранг.",
            RpgClass.WIZARD, RpgArchetype.NONE, null, 3, 2, 0, 0x38BDF8, null),
    WIZ_SHIELD("wiz_shield", "Эфирный покров", "Поглощает 12% входящего урона за счёт маны (за ранг).",
            RpgClass.WIZARD, RpgArchetype.NONE, "wiz_cdr", 2, 2, 1, 0x22D3EE, null),

    // WIZARD: ARCHETYPES (по 1 активной способности архетипа)
    ARCHIVIST_POOL("archivist_pool", "Бездонный гримуар", "+40 макс. маны и ускоренное восстановление.",
            RpgClass.WIZARD, RpgArchetype.ARCHIVIST, null, 3, 0, 0, 0x7BA7FF, null),
    ARCHIVIST_CD("archivist_cd", "Мастер формул", "-12% перезарядки за ранг и задел для изучения школ.",
            RpgClass.WIZARD, RpgArchetype.ARCHIVIST, null, 2, 1, 0, 0x93C5FD, null),
    ARCHIVIST_RESONANCE("archivist_resonance", "Скилл: Арканный резонанс", "Открывает способность Архивариуса (мандала + 50% маны).",
            RpgClass.WIZARD, RpgArchetype.ARCHIVIST, "archivist_pool", 1, 0, 1, 0x818CF8, RpgAbility.ARCHIVIST_RESONANCE),

    META_AMP("meta_amp", "Перегрузка чар", "+20% к урону и радиусу магических способностей.",
            RpgClass.WIZARD, RpgArchetype.METAMAGE, null, 3, 0, 0, 0xFF70A6, null),
    META_EFF("meta_eff", "Тонкая настройка", "+25 макс. маны и -10% стоимости маны за ранг.",
            RpgClass.WIZARD, RpgArchetype.METAMAGE, null, 2, 1, 0, 0xF472B6, null),
    METAMAGE_SUPERNOVA("metamage_supernova", "Скилл: Сверхновая Формула", "Открывает способность Метамага (разрушительный арканный взрыв).",
            RpgClass.WIZARD, RpgArchetype.METAMAGE, "meta_amp", 1, 0, 1, 0xEC4899, RpgAbility.METAMAGE_SUPERNOVA),

    WARDEN_AEGIS("warden_aegis", "Прочный барьер", "+2 макс. ХП и усиленный пассивный щит поглощения.",
            RpgClass.WIZARD, RpgArchetype.BARRIER_WARDEN, null, 3, 0, 0, 0x4DD0E1, null),
    WARDEN_ARMOR("warden_armor", "Арканный панцирь", "+2 брони и +20 макс. маны за ранг.",
            RpgClass.WIZARD, RpgArchetype.BARRIER_WARDEN, null, 2, 1, 0, 0x06B6D4, null),
    BARRIER_DOME("barrier_dome", "Скилл: Зеркальный купол", "Открывает 3D-купол барьера и мощное поглощение урона.",
            RpgClass.WIZARD, RpgArchetype.BARRIER_WARDEN, "warden_aegis", 1, 0, 1, 0x22D3EE, RpgAbility.BARRIER_DOME),

    // ================= STARCALLER: CLASS TREE (ДУХИ И ЗВЁЗДЫ) =================
    STAR_MANA("star_mana", "Приток звёзд", "+25 макс. маны и +20% регена маны за ранг.",
            RpgClass.STARCALLER, RpgArchetype.NONE, null, 3, 0, 0, 0xA86BF0, null),
    STAR_SKY("star_sky", "Связь с небом", "+10% урона ночью и частичный бонус даже днём.",
            RpgClass.STARCALLER, RpgArchetype.NONE, null, 3, 1, 0, 0xFDE047, null),
    STAR_VITALITY("star_vitality", "Звёздная оболочка", "+2 макс. ХП и -8% КД заклинаний за ранг.",
            RpgClass.STARCALLER, RpgArchetype.NONE, null, 2, 2, 0, 0xC084FC, null),
    STAR_FALLING_STAR("star_falling_star", "Заклинание: Падающая звезда", "Открывает призыв метеорного луча в точку взгляда.",
            RpgClass.STARCALLER, RpgArchetype.NONE, "star_mana", 1, 0, 1, 0xFACC15, RpgAbility.STAR_FALLING_STAR),

    // STARCALLER: ARCHETYPES (ОТКРЫТИЕ ЗАКЛИНАНИЙ В ДРЕВЕ)
    TWILIGHT_LEECH("twilight_leech", "Жатва сумерек", "+5% вампиризма и +10% скорости атаки за ранг.",
            RpgClass.STARCALLER, RpgArchetype.TWILIGHT_MIMIC, null, 3, 0, 0, 0x9575CD, null),
    TWILIGHT_STEP("twilight_step", "Заклинание: Шаг сквозь тень", "Телепорт в точку взгляда с сумеречной вспышкой.",
            RpgClass.STARCALLER, RpgArchetype.TWILIGHT_MIMIC, "twilight_leech", 1, 1, 0, 0xA855F7, RpgAbility.TWILIGHT_STEP),
    TWILIGHT_NOVA("twilight_nova", "Заклинание: Гнев Сумерек", "Тёмная мандала, вытягивающая здоровье из врагов вокруг.",
            RpgClass.STARCALLER, RpgArchetype.TWILIGHT_MIMIC, "twilight_step", 1, 2, 0, 0x7E22CE, RpgAbility.TWILIGHT_NOVA),

    HERALD_FOCUS("herald_focus", "Сияние созвездий", "+15% магического урона и +20 маны за ранг.",
            RpgClass.STARCALLER, RpgArchetype.CONSTELLATION_HERALD, null, 3, 0, 0, 0xFFD54F, null),
    HERALD_BIND("herald_bind", "Заклинание: Оковы Созвездия", "Обездвиживает и ослабляет всех врагов вокруг.",
            RpgClass.STARCALLER, RpgArchetype.CONSTELLATION_HERALD, "herald_focus", 1, 1, 0, 0xFACC15, RpgAbility.HERALD_BIND),
    HERALD_STARFALL("herald_starfall", "Заклинание: Звёздный дождь", "Обрушивает серию звёздных лучей на ближайших врагов.",
            RpgClass.STARCALLER, RpgArchetype.CONSTELLATION_HERALD, "herald_bind", 1, 2, 0, 0xFEF08A, RpgAbility.HERALD_STARFALL),

    ECLIPSE_MASTERY("eclipse_mastery", "Гармония затмений", "+15% силы стоек Солнца/Луны и +20 маны за ранг.",
            RpgClass.STARCALLER, RpgArchetype.ECLIPSE_WEAVER, null, 3, 0, 0, 0xFF8A65, null),
    ECLIPSE_FLARE("eclipse_flare", "Заклинание: Солнечная вспышка", "Солнечный взрыв, поджигающий и ослепляющий врагов.",
            RpgClass.STARCALLER, RpgArchetype.ECLIPSE_WEAVER, "eclipse_mastery", 1, 1, 0, 0xFF7043, RpgAbility.ECLIPSE_FLARE),
    ECLIPSE_MOONFIELD("eclipse_moonfield", "Заклинание: Лунное затмение", "Лунный круг, исцеляющий вас и замораживающий врагов.",
            RpgClass.STARCALLER, RpgArchetype.ECLIPSE_WEAVER, "eclipse_mastery", 1, 1, 1, 0x7DD3FC, RpgAbility.ECLIPSE_MOONFIELD);

    private final String id;
    private final String displayName;
    private final String description;
    private final RpgClass parentClass;
    private final RpgArchetype parentArchetype;
    private final String prerequisiteId;
    private final int maxRank;
    private final int col;
    private final int row;
    private final int color;
    private final RpgAbility unlocksAbility;

    SkillNode(String id, String displayName, String description,
              RpgClass parentClass, RpgArchetype parentArchetype, String prerequisiteId,
              int maxRank, int col, int row, int color, RpgAbility unlocksAbility) {
        this.id = id;
        this.displayName = displayName;
        this.description = description;
        this.parentClass = parentClass;
        this.parentArchetype = parentArchetype;
        this.prerequisiteId = prerequisiteId;
        this.maxRank = maxRank;
        this.col = col;
        this.row = row;
        this.color = color;
        this.unlocksAbility = unlocksAbility;
    }

    public String getId() { return id; }
    public Component getDisplayName() { return Component.literal(displayName); }
    public Component getDescription() { return Component.literal(description); }
    public RpgClass getParentClass() { return parentClass; }
    public RpgArchetype getParentArchetype() { return parentArchetype; }
    public String getPrerequisiteId() { return prerequisiteId; }
    public int getMaxRank() { return maxRank; }
    public int getCol() { return col; }
    public int getRow() { return row; }
    public int getColor() { return color; }
    public RpgAbility getUnlocksAbility() { return unlocksAbility; }
    public boolean isArchetypeNode() { return parentArchetype != RpgArchetype.NONE; }

    public static List<SkillNode> getClassTree(RpgClass rpgClass) {
        return Arrays.stream(values())
                .filter(n -> n.parentClass == rpgClass && n.parentArchetype == RpgArchetype.NONE)
                .toList();
    }

    public static List<SkillNode> getArchetypeTree(RpgArchetype archetype) {
        if (archetype == RpgArchetype.NONE) return List.of();
        return Arrays.stream(values())
                .filter(n -> n.parentArchetype == archetype)
                .toList();
    }

    public static SkillNode fromId(String id) {
        if (id == null) return null;
        for (SkillNode node : values()) {
            if (node.id.equalsIgnoreCase(id) || node.name().equalsIgnoreCase(id)) {
                return node;
            }
        }
        return null;
    }
}
