package com.astralclasses.logic;

import com.astralclasses.data.ModAttachments;
import com.astralclasses.data.PlayerClassData;
import com.astralclasses.data.RpgAbility;
import com.astralclasses.data.RpgArchetype;
import com.astralclasses.network.ModNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.List;

public class ClassAbilityHandler {

    public static void triggerAbility(ServerPlayer player) {
        PlayerClassData data = player.getData(ModAttachments.PLAYER_CLASS_DATA);
        if (!data.hasClass()) {
            return;
        }
        RpgAbility ability = data.getSelectedAbility();
        if (ability == null) {
            return;
        }
        triggerSpecificAbility(player, ability);
    }

    public static void triggerSpecificAbility(ServerPlayer player, RpgAbility ability) {
        PlayerClassData data = player.getData(ModAttachments.PLAYER_CLASS_DATA);
        if (!data.hasClass() || ability == null) {
            return;
        }
        if (!data.getUnlockedAbilities().contains(ability)) {
            return;
        }

        if (data.getAbilityCooldownTicks() > 0) {
            int sec = (int) Math.ceil(data.getAbilityCooldownTicks() / 20.0);
            player.displayClientMessage(
                    Component.translatable("msg.astralclasses.cooldown", sec).withStyle(ChatFormatting.RED),
                    true
            );
            return;
        }

        float manaCost = ability.getManaCost();
        if (manaCost > 0) {
            float efficiency = Math.max(0.6f, 1.0f - data.getSkillRank("meta_eff") * 0.10f);
            manaCost *= efficiency;
            if (!data.consumeMana(manaCost)) {
                player.displayClientMessage(
                        Component.translatable("msg.astralclasses.no_mana", (int) Math.ceil(manaCost))
                                .withStyle(ChatFormatting.BLUE),
                        true
                );
                return;
            }
        }

        float magicMult = data.getMagicPowerMultiplier();
        float radiusMult = 1.0f + data.getSkillRank("meta_amp") * 0.15f;

        switch (ability) {
            // --- WARRIOR ---
            case WARRIOR_SURGE -> activateWarriorSurge(player);
            case SAMURAI_SPIRIT -> activateSamuraiSpirit(player);
            case SAMURAI_IAIDO -> activateSamuraiIaido(player, data);
            case MYSTIC_SIGHT -> activateMysticSight(player, data);
            case MYSTIC_VOLLEY -> activateMysticVolley(player, data);
            case BLADE_STANCE -> activateBladeStance(player);
            case BLADE_WHIRLWIND -> activateBladeWhirlwind(player, data);

            // --- BARBARIAN ---
            case BARBARIAN_RAGE -> activateBarbarianRage(player, data);
            case GIANT_SLAM_HILL -> activateGiantSlamHill(player, data);
            case GIANT_SLAM_STORM -> activateGiantSlamStorm(player, data);
            case GIANT_SLAM_FIRE -> activateGiantSlamFire(player, data);
            case GIANT_SLAM_FROST -> activateGiantSlamFrost(player, data);
            case STORM_LEAP -> activateStormLeap(player, data);
            case RUNIC_TOTEM -> activateRunicTotem(player, data);
            case RUNIC_BURST -> activateRunicBurst(player, data, magicMult);

            // --- WIZARD ---
            case WIZARD_PULSE -> activateWizardPulse(player, magicMult, radiusMult);
            case ARCHIVIST_RESONANCE -> activateArchivistResonance(player, data, magicMult, radiusMult);
            case METAMAGE_SUPERNOVA -> activateMetamageSupernova(player, magicMult, radiusMult);
            case BARRIER_DOME -> activateBarrierDome(player, data, magicMult, radiusMult);

            // --- STARCALLER ---
            case STARCALLER_CALL -> activateStarcallerCall(player, data, magicMult);
            case STAR_FALLING_STAR -> activateFallingStar(player, data, magicMult);
            case TWILIGHT_VEIL -> activateTwilightVeil(player);
            case TWILIGHT_STEP -> activateTwilightStep(player, data, magicMult);
            case TWILIGHT_NOVA -> activateTwilightNova(player, data, magicMult);
            case HERALD_BIND -> activateHeraldBind(player, data, magicMult);
            case HERALD_STARFALL -> activateHeraldStarfall(player, data, magicMult);
            case ECLIPSE_STANCE -> activateEclipseStance(player, data);
            case ECLIPSE_FLARE -> activateEclipseFlare(player, data, magicMult);
            case ECLIPSE_MOONFIELD -> activateEclipseMoonfield(player, data, magicMult);
        }

        int finalCd = Math.max(20, Math.round(ability.getCooldownTicks() * data.getCooldownMultiplier()));
        data.setAbilityCooldownTicks(finalCd);
        player.setData(ModAttachments.PLAYER_CLASS_DATA, data);
        ModNetworking.syncToPlayer(player, false);
    }

    // ==================== WARRIOR ====================

    private static void activateWarriorSurge(ServerPlayer player) {
        player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 140, 0));
        player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 140, 1));
        ModNetworking.spawnVfx(player, VfxType.WIND_VORTEX, player.position(), player.position(),
                0xE05A47, 0xFFD166, 2.8f, 26);
        playSoundAndNotify(player, SoundEvents.PLAYER_ATTACK_CRIT, "Боевой натиск");
    }

    private static void activateSamuraiSpirit(ServerPlayer player) {
        player.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 180, 2));
        player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 140, 1));
        player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 140, 1));
        ModNetworking.spawnVfx(player, VfxType.ARCANE_MANDALA, player.position(), player.position(),
                0xFF4757, 0xFFE66D, 3.0f, 30);
        ModNetworking.spawnVfx(player, VfxType.SLASH_ARC, player.position().add(0, 1.1, 0),
                player.position().add(player.getLookAngle().scale(4.0)), 0xFF3355, 0xFFFFFF, 3.4f, 16);
        playSoundAndNotify(player, SoundEvents.PLAYER_ATTACK_SWEEP, "Боевой дух");
    }

    private static void activateSamuraiIaido(ServerPlayer player, PlayerClassData data) {
        ServerLevel level = player.serverLevel();
        Vec3 start = player.position().add(0, 1.0, 0);
        Vec3 look = player.getLookAngle().multiply(1.0, 0.25, 1.0).normalize();
        player.setDeltaMovement(look.scale(1.85).add(0, 0.22, 0));
        player.hurtMarked = true;

        float dmg = 9.0f + data.getSkillRank("samurai_focus") * 2.5f + data.getSkillRank("war_blade") * 1.5f;
        Vec3 end = start.add(look.scale(7.2));

        ModNetworking.spawnVfx(player, VfxType.ENERGY_STREAM, start, end, 0xFF2E63, 0xFFFFFF, 1.4f, 18);
        ModNetworking.spawnVfx(player, VfxType.SLASH_ARC, start.add(look.scale(2.2)), end, 0xFF3355, 0xFFE6E6, 4.2f, 16);

        AABB pathBox = new AABB(start, end).inflate(2.2);
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, pathBox,
                e -> e != player && e.isAlive() && e instanceof Enemy)) {
            target.hurt(player.damageSources().playerAttack(player), dmg);
            level.sendParticles(ParticleTypes.SWEEP_ATTACK, target.getX(), target.getY() + 1.0, target.getZ(), 2, 0.2, 0.2, 0.2, 0);
        }
        playSoundAndNotify(player, SoundEvents.PLAYER_ATTACK_SWEEP, "Рассекающий рывок");
    }

    private static void activateMysticSight(ServerPlayer player, PlayerClassData data) {
        player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 160, 1));
        ModNetworking.spawnVfx(player, VfxType.ARCANE_MANDALA, player.position(), player.position(),
                0x38BDF8, 0xE0F2FE, 3.8f, 34);
        for (LivingEntity target : getNearbyHostiles(player, 18.0)) {
            target.addEffect(new MobEffectInstance(MobEffects.GLOWING, 240, 0));
            target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 120, 1 + data.getSkillRank("archer_pierce") / 2));
            ModNetworking.spawnVfx(player, VfxType.ENERGY_STREAM, player.position().add(0, 1.4, 0),
                    target.position().add(0, 1.0, 0), 0x38BDF8, 0xFFFFFF, 0.7f, 16);
        }
        playSoundAndNotify(player, SoundEvents.AMETHYST_BLOCK_CHIME, "Мистический прицел");
    }

    private static void activateMysticVolley(ServerPlayer player, PlayerClassData data) {
        ServerLevel level = player.serverLevel();
        float[] offsets = {-14f, -7f, 0f, 7f, 14f};
        double baseDmg = 5.0 + data.getSkillRank("archer_pierce") * 1.2 + data.getSkillRank("war_bow") * 0.8;
        for (float yawOffset : offsets) {
            Arrow arrow = new Arrow(level, player, new ItemStack(Items.ARROW), null);
            arrow.setBaseDamage(baseDmg);
            arrow.setCritArrow(true);
            arrow.pickup = AbstractArrow.Pickup.CREATIVE_ONLY;
            arrow.shootFromRotation(player, player.getXRot(), player.getYRot() + yawOffset, 0.0f, 3.0f, 0.4f);
            level.addFreshEntity(arrow);
        }
        ModNetworking.spawnVfx(player, VfxType.SLASH_ARC, player.getEyePosition(),
                player.getEyePosition().add(player.getLookAngle().scale(4.0)), 0x38BDF8, 0xFFFFFF, 2.6f, 14);
        playSoundAndNotify(player, SoundEvents.ARROW_SHOOT, "Мистический залп");
    }

    private static void activateBladeStance(ServerPlayer player) {
        player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 160, 1));
        player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 160, 1));
        ModNetworking.spawnVfx(player, VfxType.ENERGY_DOME, player.position(), player.position(),
                0xE2B857, 0xFFF3B0, 2.4f, 30);
        playSoundAndNotify(player, SoundEvents.SHIELD_BLOCK, "Стойка дуэлянта");
    }

    private static void activateBladeWhirlwind(ServerPlayer player, PlayerClassData data) {
        double radius = 5.0;
        float dmg = 9.5f + data.getSkillRank("war_blade") * 1.5f;
        Vec3 c = player.position().add(0, 1.0, 0);
        ModNetworking.spawnVfx(player, VfxType.SLASH_ARC, c, c.add(player.getLookAngle().scale(3.0)),
                0xF59E0B, 0xFEF08A, (float) radius, 18);
        ModNetworking.spawnVfx(player, VfxType.SLASH_ARC, c.add(0, 0.2, 0), c.subtract(player.getLookAngle().scale(3.0)),
                0xFBBF24, 0xFFFFFF, (float) radius, 18);
        ModNetworking.spawnVfx(player, VfxType.WIND_VORTEX, player.position(), player.position(),
                0xFDE047, 0xE2E8F0, (float) radius, 26);

        for (LivingEntity target : getNearbyHostiles(player, radius)) {
            target.hurt(player.damageSources().playerAttack(player), dmg);
            pushAway(player, target, 1.2, 0.35);
        }
        playSoundAndNotify(player, SoundEvents.PLAYER_ATTACK_SWEEP, "Вихрь клинков");
    }

    // ==================== BARBARIAN ====================

    private static void activateBarbarianRage(ServerPlayer player, PlayerClassData data) {
        ServerLevel level = player.serverLevel();
        int bonusTicks = data.getSkillRank("barb_rage_dur") * 60;
        int duration = (data.getArchetype() == RpgArchetype.GIANT ? 240 : 200) + bonusTicks;
        data.setRageTicks(duration);

        int resAmp = (data.getArchetype() == RpgArchetype.GIANT) ? 1 : 0;
        int strAmp = (data.getArchetype() == RpgArchetype.GIANT) ? 1 : 0;
        player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, duration, resAmp));
        player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, duration, strAmp));
        ClassAttributeManager.applyAttributes(player);

        if (data.getArchetype() == RpgArchetype.GIANT) {
            ModNetworking.spawnVfx(player, VfxType.EARTH_SLAM, player.position(), player.position(),
                    0xEA580C, 0xFDBA74, 6.0f, 28);
            for (LivingEntity target : getNearbyHostiles(player, 5.5)) {
                target.hurt(player.damageSources().playerAttack(player), 5.0f + data.getSkillRank("giant_might") * 1.5f);
                pushAway(player, target, 1.4, 0.45);
            }
            playSoundAndNotify(player, SoundEvents.IRON_GOLEM_REPAIR, "Гнев Великана");
        } else if (data.getArchetype() == RpgArchetype.STORMCALLER) {
            player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, duration, 0));
            ModNetworking.spawnVfx(player, VfxType.LIGHTNING_STORM_RING, player.position(), player.position(),
                    0x38BDF8, 0xFFFFFF, 7.5f, 26);
            int struck = 0;
            for (LivingEntity target : getNearbyHostiles(player, 9.5)) {
                if (struck >= 4) break;
                ModNetworking.spawnVfx(player, VfxType.LIGHTNING_BOLT,
                        target.position().add(0, 14.0, 0), target.position().add(0, 0.5, 0),
                        0x38BDF8, 0xFFFFFF, 1.8f, 18);
                summonLightning(level, player, target.position());
                struck++;
            }
            playSoundAndNotify(player, SoundEvents.LIGHTNING_BOLT_THUNDER, "Грозовая Ярость");
        } else {
            ModNetworking.spawnVfx(player, VfxType.FLAME_NOVA, player.position(), player.position(),
                    0xDC2626, 0xF97316, 4.2f, 24);
            playSoundAndNotify(player, SoundEvents.RAVAGER_ROAR, "Ярость");
        }
    }

    private static void activateGiantSlamHill(ServerPlayer player, PlayerClassData data) {
        double radius = 6.8 + data.getSkillRank("giant_size") * 1.0;
        float dmg = 9.0f + data.getSkillRank("giant_might") * 2.5f + (data.isRaging() ? 3.5f : 0f);

        ModNetworking.spawnVfx(player, VfxType.EARTH_SLAM, player.position(), player.position(),
                0xC98A4B, 0xFDE047, (float) radius, 44);

        for (LivingEntity target : getNearbyHostiles(player, radius)) {
            target.hurt(player.damageSources().playerAttack(player), dmg);
            target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 100, 3));
            target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 100, 1));
            pushAway(player, target, 1.35, 0.80);
        }
        playSoundAndNotify(player, SoundEvents.RAVAGER_ROAR, "Удар Холмового Великана");
    }

    private static void activateGiantSlamStorm(ServerPlayer player, PlayerClassData data) {
        ServerLevel level = player.serverLevel();
        double radius = 7.8 + data.getSkillRank("giant_size") * 1.0;
        float dmg = 8.5f + data.getSkillRank("giant_might") * 2.0f + (data.isRaging() ? 3.0f : 0f);

        // Процедурная грозовая буря с 7 ветвящимися дугами молний + удары с неба по врагам!
        ModNetworking.spawnVfx(player, VfxType.LIGHTNING_STORM_RING, player.position(), player.position(),
                0x38BDF8, 0xE0F2FE, (float) radius, 30);

        int struck = 0;
        for (LivingEntity target : getNearbyHostiles(player, radius)) {
            target.hurt(player.damageSources().magic(), dmg);
            pushAway(player, target, 1.0, 0.4);
            ModNetworking.spawnVfx(player, VfxType.LIGHTNING_BOLT,
                    player.position().add(0, 1.4, 0), target.position().add(0, 1.0, 0),
                    0x60A5FA, 0xFFFFFF, 1.5f, 18);
            if (struck < 5) {
                ModNetworking.spawnVfx(player, VfxType.LIGHTNING_BOLT,
                        target.position().add(0, 15.0, 0), target.position().add(0, 0.4, 0),
                        0x38BDF8, 0xFFFFFF, 2.0f, 20);
                summonLightning(level, player, target.position());
                struck++;
            }
        }
        playSoundAndNotify(player, SoundEvents.LIGHTNING_BOLT_THUNDER, "Удар Грозового Великана");
    }

    private static void activateGiantSlamFire(ServerPlayer player, PlayerClassData data) {
        double radius = 7.2 + data.getSkillRank("giant_size") * 1.0;
        float dmg = 10.0f + data.getSkillRank("giant_might") * 2.5f + (data.isRaging() ? 3.0f : 0f);

        ModNetworking.spawnVfx(player, VfxType.FLAME_NOVA, player.position(), player.position(),
                0xFF5722, 0xFDE047, (float) radius, 44);

        for (LivingEntity target : getNearbyHostiles(player, radius)) {
            target.hurt(player.damageSources().onFire(), dmg);
            target.igniteForSeconds(6.0f);
            pushAway(player, target, 1.1, 0.45);
        }
        playSoundAndNotify(player, SoundEvents.FIRECHARGE_USE, "Удар Огненного Великана");
    }

    private static void activateGiantSlamFrost(ServerPlayer player, PlayerClassData data) {
        double radius = 7.8 + data.getSkillRank("giant_size") * 1.0;
        float dmg = 8.5f + data.getSkillRank("giant_might") * 2.0f + (data.isRaging() ? 3.0f : 0f);
        int freezeTicks = 90 + data.getSkillRank("giant_size") * 15; // 4.5 - 6.75 сек в 3D ледяной глыбе!

        // 3D ледяные шипы, вырывающиеся из земли + ледяная мандала
        ModNetworking.spawnVfx(player, VfxType.FROST_NOVA, player.position(), player.position(),
                0x67E8F9, 0xECFEFF, (float) radius, 44);

        for (LivingEntity target : getNearbyHostiles(player, radius)) {
            target.hurt(player.damageSources().freeze(), dmg);
            // НАСТОЯЩАЯ ЗАМОРОЗКА В 3D ЛЕДЯНОМ КРИСТАЛЛЕ!
            IceFreezeManager.freezeEntity(target, freezeTicks);
        }
        playSoundAndNotify(player, SoundEvents.PLAYER_HURT_FREEZE, "Удар Морозного Великана");
    }

    private static void activateStormLeap(ServerPlayer player, PlayerClassData data) {
        ServerLevel level = player.serverLevel();
        Vec3 start = player.position().add(0, 1.0, 0);
        Vec3 look = player.getLookAngle().multiply(1.0, 0.3, 1.0).normalize();
        player.setDeltaMovement(look.scale(1.65).add(0, 0.55, 0));
        player.hurtMarked = true;

        Vec3 targetArea = start.add(look.scale(6.0));
        ModNetworking.spawnVfx(player, VfxType.LIGHTNING_BOLT, start, targetArea,
                0x38BDF8, 0xFFFFFF, 2.0f, 20);
        ModNetworking.spawnVfx(player, VfxType.LIGHTNING_STORM_RING, targetArea.subtract(0, 0.8, 0), targetArea,
                0x60A5FA, 0xE0F2FE, 5.2f, 24);

        float dmg = 8.5f + data.getSkillRank("storm_speed") * 2.0f;
        AABB box = new AABB(start, targetArea).inflate(3.0);
        int struck = 0;
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, box,
                e -> e != player && e.isAlive() && e instanceof Enemy)) {
            target.hurt(player.damageSources().magic(), dmg);
            if (struck < 2) {
                summonLightning(level, player, target.position());
                struck++;
            }
        }
        playSoundAndNotify(player, SoundEvents.LIGHTNING_BOLT_IMPACT, "Громовой рывок");
    }

    private static void activateRunicTotem(ServerPlayer player, PlayerClassData data) {
        int ward = data.getSkillRank("shaman_ward");
        player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 180 + ward * 40, 1));
        player.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 260, 1 + ward / 2));
        player.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 300, 0));

        ModNetworking.spawnVfx(player, VfxType.ARCANE_MANDALA, player.position(), player.position(),
                0x4ADE80, 0xDCFCE7, 4.2f, 44);
        playSoundAndNotify(player, SoundEvents.BEACON_ACTIVATE, "Рунный тотем");
    }

    private static void activateRunicBurst(ServerPlayer player, PlayerClassData data, float magicMult) {
        double radius = 6.2;
        float dmg = (9.5f + data.getSkillRank("shaman_mana") * 1.5f) * magicMult;
        player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 140, 1));

        ModNetworking.spawnVfx(player, VfxType.CELESTIAL_BEAM, player.position(), player.position(),
                0x34D399, 0xECFDF5, (float) radius * 0.75f, 34);

        for (LivingEntity target : getNearbyHostiles(player, radius)) {
            target.hurt(player.damageSources().magic(), dmg);
            target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 100, 0));
            pushAway(player, target, 1.1, 0.35);
        }
        playSoundAndNotify(player, SoundEvents.BEACON_POWER_SELECT, "Рунный взрыв");
    }

    // ==================== WIZARD (ПОТОКОВАЯ ШЕЙДЕРНАЯ 3D-МАГИЯ) ====================

    private static void activateWizardPulse(ServerPlayer player, float magicMult, float radiusMult) {
        double radius = 6.4 * radiusMult;
        float dmg = 7.5f * magicMult;

        ModNetworking.spawnVfx(player, VfxType.ARCANE_MANDALA, player.position(), player.position(),
                0x3B82F6, 0xC4B5FD, (float) radius * 0.8f, 34);

        for (LivingEntity target : getNearbyHostiles(player, radius)) {
            target.hurt(player.damageSources().magic(), dmg);
            pushAway(player, target, 1.3, 0.4);
            ModNetworking.spawnVfx(player, VfxType.ENERGY_STREAM,
                    player.position().add(0, 1.3, 0), target.position().add(0, 1.0, 0),
                    0x60A5FA, 0xFFFFFF, 1.1f, 18);
        }
        playSoundAndNotify(player, SoundEvents.EVOKER_CAST_SPELL, "Арканный всплеск");
    }

    private static void activateArchivistResonance(ServerPlayer player, PlayerClassData data, float magicMult, float radiusMult) {
        data.addMana(data.getMaxMana() * 0.50f);
        player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 160, 0));
        player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 300, 0));

        double radius = 7.8 * radiusMult;
        float dmg = 9.0f * magicMult;

        ModNetworking.spawnVfx(player, VfxType.ARCANE_MANDALA, player.position(), player.position(),
                0x6366F1, 0xA5B4FC, (float) radius * 0.85f, 44);
        ModNetworking.spawnVfx(player, VfxType.CELESTIAL_BEAM, player.position(), player.position(),
                0x818CF8, 0xE0E7FF, 3.6f, 30);

        for (LivingEntity target : getNearbyHostiles(player, radius)) {
            target.hurt(player.damageSources().magic(), dmg);
            target.addEffect(new MobEffectInstance(MobEffects.GLOWING, 160, 0));
            ModNetworking.spawnVfx(player, VfxType.ENERGY_STREAM,
                    player.position().add(0, 1.8, 0), target.position().add(0, 1.0, 0),
                    0x818CF8, 0xFFFFFF, 1.2f, 20);
        }
        playSoundAndNotify(player, SoundEvents.ENCHANTMENT_TABLE_USE, "Арканный резонанс");
    }

    private static void activateMetamageSupernova(ServerPlayer player, float magicMult, float radiusMult) {
        double radius = 9.2 * radiusMult;
        float dmg = 14.0f * magicMult;

        ModNetworking.spawnVfx(player, VfxType.ENERGY_DOME, player.position(), player.position(),
                0xEC4899, 0xFDE047, (float) radius * 0.6f, 34);
        ModNetworking.spawnVfx(player, VfxType.ARCANE_MANDALA, player.position(), player.position(),
                0xF472B6, 0xFDE047, (float) radius * 0.85f, 40);

        for (LivingEntity target : getNearbyHostiles(player, radius)) {
            target.hurt(player.damageSources().magic(), dmg);
            pushAway(player, target, 1.65, 0.55);
            ModNetworking.spawnVfx(player, VfxType.LIGHTNING_BOLT,
                    player.position().add(0, 1.3, 0), target.position().add(0, 1.0, 0),
                    0xF472B6, 0xFFF0F6, 1.6f, 20);
        }
        playSoundAndNotify(player, SoundEvents.WARDEN_SONIC_BOOM, "Сверхновая Формула");
    }

    private static void activateBarrierDome(ServerPlayer player, PlayerClassData data, float magicMult, float radiusMult) {
        int aegis = data.getSkillRank("warden_aegis");
        player.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 320, 3 + aegis / 2));
        player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 140, 1));

        double radius = 5.6 * radiusMult;
        // Настоящая 3D сфера с эффектом Френеля!
        ModNetworking.spawnVfx(player, VfxType.ENERGY_DOME, player.position(), player.position(),
                0x22D3EE, 0xCFFAFE, 3.2f, 48);

        for (LivingEntity target : getNearbyHostiles(player, radius)) {
            target.hurt(player.damageSources().magic(), 5.5f * magicMult);
            pushAway(player, target, 1.8, 0.5);
        }
        playSoundAndNotify(player, SoundEvents.BEACON_POWER_SELECT, "Зеркальный купол");
    }

    // ==================== STARCALLER (ДУХИ И ЗВЁЗДЫ) ====================

    private static void activateStarcallerCall(ServerPlayer player, PlayerClassData data, float magicMult) {
        boolean night = isNightUnderSky(player);
        float nightMult = night ? (1.35f + data.getSkillRank("star_sky") * 0.10f) : (1.0f + data.getSkillRank("star_sky") * 0.05f);
        float dmg = 6.5f * magicMult * nightMult;

        ModNetworking.spawnVfx(player, VfxType.ARCANE_MANDALA, player.position(), player.position(),
                0xA855F7, 0xFDE047, 3.6f, 34);
        for (LivingEntity target : getNearbyHostiles(player, 12.0)) {
            target.hurt(player.damageSources().magic(), dmg);
            target.addEffect(new MobEffectInstance(MobEffects.GLOWING, 180, 0));
            ModNetworking.spawnVfx(player, VfxType.ENERGY_STREAM,
                    player.position().add(0, 1.6, 0), target.position().add(0, 1.0, 0),
                    0xC084FC, 0xFEF08A, 1.0f, 18);
        }
        playSoundAndNotify(player, SoundEvents.AMETHYST_BLOCK_CHIME, "Звёздный зов");
    }

    private static void activateFallingStar(ServerPlayer player, PlayerClassData data, float magicMult) {
        ServerLevel level = player.serverLevel();
        Vec3 impact = raycastPoint(player, 24.0);
        boolean night = isNightUnderSky(player);
        float dmg = (night ? 14.0f : 10.5f) * magicMult * (1.0f + data.getSkillRank("star_sky") * 0.08f);

        ModNetworking.spawnVfx(player, VfxType.CELESTIAL_BEAM, impact, impact,
                0xFACC15, 0xFFFFFF, 4.8f, 38);

        AABB box = new AABB(impact.x - 4.5, impact.y - 2.5, impact.z - 4.5, impact.x + 4.5, impact.y + 4.5, impact.z + 4.5);
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, box,
                e -> e != player && e.isAlive() && e instanceof Enemy)) {
            target.hurt(player.damageSources().magic(), dmg);
            target.addEffect(new MobEffectInstance(MobEffects.GLOWING, 160, 0));
            Vec3 push = target.position().subtract(impact).normalize().scale(1.1);
            target.push(push.x, 0.45, push.z);
        }
        playSoundAndNotify(player, SoundEvents.AMETHYST_CLUSTER_BREAK, "Падающая звезда");
    }

    private static void activateTwilightVeil(ServerPlayer player) {
        player.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 180, 0));
        player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 180, 1));
        player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 340, 0));

        ModNetworking.spawnVfx(player, VfxType.ARCANE_MANDALA, player.position(), player.position(),
                0x6D28D9, 0xC084FC, 3.0f, 30);
        playSoundAndNotify(player, SoundEvents.ENDERMAN_TELEPORT, "Слияние с сумерками");
    }

    private static void activateTwilightStep(ServerPlayer player, PlayerClassData data, float magicMult) {
        Vec3 from = player.position().add(0, 1.0, 0);
        Vec3 dest = raycastPoint(player, 16.0);

        player.teleportTo(dest.x, dest.y + 0.2, dest.z);
        player.fallDistance = 0.0f;
        player.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 60, 0));

        ModNetworking.spawnVfx(player, VfxType.ENERGY_STREAM, from, dest.add(0, 1.0, 0),
                0x7E22CE, 0xE9D5FF, 1.5f, 20);
        ModNetworking.spawnVfx(player, VfxType.ARCANE_MANDALA, dest, dest,
                0x9333EA, 0xD8B4FE, 4.0f, 26);

        float dmg = 9.0f * magicMult;
        for (LivingEntity target : getNearbyHostiles(player, 4.2)) {
            target.hurt(player.damageSources().magic(), dmg);
            target.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 60, 0));
            player.heal(1.5f + data.getSkillRank("twilight_leech") * 0.5f);
        }
        playSoundAndNotify(player, SoundEvents.ENDERMAN_TELEPORT, "Шаг сквозь тень");
    }

    private static void activateTwilightNova(ServerPlayer player, PlayerClassData data, float magicMult) {
        double radius = 7.5;
        float dmg = 11.5f * magicMult;

        ModNetworking.spawnVfx(player, VfxType.ARCANE_MANDALA, player.position(), player.position(),
                0x581C87, 0xC084FC, (float) radius * 0.85f, 40);

        float totalHeal = 0f;
        for (LivingEntity target : getNearbyHostiles(player, radius)) {
            target.hurt(player.damageSources().magic(), dmg);
            target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 120, 1));
            ModNetworking.spawnVfx(player, VfxType.ENERGY_STREAM,
                    target.position().add(0, 1.0, 0), player.position().add(0, 1.2, 0),
                    0x9333EA, 0xF3E8FF, 1.1f, 20);
            totalHeal += 2.0f + data.getSkillRank("twilight_leech") * 0.7f;
        }
        if (totalHeal > 0) {
            player.heal(Math.min(10.0f, totalHeal));
        }
        playSoundAndNotify(player, SoundEvents.EVOKER_CAST_SPELL, "Гнев Сумерек");
    }

    private static void activateHeraldBind(ServerPlayer player, PlayerClassData data, float magicMult) {
        double radius = 14.0;
        float dmg = 6.5f * magicMult;

        ModNetworking.spawnVfx(player, VfxType.ARCANE_MANDALA, player.position(), player.position(),
                0xFACC15, 0xFEF9C3, 5.0f, 40);
        for (LivingEntity target : getNearbyHostiles(player, radius)) {
            target.hurt(player.damageSources().magic(), dmg);
            target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 140, 4));
            target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 140, 1));
            target.addEffect(new MobEffectInstance(MobEffects.GLOWING, 260, 0));
            ModNetworking.spawnVfx(player, VfxType.ENERGY_STREAM,
                    player.position().add(0, 1.5, 0), target.position().add(0, 1.0, 0),
                    0xFDE047, 0xFFFFFF, 1.0f, 24);
        }
        playSoundAndNotify(player, SoundEvents.AMETHYST_BLOCK_CHIME, "Оковы Созвездия");
    }

    private static void activateHeraldStarfall(ServerPlayer player, PlayerClassData data, float magicMult) {
        boolean night = isNightUnderSky(player);
        float dmg = (night ? 14.5f : 10.5f) * magicMult;

        ModNetworking.spawnVfx(player, VfxType.ARCANE_MANDALA, player.position(), player.position(),
                0xFFD54F, 0xFFFFFF, 5.2f, 40);
        List<LivingEntity> targets = getNearbyHostiles(player, 18.0);
        int struck = 0;
        for (LivingEntity target : targets) {
            if (struck >= 6) break;
            ModNetworking.spawnVfx(player, VfxType.CELESTIAL_BEAM, target.position(), target.position(),
                    0xFDE047, 0xFFFFFF, 3.2f, 34);
            target.hurt(player.damageSources().magic(), dmg);
            target.addEffect(new MobEffectInstance(MobEffects.GLOWING, 220, 0));
            struck++;
        }
        if (struck == 0) {
            Vec3 ahead = raycastPoint(player, 10.0);
            ModNetworking.spawnVfx(player, VfxType.CELESTIAL_BEAM, ahead, ahead,
                    0xFDE047, 0xFFFFFF, 3.8f, 34);
        }
        playSoundAndNotify(player, SoundEvents.AMETHYST_CLUSTER_BREAK, "Звёздный дождь");
    }

    private static void activateEclipseStance(ServerPlayer player, PlayerClassData data) {
        data.toggleEclipseStance();
        boolean solar = data.isEclipseSolarStance();
        int mastery = data.getSkillRank("eclipse_mastery");

        if (solar) {
            player.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 240, 0));
            player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 160 + mastery * 30, mastery >= 2 ? 1 : 0));
            ModNetworking.spawnVfx(player, VfxType.FLAME_NOVA, player.position(), player.position(),
                    0xFF7043, 0xFDE047, 3.6f, 26);
            player.displayClientMessage(Component.translatable("msg.astralclasses.stance_solar").withStyle(ChatFormatting.GOLD), true);
        } else {
            player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 180 + mastery * 30, mastery >= 2 ? 1 : 0));
            player.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 220, 1 + mastery / 2));
            ModNetworking.spawnVfx(player, VfxType.ENERGY_DOME, player.position(), player.position(),
                    0x38BDF8, 0xE0F2FE, 2.8f, 28);
            player.displayClientMessage(Component.translatable("msg.astralclasses.stance_lunar").withStyle(ChatFormatting.AQUA), true);
        }
        player.level().playSound(null, player.blockPosition(), SoundEvents.BEACON_AMBIENT, SoundSource.PLAYERS, 0.9f, solar ? 1.25f : 0.7f);
    }

    private static void activateEclipseFlare(ServerPlayer player, PlayerClassData data, float magicMult) {
        double radius = 7.6;
        float masteryMult = 1.0f + data.getSkillRank("eclipse_mastery") * 0.15f;
        float dmg = 11.5f * magicMult * masteryMult;

        ModNetworking.spawnVfx(player, VfxType.FLAME_NOVA, player.position(), player.position(),
                0xFF5722, 0xFDE047, (float) radius, 44);

        for (LivingEntity target : getNearbyHostiles(player, radius)) {
            target.hurt(player.damageSources().onFire(), dmg);
            target.igniteForSeconds(6.0f);
            target.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 80, 0));
            pushAway(player, target, 1.1, 0.35);
        }
        playSoundAndNotify(player, SoundEvents.FIRECHARGE_USE, "Солнечная вспышка");
    }

    private static void activateEclipseMoonfield(ServerPlayer player, PlayerClassData data, float magicMult) {
        double radius = 8.0;
        float masteryMult = 1.0f + data.getSkillRank("eclipse_mastery") * 0.15f;
        float dmg = 8.5f * magicMult * masteryMult;
        int freezeTicks = 70 + data.getSkillRank("eclipse_mastery") * 15;

        player.heal(4.0f + data.getSkillRank("eclipse_mastery") * 1.5f);
        player.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 240, 2));
        player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 160, 1));

        ModNetworking.spawnVfx(player, VfxType.FROST_NOVA, player.position(), player.position(),
                0x7DD3FC, 0xE0F2FE, (float) radius, 42);
        ModNetworking.spawnVfx(player, VfxType.ENERGY_DOME, player.position(), player.position(),
                0x38BDF8, 0xE0F2FE, 3.0f, 36);

        for (LivingEntity target : getNearbyHostiles(player, radius)) {
            target.hurt(player.damageSources().freeze(), dmg);
            IceFreezeManager.freezeEntity(target, freezeTicks);
        }
        playSoundAndNotify(player, SoundEvents.PLAYER_HURT_FREEZE, "Лунное затмение");
    }

    // ==================== HELPERS ====================

    private static Vec3 raycastPoint(ServerPlayer player, double maxDistance) {
        Vec3 start = player.getEyePosition();
        Vec3 end = start.add(player.getLookAngle().scale(maxDistance));
        BlockHitResult hit = player.level().clip(new ClipContext(
                start, end, ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, player
        ));
        return hit.getLocation();
    }

    private static void summonLightning(ServerLevel level, ServerPlayer cause, Vec3 pos) {
        LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(level);
        if (bolt != null) {
            bolt.moveTo(pos);
            bolt.setCause(cause);
            level.addFreshEntity(bolt);
        }
    }

    private static void pushAway(ServerPlayer player, LivingEntity target, double horiz, double vert) {
        Vec3 diff = target.position().subtract(player.position());
        if (diff.lengthSqr() < 0.001) diff = new Vec3(0.1, 0, 0);
        Vec3 push = diff.normalize().scale(horiz);
        target.push(push.x, vert, push.z);
    }

    private static List<LivingEntity> getNearbyHostiles(ServerPlayer player, double radius) {
        AABB box = player.getBoundingBox().inflate(radius);
        return player.level().getEntitiesOfClass(LivingEntity.class, box,
                e -> e != player && e.isAlive() && e instanceof Enemy);
    }

    public static boolean isNightUnderSky(ServerPlayer player) {
        long dayTime = player.level().getDayTime() % 24000L;
        boolean isNight = dayTime >= 13000L && dayTime <= 23000L;
        return isNight && player.level().canSeeSky(player.blockPosition());
    }

    private static void playSoundAndNotify(ServerPlayer player, SoundEvent sound, String abilityLabel) {
        player.level().playSound(null, player.blockPosition(), sound, SoundSource.PLAYERS, 0.95f, 1.0f);
        player.displayClientMessage(
                Component.translatable("msg.astralclasses.ability_used", abilityLabel).withStyle(ChatFormatting.YELLOW),
                true
        );
    }
}
