package com.astralclasses.logic;

import com.astralclasses.data.ModAttachments;
import com.astralclasses.data.PlayerClassData;
import com.astralclasses.data.RpgArchetype;
import com.astralclasses.data.RpgClass;
import com.astralclasses.network.ModNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.List;

public class ClassAbilityHandler {

    public static void triggerAbility(ServerPlayer player) {
        PlayerClassData data = player.getData(ModAttachments.PLAYER_CLASS_DATA);
        if (!data.hasClass()) {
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

        RpgArchetype archetype = data.getArchetype();
        if (archetype != RpgArchetype.NONE) {
            switch (archetype) {
                case SAMURAI -> activateSamurai(player, data);
                case MYSTIC_ARCHER -> activateMysticArcher(player, data);
                case BLADE_MASTER -> activateBladeMaster(player, data);
                case GIANT -> activateGiant(player, data);
                case STORMCALLER -> activateStormcaller(player, data);
                case RUNIC_SHAMAN -> activateRunicShaman(player, data);
                case ARCHIVIST -> activateArchivist(player, data);
                case METAMAGE -> activateMetamage(player, data);
                case BARRIER_WARDEN -> activateBarrierWarden(player, data);
                case TWILIGHT_MIMIC -> activateTwilightMimic(player, data);
                case CONSTELLATION_HERALD -> activateConstellationHerald(player, data);
                case ECLIPSE_WEAVER -> activateEclipseWeaver(player, data);
                default -> {}
            }
        } else {
            switch (data.getRpgClass()) {
                case WARRIOR -> activateBaseWarrior(player, data);
                case BARBARIAN -> activateBaseBarbarian(player, data);
                case WIZARD -> activateBaseWizard(player, data);
                case STARCALLER -> activateBaseStarcaller(player, data);
                default -> {}
            }
        }

        player.setData(ModAttachments.PLAYER_CLASS_DATA, data);
        ModNetworking.syncToPlayer(player, false);
    }

    // --- BASE CLASS ABILITIES ---

    private static void activateBaseWarrior(ServerPlayer player, PlayerClassData data) {
        player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 120, 0));
        player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 120, 0));
        data.setAbilityCooldownTicks(300); // 15s
        playSoundAndNotify(player, SoundEvents.PLAYER_ATTACK_CRIT, "Боевой натиск");
    }

    private static void activateBaseBarbarian(ServerPlayer player, PlayerClassData data) {
        data.setRageTicks(200); // 10s
        data.setAbilityCooldownTicks(400); // 20s
        player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 200, 0));
        player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 200, 0));
        spawnBurst(player.serverLevel(), player.position().add(0, 1, 0), ParticleTypes.FLAME, 25);
        playSoundAndNotify(player, SoundEvents.RAVAGER_ROAR, "Ярость");
    }

    private static void activateBaseWizard(ServerPlayer player, PlayerClassData data) {
        if (!requireMana(player, data, 30.0f)) return;
        arcaneShockwave(player, 5.5, 6.0f, 1.1);
        data.setAbilityCooldownTicks(140); // 7s
        playSoundAndNotify(player, SoundEvents.EVOKER_CAST_SPELL, "Магический импульс");
    }

    private static void activateBaseStarcaller(ServerPlayer player, PlayerClassData data) {
        if (!requireMana(player, data, 25.0f)) return;
        boolean nightBonus = isNightUnderSky(player);
        float dmg = nightBonus ? 8.0f : 5.0f;
        List<LivingEntity> enemies = getNearbyHostiles(player, 10.0);
        for (LivingEntity target : enemies) {
            target.hurt(player.damageSources().magic(), dmg);
            target.addEffect(new MobEffectInstance(MobEffects.GLOWING, 160, 0));
            spawnBurst(player.serverLevel(), target.position().add(0, 1, 0), ParticleTypes.END_ROD, 12);
        }
        data.setAbilityCooldownTicks(180); // 9s
        playSoundAndNotify(player, SoundEvents.AMETHYST_BLOCK_CHIME, "Звёздный зов");
    }

    // --- WARRIOR ARCHETYPES ---

    private static void activateSamurai(ServerPlayer player, PlayerClassData data) {
        player.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 160, 2)); // +6 gold hearts
        player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 120, 1));
        player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 120, 1));
        spawnBurst(player.serverLevel(), player.position().add(0, 1, 0), ParticleTypes.SWEEP_ATTACK, 8);
        data.setAbilityCooldownTicks(320);
        playSoundAndNotify(player, SoundEvents.PLAYER_ATTACK_SWEEP, "Боевой дух");
    }

    private static void activateMysticArcher(ServerPlayer player, PlayerClassData data) {
        if (!requireMana(player, data, 20.0f)) return;
        player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 140, 1));
        for (LivingEntity target : getNearbyHostiles(player, 16.0)) {
            target.addEffect(new MobEffectInstance(MobEffects.GLOWING, 200, 0));
            target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 100, 1));
        }
        spawnBurst(player.serverLevel(), player.position().add(0, 1.2, 0), ParticleTypes.ENCHANT, 30);
        data.setAbilityCooldownTicks(240);
        playSoundAndNotify(player, SoundEvents.ARROW_SHOOT, "Мистический прицел");
    }

    private static void activateBladeMaster(ServerPlayer player, PlayerClassData data) {
        player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 140, 1));
        player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 140, 1));
        spawnBurst(player.serverLevel(), player.position().add(0, 1, 0), ParticleTypes.CRIT, 25);
        data.setAbilityCooldownTicks(340);
        playSoundAndNotify(player, SoundEvents.SHIELD_BLOCK, "Стойка дуэлянта");
    }

    // --- BARBARIAN ARCHETYPES ---

    private static void activateGiant(ServerPlayer player, PlayerClassData data) {
        data.setRageTicks(240); // 12s giant form
        data.setAbilityCooldownTicks(440); // 22s
        player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 240, 1));
        player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 240, 1));
        ClassAttributeManager.applyAttributes(player); // Applies 1.35x SCALE + reach + knockback immediately!

        // Ground slam wave
        arcaneShockwave(player, 6.0, 5.0f, 1.4);
        playSoundAndNotify(player, SoundEvents.IRON_GOLEM_REPAIR, "Гнев Великана");
    }

    private static void activateStormcaller(ServerPlayer player, PlayerClassData data) {
        data.setRageTicks(200);
        data.setAbilityCooldownTicks(420);
        player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 200, 0));
        player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 200, 0));

        ServerLevel level = player.serverLevel();
        List<LivingEntity> targets = getNearbyHostiles(player, 9.0);
        int struck = 0;
        for (LivingEntity target : targets) {
            if (struck >= 4) break;
            LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(level);
            if (bolt != null) {
                bolt.moveTo(target.position());
                bolt.setCause(player);
                level.addFreshEntity(bolt);
                struck++;
            }
        }
        playSoundAndNotify(player, SoundEvents.LIGHTNING_BOLT_THUNDER, "Зов Грозы");
    }

    private static void activateRunicShaman(ServerPlayer player, PlayerClassData data) {
        if (!requireMana(player, data, 35.0f)) return;
        player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 160, 1));
        player.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 240, 1));
        player.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 240, 0));
        spawnBurst(player.serverLevel(), player.position().add(0, 1, 0), ParticleTypes.TOTEM_OF_UNDYING, 30);
        data.setAbilityCooldownTicks(320);
        playSoundAndNotify(player, SoundEvents.BEACON_ACTIVATE, "Рунный тотем");
    }

    // --- WIZARD ARCHETYPES ---

    private static void activateArchivist(ServerPlayer player, PlayerClassData data) {
        data.addMana(data.getMaxMana() * 0.45f);
        player.addEffect(new MobEffectInstance(MobEffects.DIG_SPEED, 200, 1));
        player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 300, 0));
        spawnBurst(player.serverLevel(), player.position().add(0, 1, 0), ParticleTypes.ENCHANT, 35);
        data.setAbilityCooldownTicks(360);
        playSoundAndNotify(player, SoundEvents.ENCHANTMENT_TABLE_USE, "Прилив знаний");
    }

    private static void activateMetamage(ServerPlayer player, PlayerClassData data) {
        if (!requireMana(player, data, 55.0f)) return;
        arcaneShockwave(player, 8.5, 11.0f, 1.5);
        spawnBurst(player.serverLevel(), player.position().add(0, 1, 0), ParticleTypes.DRAGON_BREATH, 40);
        data.setAbilityCooldownTicks(220);
        playSoundAndNotify(player, SoundEvents.WITHER_SHOOT, "Перегрузка формулы");
    }

    private static void activateBarrierWarden(ServerPlayer player, PlayerClassData data) {
        if (!requireMana(player, data, 45.0f)) return;
        player.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 300, 3)); // +8 gold hearts
        player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 120, 1));
        spawnBurst(player.serverLevel(), player.position().add(0, 1, 0), ParticleTypes.SOUL_FIRE_FLAME, 25);
        data.setAbilityCooldownTicks(300);
        playSoundAndNotify(player, SoundEvents.BEACON_POWER_SELECT, "Арканный барьер");
    }

    // --- STARCALLER ARCHETYPES ---

    private static void activateTwilightMimic(ServerPlayer player, PlayerClassData data) {
        if (!requireMana(player, data, 30.0f)) return;
        player.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 160, 0));
        player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 160, 1));
        player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 300, 0));
        spawnBurst(player.serverLevel(), player.position().add(0, 1, 0), ParticleTypes.PORTAL, 35);
        data.setAbilityCooldownTicks(300);
        playSoundAndNotify(player, SoundEvents.ENDERMAN_TELEPORT, "Слияние с сумерками");
    }

    private static void activateConstellationHerald(ServerPlayer player, PlayerClassData data) {
        if (!requireMana(player, data, 35.0f)) return;
        boolean nightBonus = isNightUnderSky(player);
        float dmg = nightBonus ? 11.0f : 7.0f;
        List<LivingEntity> targets = getNearbyHostiles(player, 20.0);
        for (LivingEntity target : targets) {
            target.addEffect(new MobEffectInstance(MobEffects.GLOWING, 240, 0));
            target.hurt(player.damageSources().magic(), dmg);
            spawnBurst(player.serverLevel(), target.position().add(0, 1.2, 0), ParticleTypes.END_ROD, 16);
        }
        data.setAbilityCooldownTicks(260);
        playSoundAndNotify(player, SoundEvents.AMETHYST_CLUSTER_BREAK, "Свет Созвездий");
    }

    private static void activateEclipseWeaver(ServerPlayer player, PlayerClassData data) {
        data.toggleEclipseStance();
        boolean solar = data.isEclipseSolarStance();
        if (solar) {
            player.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 200, 0));
            player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 140, 0));
            spawnBurst(player.serverLevel(), player.position().add(0, 1, 0), ParticleTypes.FLAME, 25);
            player.displayClientMessage(Component.translatable("msg.astralclasses.stance_solar").withStyle(ChatFormatting.GOLD), true);
        } else {
            player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 160, 0));
            player.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 200, 1));
            spawnBurst(player.serverLevel(), player.position().add(0, 1, 0), ParticleTypes.SNOWFLAKE, 25);
            player.displayClientMessage(Component.translatable("msg.astralclasses.stance_lunar").withStyle(ChatFormatting.AQUA), true);
        }
        player.level().playSound(null, player.blockPosition(), SoundEvents.BEACON_AMBIENT, SoundSource.PLAYERS, 0.8f, solar ? 1.2f : 0.7f);
        data.setAbilityCooldownTicks(120); // 6s toggle cooldown
    }

    // --- HELPERS ---

    private static boolean requireMana(ServerPlayer player, PlayerClassData data, float cost) {
        if (!data.consumeMana(cost)) {
            player.displayClientMessage(
                    Component.translatable("msg.astralclasses.no_mana", (int) cost).withStyle(ChatFormatting.BLUE),
                    true
            );
            return false;
        }
        return true;
    }

    private static void arcaneShockwave(ServerPlayer player, double radius, float damage, double knockback) {
        ServerLevel level = player.serverLevel();
        spawnBurst(level, player.position().add(0, 1, 0), ParticleTypes.WITCH, 30);
        for (LivingEntity target : getNearbyHostiles(player, radius)) {
            target.hurt(player.damageSources().magic(), damage);
            Vec3 push = target.position().subtract(player.position()).normalize().scale(knockback);
            target.push(push.x, 0.35, push.z);
        }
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

    private static void spawnBurst(ServerLevel level, Vec3 pos, net.minecraft.core.particles.ParticleOptions particle, int count) {
        level.sendParticles(particle, pos.x, pos.y, pos.z, count, 0.6, 0.6, 0.6, 0.08);
    }

    private static void playSoundAndNotify(ServerPlayer player, net.minecraft.sounds.SoundEvent sound, String abilityLabel) {
        player.level().playSound(null, player.blockPosition(), sound, SoundSource.PLAYERS, 0.9f, 1.0f);
        player.displayClientMessage(
                Component.translatable("msg.astralclasses.ability_used", abilityLabel).withStyle(ChatFormatting.YELLOW),
                true
        );
    }
}
