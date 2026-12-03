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

        // 1. Max Health (base player health in Minecraft is 20.0)
        double targetHealth = rpgClass.getBaseMaxHealth();
        if (archetype == RpgArchetype.GIANT) {
            targetHealth += 4.0; // +2 extra hearts permanently for Giant
        } else if (archetype == RpgArchetype.BLADE_MASTER) {
            targetHealth += 2.0; // +1 heart for Blade Master
        }
        double healthDelta = targetHealth - 20.0;
        if (Math.abs(healthDelta) > 0.01) {
            setModifier(player, Attributes.MAX_HEALTH, HEALTH_MOD_ID, healthDelta, AttributeModifier.Operation.ADD_VALUE);
        }

        // 2. Class & Archetype combat stats
        if (rpgClass == RpgClass.WARRIOR) {
            setModifier(player, Attributes.ATTACK_DAMAGE, DAMAGE_MOD_ID, 1.5, AttributeModifier.Operation.ADD_VALUE);
        } else if (rpgClass == RpgClass.BARBARIAN) {
            setModifier(player, Attributes.ATTACK_DAMAGE, DAMAGE_MOD_ID, 1.0, AttributeModifier.Operation.ADD_VALUE);
            setModifier(player, Attributes.ARMOR, ARMOR_MOD_ID, 2.0, AttributeModifier.Operation.ADD_VALUE);
        }

        if (archetype == RpgArchetype.SAMURAI) {
            setModifier(player, Attributes.ATTACK_SPEED, ATTACK_SPEED_MOD_ID, 0.20, AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
        } else if (archetype == RpgArchetype.BLADE_MASTER) {
            setModifier(player, Attributes.ARMOR, ARMOR_MOD_ID, 4.0, AttributeModifier.Operation.ADD_VALUE);
        }

        // 3. Giant Rage physical scaling (native Minecraft 1.21.1 Attributes.SCALE!)
        if (archetype == RpgArchetype.GIANT && data.isRaging()) {
            setModifier(player, Attributes.SCALE, SCALE_MOD_ID, 0.35, AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
            setModifier(player, Attributes.ENTITY_INTERACTION_RANGE, REACH_MOD_ID, 1.25, AttributeModifier.Operation.ADD_VALUE);
            setModifier(player, Attributes.ATTACK_KNOCKBACK, KNOCKBACK_MOD_ID, 1.5, AttributeModifier.Operation.ADD_VALUE);
        }

        clampHealth(player);
    }

    public static void clearAllModifiers(Player player) {
        removeModifier(player, Attributes.MAX_HEALTH, HEALTH_MOD_ID);
        removeModifier(player, Attributes.ATTACK_DAMAGE, DAMAGE_MOD_ID);
        removeModifier(player, Attributes.ATTACK_SPEED, ATTACK_SPEED_MOD_ID);
        removeModifier(player, Attributes.ARMOR, ARMOR_MOD_ID);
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
