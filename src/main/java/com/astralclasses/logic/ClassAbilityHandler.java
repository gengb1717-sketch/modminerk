package com.astralclasses.logic;

import com.astralclasses.data.ModAttachments;
import com.astralclasses.data.PlayerClassData;
import com.astralclasses.data.RpgAbility;
import com.astralclasses.data.RpgArchetype;
import com.astralclasses.network.ModNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.DustParticleOptions;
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

        // Mana cost check with Metamage efficiency reduction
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
        ServerLevel level = player.serverLevel();
        player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 140, 0));
        player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 140, 1));
        SpellVfxHelper.risingHelix(level, player.position(), 1.1, 2.2, 24,
                SpellVfxHelper.dust(0xE05A47, 1.4f), ParticleTypes.CRIT);
        playSoundAndNotify(player, SoundEvents.PLAYER_ATTACK_CRIT, "Боевой натиск");
    }

    private static void activateSamuraiSpirit(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        player.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 180, 2));
        player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 140, 1));
        player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 140, 1));
        SpellVfxHelper.risingHelix(level, player.position(), 1.2, 2.4, 30,
                SpellVfxHelper.dust(0xFF4757, 1.5f), SpellVfxHelper.dust(0xFFD700, 1.2f));
        SpellVfxHelper.ring(level, player.position().add(0, 1.0, 0), 2.2, 24, ParticleTypes.SWEEP_ATTACK);
        playSoundAndNotify(player, SoundEvents.PLAYER_ATTACK_SWEEP, "Боевой дух");
    }

    private static void activateSamuraiIaido(ServerPlayer player, PlayerClassData data) {
        ServerLevel level = player.serverLevel();
        Vec3 start = player.position().add(0, 1.0, 0);
        Vec3 look = player.getLookAngle().multiply(1.0, 0.25, 1.0).normalize();
        Vec3 dash = look.scale(1.85).add(0, 0.22, 0);
        player.setDeltaMovement(dash);
        player.hurtMarked = true;

        float dmg = 9.0f + data.getSkillRank("samurai_focus") * 2.5f + data.getSkillRank("war_blade") * 1.5f;
        Vec3 end = start.add(look.scale(7.0));
        SpellVfxHelper.energyBeam(level, start, end, 28,
                SpellVfxHelper.dust(0xFF3355, 1.7f), ParticleTypes.SWEEP_ATTACK, 0.25);
        SpellVfxHelper.energyBeam(level, start.add(0, 0.35, 0), end.add(0, 0.35, 0), 24,
                SpellVfxHelper.dust(0xFFFFFF, 1.2f), ParticleTypes.CRIT, 0.15);

        AABB pathBox = new AABB(start, end).inflate(2.2);
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, pathBox,
                e -> e != player && e.isAlive() && e instanceof Enemy)) {
            target.hurt(player.damageSources().playerAttack(player), dmg);
            level.sendParticles(ParticleTypes.SWEEP_ATTACK, target.getX(), target.getY() + 1.0, target.getZ(), 2, 0.2, 0.2, 0.2, 0);
        }
        playSoundAndNotify(player, SoundEvents.PLAYER_ATTACK_SWEEP, "Рассекающий рывок");
    }

    private static void activateMysticSight(ServerPlayer player, PlayerClassData data) {
        ServerLevel level = player.serverLevel();
        player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 160, 1));
        double radius = 18.0;
        SpellVfxHelper.arcaneMandala(level, player.position(), 2.8, 0x38BDF8, 0xBAE6FD);
        for (LivingEntity target : getNearbyHostiles(player, radius)) {
            target.addEffect(new MobEffectInstance(MobEffects.GLOWING, 240, 0));
            target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 120, 1 + data.getSkillRank("archer_pierce") / 2));
            SpellVfxHelper.ring(level, target.position().add(0, 1.0, 0), 0.9, 14, SpellVfxHelper.dust(0x38BDF8, 1.3f));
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
        Vec3 front = player.getEyePosition().add(player.getLookAngle().scale(1.5));
        SpellVfxHelper.ring(level, front, 1.2, 22, SpellVfxHelper.dust(0x38BDF8, 1.4f));
        level.sendParticles(ParticleTypes.END_ROD, front.x, front.y, front.z, 18, 0.5, 0.3, 0.5, 0.08);
        playSoundAndNotify(player, SoundEvents.ARROW_SHOOT, "Мистический залп");
    }

    private static void activateBladeStance(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 160, 1));
        player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 160, 1));
        SpellVfxHelper.sphereDome(level, player.position().add(0, 1.0, 0), 1.8, 45,
                SpellVfxHelper.dust(0xE2B857, 1.3f), ParticleTypes.CRIT);
        playSoundAndNotify(player, SoundEvents.SHIELD_BLOCK, "Стойка дуэлянта");
    }

    private static void activateBladeWhirlwind(ServerPlayer player, PlayerClassData data) {
        ServerLevel level = player.serverLevel();
        double radius = 4.8;
        float dmg = 9.5f + data.getSkillRank("war_blade") * 1.5f;
        SpellVfxHelper.expandingRings(level, player.position().add(0, 0.9, 0), radius, 3,
                SpellVfxHelper.dust(0xF59E0B, 1.6f), ParticleTypes.SWEEP_ATTACK);
        SpellVfxHelper.ring(level, player.position().add(0, 1.1, 0), radius * 0.8, 28, ParticleTypes.CRIT);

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
            SpellVfxHelper.expandingRings(level, player.position(), 5.5, 4,
                    SpellVfxHelper.dust(0xC96A3B, 1.9f), ParticleTypes.CLOUD);
            SpellVfxHelper.risingHelix(level, player.position(), 1.6, 3.2, 36,
                    SpellVfxHelper.dust(0xEA580C, 1.7f), ParticleTypes.FLAME);
            for (LivingEntity target : getNearbyHostiles(player, 5.5)) {
                target.hurt(player.damageSources().playerAttack(player), 5.0f + data.getSkillRank("giant_might") * 1.5f);
                pushAway(player, target, 1.4, 0.45);
            }
            playSoundAndNotify(player, SoundEvents.IRON_GOLEM_REPAIR, "Гнев Великана");
        } else if (data.getArchetype() == RpgArchetype.STORMCALLER) {
            player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, duration, 0));
            SpellVfxHelper.expandingRings(level, player.position(), 6.0, 3,
                    SpellVfxHelper.dust(0x38BDF8, 1.7f), ParticleTypes.ELECTRIC_SPARK);
            int struck = 0;
            for (LivingEntity target : getNearbyHostiles(player, 9.5)) {
                if (struck >= 4) break;
                summonLightning(level, player, target.position());
                struck++;
            }
            playSoundAndNotify(player, SoundEvents.LIGHTNING_BOLT_THUNDER, "Грозовая Ярость");
        } else {
            SpellVfxHelper.risingHelix(level, player.position(), 1.3, 2.5, 28,
                    SpellVfxHelper.dust(0xD9480F, 1.6f), ParticleTypes.FLAME);
            playSoundAndNotify(player, SoundEvents.RAVAGER_ROAR, "Ярость");
        }
    }

    private static void activateGiantSlamHill(ServerPlayer player, PlayerClassData data) {
        ServerLevel level = player.serverLevel();
        double radius = 6.5 + data.getSkillRank("giant_size") * 1.0;
        float dmg = 9.0f + data.getSkillRank("giant_might") * 2.5f + (data.isRaging() ? 3.5f : 0f);

        SpellVfxHelper.expandingRings(level, player.position(), radius, 4,
                SpellVfxHelper.dust(0xA16207, 2.0f), ParticleTypes.CLOUD);
        SpellVfxHelper.ring(level, player.position().add(0, 0.4, 0), radius, 40, ParticleTypes.CRIT);
        level.sendParticles(ParticleTypes.EXPLOSION, player.getX(), player.getY() + 0.5, player.getZ(), 5, 1.5, 0.3, 1.5, 0);

        for (LivingEntity target : getNearbyHostiles(player, radius)) {
            target.hurt(player.damageSources().playerAttack(player), dmg);
            target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 100, 3));
            target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 100, 1));
            pushAway(player, target, 1.3, 0.75);
        }
        playSoundAndNotify(player, SoundEvents.RAVAGER_ROAR, "Удар Холмового Великана");
    }

    private static void activateGiantSlamStorm(ServerPlayer player, PlayerClassData data) {
        ServerLevel level = player.serverLevel();
        double radius = 7.5 + data.getSkillRank("giant_size") * 1.0;
        float dmg = 8.5f + data.getSkillRank("giant_might") * 2.0f + (data.isRaging() ? 3.0f : 0f);

        SpellVfxHelper.arcaneMandala(level, player.position(), radius * 0.75, 0x38BDF8, 0xE0F2FE);
        SpellVfxHelper.expandingRings(level, player.position(), radius, 3,
                ParticleTypes.ELECTRIC_SPARK, SpellVfxHelper.dust(0x0284C7, 1.8f));

        int struck = 0;
        for (LivingEntity target : getNearbyHostiles(player, radius)) {
            target.hurt(player.damageSources().magic(), dmg);
            pushAway(player, target, 1.0, 0.4);
            if (struck < 5) {
                summonLightning(level, player, target.position());
                struck++;
            }
        }
        playSoundAndNotify(player, SoundEvents.LIGHTNING_BOLT_THUNDER, "Удар Грозового Великана");
    }

    private static void activateGiantSlamFire(ServerPlayer player, PlayerClassData data) {
        ServerLevel level = player.serverLevel();
        double radius = 7.0 + data.getSkillRank("giant_size") * 1.0;
        float dmg = 10.0f + data.getSkillRank("giant_might") * 2.5f + (data.isRaging() ? 3.0f : 0f);

        SpellVfxHelper.expandingRings(level, player.position(), radius, 4,
                ParticleTypes.FLAME, SpellVfxHelper.dust(0xFF5722, 2.0f));
        SpellVfxHelper.ring(level, player.position().add(0, 0.3, 0), radius * 0.6, 30, ParticleTypes.LAVA);
        level.sendParticles(ParticleTypes.FLASH, player.getX(), player.getY() + 0.8, player.getZ(), 1, 0, 0, 0, 0);

        for (LivingEntity target : getNearbyHostiles(player, radius)) {
            target.hurt(player.damageSources().onFire(), dmg);
            target.igniteForSeconds(6.0f);
            pushAway(player, target, 1.1, 0.45);
        }
        playSoundAndNotify(player, SoundEvents.FIRECHARGE_USE, "Удар Огненного Великана");
    }

    private static void activateGiantSlamFrost(ServerPlayer player, PlayerClassData data) {
        ServerLevel level = player.serverLevel();
        double radius = 7.5 + data.getSkillRank("giant_size") * 1.0;
        float dmg = 8.5f + data.getSkillRank("giant_might") * 2.0f + (data.isRaging() ? 3.0f : 0f);

        SpellVfxHelper.arcaneMandala(level, player.position(), radius * 0.7, 0x67E8F9, 0xECFEFF);
        SpellVfxHelper.expandingRings(level, player.position(), radius, 4,
                ParticleTypes.SNOWFLAKE, SpellVfxHelper.dust(0x22D3EE, 1.8f));

        for (LivingEntity target : getNearbyHostiles(player, radius)) {
            target.hurt(player.damageSources().freeze(), dmg);
            target.setTicksFrozen(220);
            target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 140, 3));
            pushAway(player, target, 0.7, 0.3);
        }
        playSoundAndNotify(player, SoundEvents.PLAYER_HURT_FREEZE, "Удар Морозного Великана");
    }

    private static void activateStormLeap(ServerPlayer player, PlayerClassData data) {
        ServerLevel level = player.serverLevel();
        Vec3 start = player.position().add(0, 1.0, 0);
        Vec3 look = player.getLookAngle().multiply(1.0, 0.3, 1.0).normalize();
        player.setDeltaMovement(look.scale(1.65).add(0, 0.55, 0));
        player.hurtMarked = true;

        Vec3 targetArea = start.add(look.scale(5.5));
        SpellVfxHelper.energyBeam(level, start, targetArea, 24,
                SpellVfxHelper.dust(0x38BDF8, 1.7f), ParticleTypes.ELECTRIC_SPARK, 0.45);
        SpellVfxHelper.expandingRings(level, targetArea, 4.5, 3,
                ParticleTypes.ELECTRIC_SPARK, SpellVfxHelper.dust(0x93C5FD, 1.5f));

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
        ServerLevel level = player.serverLevel();
        int ward = data.getSkillRank("shaman_ward");
        player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 180 + ward * 40, 1));
        player.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 260, 1 + ward / 2));
        player.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 300, 0));

        SpellVfxHelper.arcaneMandala(level, player.position(), 3.6, 0x4ADE80, 0xBBF7D0);
        SpellVfxHelper.risingHelix(level, player.position(), 1.3, 2.8, 32,
                ParticleTypes.TOTEM_OF_UNDYING, SpellVfxHelper.dust(0x22C55E, 1.4f));
        playSoundAndNotify(player, SoundEvents.BEACON_ACTIVATE, "Рунный тотем");
    }

    private static void activateRunicBurst(ServerPlayer player, PlayerClassData data, float magicMult) {
        ServerLevel level = player.serverLevel();
        double radius = 6.0;
        float dmg = (9.5f + data.getSkillRank("shaman_mana") * 1.5f) * magicMult;
        player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 140, 1));

        SpellVfxHelper.celestialBeam(level, player.position(), 10.0, 0x34D399, ParticleTypes.TOTEM_OF_UNDYING);
        SpellVfxHelper.arcaneMandala(level, player.position(), radius * 0.85, 0x10B981, 0xA7F3D0);

        for (LivingEntity target : getNearbyHostiles(player, radius)) {
            target.hurt(player.damageSources().magic(), dmg);
            target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 100, 0));
            pushAway(player, target, 1.1, 0.35);
        }
        playSoundAndNotify(player, SoundEvents.BEACON_POWER_SELECT, "Рунный взрыв");
    }

    // ==================== WIZARD (КРАСОЧНАЯ 3D-МАГИЯ) ====================

    private static void activateWizardPulse(ServerPlayer player, float magicMult, float radiusMult) {
        ServerLevel level = player.serverLevel();
        double radius = 6.2 * radiusMult;
        float dmg = 7.5f * magicMult;

        // Многослойная арканная мандала + расширяющиеся рунические кольца + вспышка
        SpellVfxHelper.arcaneMandala(level, player.position(), radius * 0.72, 0x3B82F6, 0xC4B5FD);
        SpellVfxHelper.expandingRings(level, player.position().add(0, 0.6, 0), radius, 4,
                SpellVfxHelper.dust(0x60A5FA, 1.7f), ParticleTypes.END_ROD);
        SpellVfxHelper.risingHelix(level, player.position(), 1.1, 2.4, 28,
                SpellVfxHelper.dust(0x818CF8, 1.4f), ParticleTypes.ENCHANT);
        level.sendParticles(ParticleTypes.FLASH, player.getX(), player.getY() + 1.0, player.getZ(), 1, 0, 0, 0, 0);

        for (LivingEntity target : getNearbyHostiles(player, radius)) {
            target.hurt(player.damageSources().magic(), dmg);
            pushAway(player, target, 1.3, 0.4);
            SpellVfxHelper.energyBeam(level, player.position().add(0, 1.2, 0), target.position().add(0, 1.0, 0),
                    14, SpellVfxHelper.dust(0x60A5FA, 1.3f), ParticleTypes.END_ROD, 0.2);
        }
        playSoundAndNotify(player, SoundEvents.EVOKER_CAST_SPELL, "Арканный всплеск");
    }

    private static void activateArchivistResonance(ServerPlayer player, PlayerClassData data, float magicMult, float radiusMult) {
        ServerLevel level = player.serverLevel();
        data.addMana(data.getMaxMana() * 0.50f);
        player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 160, 0));
        player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 300, 0));

        double radius = 7.5 * radiusMult;
        float dmg = 9.0f * magicMult;

        // Огромная двойная мандала Архивариуса + восходящие потоки рун
        SpellVfxHelper.arcaneMandala(level, player.position(), radius * 0.78, 0x6366F1, 0x93C5FD);
        SpellVfxHelper.arcaneMandala(level, player.position().add(0, 1.8, 0), 2.4, 0xA5B4FC, 0xE0E7FF);
        SpellVfxHelper.risingHelix(level, player.position(), 1.6, 3.6, 44,
                ParticleTypes.ENCHANT, SpellVfxHelper.dust(0x818CF8, 1.6f));
        level.sendParticles(ParticleTypes.FLASH, player.getX(), player.getY() + 1.4, player.getZ(), 1, 0, 0, 0, 0);

        for (LivingEntity target : getNearbyHostiles(player, radius)) {
            target.hurt(player.damageSources().magic(), dmg);
            target.addEffect(new MobEffectInstance(MobEffects.GLOWING, 160, 0));
            SpellVfxHelper.energyBeam(level, player.position().add(0, 1.8, 0), target.position().add(0, 1.0, 0),
                    16, SpellVfxHelper.dust(0x818CF8, 1.4f), ParticleTypes.END_ROD, 0.25);
        }
        playSoundAndNotify(player, SoundEvents.ENCHANTMENT_TABLE_USE, "Арканный резонанс");
    }

    private static void activateMetamageSupernova(ServerPlayer player, float magicMult, float radiusMult) {
        ServerLevel level = player.serverLevel();
        double radius = 9.0 * radiusMult;
        float dmg = 14.0f * magicMult;

        // Разрушительная Сверхновая: мандала, 3D-взрыв, драконьи волны и лучи во всех врагов
        SpellVfxHelper.arcaneMandala(level, player.position(), radius * 0.65, 0xEC4899, 0xFDE047);
        SpellVfxHelper.sphereDome(level, player.position().add(0, 1.2, 0), 3.2, 70,
                SpellVfxHelper.dust(0xF472B6, 1.8f), ParticleTypes.DRAGON_BREATH);
        SpellVfxHelper.expandingRings(level, player.position().add(0, 0.7, 0), radius, 5,
                SpellVfxHelper.dust(0xEC4899, 2.0f), ParticleTypes.FIREWORK);
        level.sendParticles(ParticleTypes.SONIC_BOOM, player.getX(), player.getY() + 1.2, player.getZ(), 1, 0, 0, 0, 0);
        level.sendParticles(ParticleTypes.FLASH, player.getX(), player.getY() + 1.2, player.getZ(), 1, 0, 0, 0, 0);

        for (LivingEntity target : getNearbyHostiles(player, radius)) {
            target.hurt(player.damageSources().magic(), dmg);
            pushAway(player, target, 1.65, 0.55);
            SpellVfxHelper.energyBeam(level, player.position().add(0, 1.3, 0), target.position().add(0, 1.0, 0),
                    20, SpellVfxHelper.dust(0xF472B6, 1.6f), ParticleTypes.FIREWORK, 0.35);
        }
        playSoundAndNotify(player, SoundEvents.WARDEN_SONIC_BOOM, "Сверхновая Формула");
    }

    private static void activateBarrierDome(ServerPlayer player, PlayerClassData data, float magicMult, float radiusMult) {
        ServerLevel level = player.serverLevel();
        int aegis = data.getSkillRank("warden_aegis");
        player.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 320, 3 + aegis / 2));
        player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 140, 1));

        double radius = 5.5 * radiusMult;
        // 3D-купол из циановых частиц и рунического основания
        SpellVfxHelper.sphereDome(level, player.position().add(0, 1.1, 0), 2.8, 95,
                SpellVfxHelper.dust(0x22D3EE, 1.5f), ParticleTypes.SOUL_FIRE_FLAME);
        SpellVfxHelper.arcaneMandala(level, player.position(), 3.4, 0x06B6D4, 0xA5F3FC);
        level.sendParticles(ParticleTypes.FLASH, player.getX(), player.getY() + 1.2, player.getZ(), 1, 0, 0, 0, 0);

        for (LivingEntity target : getNearbyHostiles(player, radius)) {
            target.hurt(player.damageSources().magic(), 5.5f * magicMult);
            pushAway(player, target, 1.8, 0.5);
        }
        playSoundAndNotify(player, SoundEvents.BEACON_POWER_SELECT, "Зеркальный купол");
    }

    // ==================== STARCALLER (ДУХИ И ЗВЁЗДЫ) ====================

    private static void activateStarcallerCall(ServerPlayer player, PlayerClassData data, float magicMult) {
        ServerLevel level = player.serverLevel();
        boolean night = isNightUnderSky(player);
        float nightMult = night ? (1.35f + data.getSkillRank("star_sky") * 0.10f) : (1.0f + data.getSkillRank("star_sky") * 0.05f);
        float dmg = 6.5f * magicMult * nightMult;

        SpellVfxHelper.arcaneMandala(level, player.position(), 3.2, 0xA855F7, 0xFDE047);
        List<LivingEntity> enemies = getNearbyHostiles(player, 12.0);
        for (LivingEntity target : enemies) {
            target.hurt(player.damageSources().magic(), dmg);
            target.addEffect(new MobEffectInstance(MobEffects.GLOWING, 180, 0));
            SpellVfxHelper.energyBeam(level, player.position().add(0, 1.6, 0), target.position().add(0, 1.0, 0),
                    18, SpellVfxHelper.dust(0xC084FC, 1.5f), ParticleTypes.END_ROD, 0.18);
            SpellVfxHelper.ring(level, target.position().add(0, 0.3, 0), 1.0, 14, ParticleTypes.END_ROD);
        }
        playSoundAndNotify(player, SoundEvents.AMETHYST_BLOCK_CHIME, "Звёздный зов");
    }

    private static void activateFallingStar(ServerPlayer player, PlayerClassData data, float magicMult) {
        ServerLevel level = player.serverLevel();
        Vec3 impact = raycastPoint(player, 24.0);
        boolean night = isNightUnderSky(player);
        float dmg = (night ? 14.0f : 10.5f) * magicMult * (1.0f + data.getSkillRank("star_sky") * 0.08f);

        // Огромный звёздный луч прямо с неба в точку взгляда!
        SpellVfxHelper.celestialBeam(level, impact, 18.0, 0xFDE047, ParticleTypes.END_ROD);
        SpellVfxHelper.arcaneMandala(level, impact, 4.2, 0xFACC15, 0xC084FC);
        level.sendParticles(ParticleTypes.FIREWORK, impact.x, impact.y + 1.0, impact.z, 35, 1.2, 0.8, 1.2, 0.15);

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
        ServerLevel level = player.serverLevel();
        player.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 180, 0));
        player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 180, 1));
        player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 340, 0));

        SpellVfxHelper.risingHelix(level, player.position(), 1.2, 2.5, 34,
                SpellVfxHelper.dust(0x6D28D9, 1.6f), ParticleTypes.REVERSE_PORTAL);
        SpellVfxHelper.ring(level, player.position().add(0, 0.2, 0), 2.2, 24, ParticleTypes.SCULK_SOUL);
        playSoundAndNotify(player, SoundEvents.ENDERMAN_TELEPORT, "Слияние с сумерками");
    }

    private static void activateTwilightStep(ServerPlayer player, PlayerClassData data, float magicMult) {
        ServerLevel level = player.serverLevel();
        Vec3 from = player.position().add(0, 1.0, 0);
        Vec3 dest = raycastPoint(player, 16.0);

        SpellVfxHelper.ring(level, player.position().add(0, 0.3, 0), 1.6, 20, SpellVfxHelper.dust(0x7E22CE, 1.5f));
        player.teleportTo(dest.x, dest.y + 0.2, dest.z);
        player.fallDistance = 0.0f;
        player.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 60, 0));

        SpellVfxHelper.energyBeam(level, from, dest.add(0, 1.0, 0), 26,
                SpellVfxHelper.dust(0x9333EA, 1.6f), ParticleTypes.PORTAL, 0.3);
        SpellVfxHelper.expandingRings(level, dest, 3.8, 3,
                SpellVfxHelper.dust(0xA855F7, 1.7f), ParticleTypes.SCULK_SOUL);

        float dmg = 9.0f * magicMult;
        for (LivingEntity target : getNearbyHostiles(player, 4.2)) {
            target.hurt(player.damageSources().magic(), dmg);
            target.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 60, 0));
            player.heal(1.5f + data.getSkillRank("twilight_leech") * 0.5f);
        }
        playSoundAndNotify(player, SoundEvents.ENDERMAN_TELEPORT, "Шаг сквозь тень");
    }

    private static void activateTwilightNova(ServerPlayer player, PlayerClassData data, float magicMult) {
        ServerLevel level = player.serverLevel();
        double radius = 7.5;
        float dmg = 11.5f * magicMult;

        SpellVfxHelper.arcaneMandala(level, player.position(), radius * 0.8, 0x581C87, 0xC084FC);
        SpellVfxHelper.expandingRings(level, player.position().add(0, 0.5, 0), radius, 4,
                SpellVfxHelper.dust(0x7E22CE, 1.9f), ParticleTypes.SCULK_SOUL);

        float totalHeal = 0f;
        for (LivingEntity target : getNearbyHostiles(player, radius)) {
            target.hurt(player.damageSources().magic(), dmg);
            target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 120, 1));
            SpellVfxHelper.energyBeam(level, target.position().add(0, 1.0, 0), player.position().add(0, 1.2, 0),
                    14, SpellVfxHelper.dust(0xA855F7, 1.4f), ParticleTypes.SOUL, 0.25);
            totalHeal += 2.0f + data.getSkillRank("twilight_leech") * 0.7f;
        }
        if (totalHeal > 0) {
            player.heal(Math.min(10.0f, totalHeal));
        }
        playSoundAndNotify(player, SoundEvents.EVOKER_CAST_SPELL, "Гнев Сумерек");
    }

    private static void activateHeraldBind(ServerPlayer player, PlayerClassData data, float magicMult) {
        ServerLevel level = player.serverLevel();
        double radius = 14.0;
        float dmg = 6.5f * magicMult;

        SpellVfxHelper.arcaneMandala(level, player.position(), 4.5, 0xFACC15, 0xFEF9C3);
        for (LivingEntity target : getNearbyHostiles(player, radius)) {
            target.hurt(player.damageSources().magic(), dmg);
            target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 140, 4));
            target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 140, 1));
            target.addEffect(new MobEffectInstance(MobEffects.GLOWING, 260, 0));
            SpellVfxHelper.risingHelix(level, target.position(), 0.9, 2.2, 22,
                    SpellVfxHelper.dust(0xFDE047, 1.5f), ParticleTypes.END_ROD);
            SpellVfxHelper.energyBeam(level, player.position().add(0, 1.5, 0), target.position().add(0, 1.0, 0),
                    16, SpellVfxHelper.dust(0xFEF08A, 1.2f), ParticleTypes.END_ROD, 0.1);
        }
        playSoundAndNotify(player, SoundEvents.AMETHYST_BLOCK_CHIME, "Оковы Созвездия");
    }

    private static void activateHeraldStarfall(ServerPlayer player, PlayerClassData data, float magicMult) {
        ServerLevel level = player.serverLevel();
        boolean night = isNightUnderSky(player);
        float dmg = (night ? 14.5f : 10.5f) * magicMult;

        SpellVfxHelper.arcaneMandala(level, player.position(), 5.0, 0xFFD54F, 0xFFFFFF);
        List<LivingEntity> targets = getNearbyHostiles(player, 18.0);
        int struck = 0;
        for (LivingEntity target : targets) {
            if (struck >= 6) break;
            SpellVfxHelper.celestialBeam(level, target.position(), 15.0, 0xFDE047, ParticleTypes.END_ROD);
            target.hurt(player.damageSources().magic(), dmg);
            target.addEffect(new MobEffectInstance(MobEffects.GLOWING, 220, 0));
            struck++;
        }
        if (struck == 0) {
            // Even without enemies nearby, drop a dramatic starfall beam ahead for visual feedback
            Vec3 ahead = raycastPoint(player, 10.0);
            SpellVfxHelper.celestialBeam(level, ahead, 15.0, 0xFDE047, ParticleTypes.END_ROD);
        }
        playSoundAndNotify(player, SoundEvents.AMETHYST_CLUSTER_BREAK, "Звёздный дождь");
    }

    private static void activateEclipseStance(ServerPlayer player, PlayerClassData data) {
        ServerLevel level = player.serverLevel();
        data.toggleEclipseStance();
        boolean solar = data.isEclipseSolarStance();
        int mastery = data.getSkillRank("eclipse_mastery");

        if (solar) {
            player.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 240, 0));
            player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 160 + mastery * 30, mastery >= 2 ? 1 : 0));
            SpellVfxHelper.arcaneMandala(level, player.position(), 3.2, 0xFF7043, 0xFDE047);
            SpellVfxHelper.risingHelix(level, player.position(), 1.2, 2.5, 28, ParticleTypes.FLAME, SpellVfxHelper.dust(0xFB923C, 1.5f));
            player.displayClientMessage(Component.translatable("msg.astralclasses.stance_solar").withStyle(ChatFormatting.GOLD), true);
        } else {
            player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 180 + mastery * 30, mastery >= 2 ? 1 : 0));
            player.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 220, 1 + mastery / 2));
            SpellVfxHelper.arcaneMandala(level, player.position(), 3.2, 0x38BDF8, 0xE0F2FE);
            SpellVfxHelper.risingHelix(level, player.position(), 1.2, 2.5, 28, ParticleTypes.SNOWFLAKE, SpellVfxHelper.dust(0x7DD3FC, 1.5f));
            player.displayClientMessage(Component.translatable("msg.astralclasses.stance_lunar").withStyle(ChatFormatting.AQUA), true);
        }
        player.level().playSound(null, player.blockPosition(), SoundEvents.BEACON_AMBIENT, SoundSource.PLAYERS, 0.9f, solar ? 1.25f : 0.7f);
    }

    private static void activateEclipseFlare(ServerPlayer player, PlayerClassData data, float magicMult) {
        ServerLevel level = player.serverLevel();
        double radius = 7.5;
        float masteryMult = 1.0f + data.getSkillRank("eclipse_mastery") * 0.15f;
        float dmg = 11.5f * magicMult * masteryMult;

        SpellVfxHelper.arcaneMandala(level, player.position(), radius * 0.72, 0xFF5722, 0xFDE047);
        SpellVfxHelper.expandingRings(level, player.position().add(0, 0.8, 0), radius, 4,
                ParticleTypes.FLAME, SpellVfxHelper.dust(0xFB923C, 1.9f));
        level.sendParticles(ParticleTypes.FLASH, player.getX(), player.getY() + 1.2, player.getZ(), 1, 0, 0, 0, 0);

        for (LivingEntity target : getNearbyHostiles(player, radius)) {
            target.hurt(player.damageSources().onFire(), dmg);
            target.igniteForSeconds(6.0f);
            target.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 80, 0));
            pushAway(player, target, 1.1, 0.35);
        }
        playSoundAndNotify(player, SoundEvents.FIRECHARGE_USE, "Солнечная вспышка");
    }

    private static void activateEclipseMoonfield(ServerPlayer player, PlayerClassData data, float magicMult) {
        ServerLevel level = player.serverLevel();
        double radius = 8.0;
        float masteryMult = 1.0f + data.getSkillRank("eclipse_mastery") * 0.15f;
        float dmg = 8.5f * magicMult * masteryMult;

        player.heal(4.0f + data.getSkillRank("eclipse_mastery") * 1.5f);
        player.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 240, 2));
        player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 160, 1));

        SpellVfxHelper.arcaneMandala(level, player.position(), radius * 0.78, 0x38BDF8, 0xE0F2FE);
        SpellVfxHelper.sphereDome(level, player.position().add(0, 1.2, 0), 3.0, 65,
                SpellVfxHelper.dust(0x7DD3FC, 1.4f), ParticleTypes.SNOWFLAKE);

        for (LivingEntity target : getNearbyHostiles(player, radius)) {
            target.hurt(player.damageSources().freeze(), dmg);
            target.setTicksFrozen(180);
            target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 140, 2));
            SpellVfxHelper.ring(level, target.position().add(0, 0.4, 0), 1.0, 14, ParticleTypes.SNOWFLAKE);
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
