package com.astralclasses.logic;

import com.astralclasses.AstralClassesMod;
import com.astralclasses.data.ModAttachments;
import com.astralclasses.data.PlayerClassData;
import com.astralclasses.data.RpgArchetype;
import com.astralclasses.data.RpgClass;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;

public class ClassAttributeManager {
    private static final ResourceLocation HEALTH_MOD_ID = id("class_max_health");
    private static final ResourceLocation DAMAGE_MOD_ID = id("class_attack_damage");
    private static final ResourceLocation ATTACK_SPEED_MOD_ID = id("class_attack_speed");
    private static final ResourceLocation ARMOR_MOD_ID = id("class_armor");
    private static final ResourceLocation KB_RESIST_MOD_ID = id("class_kb_resist");
    private static final ResourceLocation SCALE_MOD_ID = id("giant_rage_scale");
    private static final ResourceLocation REACH_MOD_ID = id("giant_rage_reach");
    private static final ResourceLocation KNOCKBACK_MOD_ID = id("giant_rage_knockback");

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(AstralClassesMod.MOD_ID, path);
    }

    public static void applyAttributes(Player player) {
        PlayerClassData data = player.getData(ModAttachments.PLAYER_CLASS_DATA);
        RpgClass rpgClass = data.getRpgClass();
        RpgArchetype archetype = data.getArchetype();

        clearAllModifiers(player);

        if (rpgClass == RpgClass.NONE) {
            clampHealth(player);
            return;
        }

        // 1. Максимальное здоровье (база + архетип + древо навыков)
        double targetHealth = rpgClass.getBaseMaxHealth();
        if (archetype == RpgArchetype.GIANT) targetHealth += 4.0;
        else if (archetype == RpgArchetype.BLADE_MASTER) targetHealth += 2.0;

        targetHealth += data.getSkillRank("war_vitality") * 2.0;
        targetHealth += data.getSkillRank("blade_armor") * 2.0;
        targetHealth += data.getSkillRank("barb_tank") * 3.0;
        targetHealth += data.getSkillRank("giant_colossus") * 4.0;
        targetHealth += data.getSkillRank("shaman_ward") * 2.0;
        targetHealth += data.getSkillRank("warden_aegis") * 2.0;
        targetHealth += data.getSkillRank("star_vitality") * 2.0;

        double healthDelta = targetHealth - 20.0;
        if (Math.abs(healthDelta) > 0.01) {
            setModifier(player, Attributes.MAX_HEALTH, HEALTH_MOD_ID, healthDelta, AttributeModifier.Operation.ADD_VALUE);
        }

        // 2. Урон ближнего боя
        double bonusDamage = 0.0;
        if (rpgClass == RpgClass.WARRIOR) bonusDamage += 1.5;
        else if (rpgClass == RpgClass.BARBARIAN) bonusDamage += 1.0;

        bonusDamage += data.getSkillRank("samurai_focus") * 1.5;
        bonusDamage += data.getSkillRank("barb_might") * 1.2;
        bonusDamage += data.getSkillRank("giant_might") * 2.0;
        bonusDamage += data.getSkillRank("storm_speed") * 1.5;

        if (bonusDamage > 0.01) {
            setModifier(player, Attributes.ATTACK_DAMAGE, DAMAGE_MOD_ID, bonusDamage, AttributeModifier.Operation.ADD_VALUE);
        }

        // 3. Скорость атаки
        double attackSpeedMult = 0.0;
        if (archetype == RpgArchetype.SAMURAI) attackSpeedMult += 0.20;
        attackSpeedMult += data.getSkillRank("samurai_speed") * 0.10;
        attackSpeedMult += data.getSkillRank("storm_speed") * 0.10;
        attackSpeedMult += data.getSkillRank("twilight_leech") * 0.10;

        if (attackSpeedMult > 0.01) {
            setModifier(player, Attributes.ATTACK_SPEED, ATTACK_SPEED_MOD_ID, attackSpeedMult, AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
        }

        // 4. Броня и сопротивление отбрасыванию
        double bonusArmor = 0.0;
        if (rpgClass == RpgClass.BARBARIAN) bonusArmor += 2.0;
        if (archetype == RpgArchetype.BLADE_MASTER) bonusArmor += 4.0;

        bonusArmor += data.getSkillRank("war_vitality") * 1.0;
        bonusArmor += data.getSkillRank("blade_armor") * 2.0;
        bonusArmor += data.getSkillRank("barb_tank") * 1.0;
        bonusArmor += data.getSkillRank("giant_colossus") * 1.5;
        bonusArmor += data.getSkillRank("shaman_ward") * 2.0;
        bonusArmor += data.getSkillRank("warden_armor") * 2.0;

        if (bonusArmor > 0.01) {
            setModifier(player, Attributes.ARMOR, ARMOR_MOD_ID, bonusArmor, AttributeModifier.Operation.ADD_VALUE);
        }

        int colossusRank = data.getSkillRank("giant_colossus");
        if (colossusRank > 0) {
            setModifier(player, Attributes.KNOCKBACK_RESISTANCE, KB_RESIST_MOD_ID,
                    Math.min(0.9, colossusRank * 0.25), AttributeModifier.Operation.ADD_VALUE);
        }

        // 5. Гигантизм Великана в Ярости (1.35x -> 1.49x -> 1.63x -> 1.77x)
        if (archetype == RpgArchetype.GIANT && data.isRaging()) {
            int giantRank = data.getSkillRank("giant_size");
            int mightRank = data.getSkillRank("giant_might");
            setModifier(player, Attributes.SCALE, SCALE_MOD_ID,
                    0.35 + giantRank * 0.14, AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
            setModifier(player, Attributes.ENTITY_INTERACTION_RANGE, REACH_MOD_ID,
                    1.25 + giantRank * 0.45, AttributeModifier.Operation.ADD_VALUE);
            setModifier(player, Attributes.ATTACK_KNOCKBACK, KNOCKBACK_MOD_ID,
                    1.5 + giantRank * 0.4 + mightRank * 0.5, AttributeModifier.Operation.ADD_VALUE);
        }

        clampHealth(player);
    }

    public static void clearAllModifiers(Player player) {
        removeModifier(player, Attributes.MAX_HEALTH, HEALTH_MOD_ID);
        removeModifier(player, Attributes.ATTACK_DAMAGE, DAMAGE_MOD_ID);
        removeModifier(player, Attributes.ATTACK_SPEED, ATTACK_SPEED_MOD_ID);
        removeModifier(player, Attributes.ARMOR, ARMOR_MOD_ID);
        removeModifier(player, Attributes.KNOCKBACK_RESISTANCE, KB_RESIST_MOD_ID);
        removeModifier(player, Attributes.SCALE, SCALE_MOD_ID);
        removeModifier(player, Attributes.ENTITY_INTERACTION_RANGE, REACH_MOD_ID);
        removeModifier(player, Attributes.ATTACK_KNOCKBACK, KNOCKBACK_MOD_ID);
    }

    private static void setModifier(Player player, Holder<Attribute> attribute, ResourceLocation id, double amount, AttributeModifier.Operation op) {
        AttributeInstance instance = player.getAttribute(attribute);
        if (instance != null) {
            instance.addOrReplacePermanentModifier(new AttributeModifier(id, amount, op));
        }
    }

    private static void removeModifier(Player player, Holder<Attribute> attribute, ResourceLocation id) {
        AttributeInstance instance = player.getAttribute(attribute);
        if (instance != null) {
            instance.removeModifier(id);
        }
    }

    private static void clampHealth(Player player) {
        if (player.getHealth() > player.getMaxHealth()) {
            player.setHealth(player.getMaxHealth());
        }
    }
}
