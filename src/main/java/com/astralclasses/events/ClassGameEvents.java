package com.astralclasses.events;

import com.astralclasses.data.ModAttachments;
import com.astralclasses.data.PlayerClassData;
import com.astralclasses.data.RpgArchetype;
import com.astralclasses.data.RpgClass;
import com.astralclasses.logic.ClassAbilityHandler;
import com.astralclasses.logic.ClassAttributeManager;
import com.astralclasses.logic.IceFreezeManager;
import com.astralclasses.logic.SpellVfxHelper;
import com.astralclasses.logic.VfxType;
import com.astralclasses.network.ModNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.monster.Slime;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.SwordItem;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingShieldBlockEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

public class ClassGameEvents {

    @SubscribeEvent
    public void onServerTick(ServerTickEvent.Post event) {
        IceFreezeManager.tick(event.getServer());
    }

    @SubscribeEvent
    public void onServerStopping(ServerStoppingEvent event) {
        IceFreezeManager.thawAllSilently();
    }

    @SubscribeEvent
    public void onPlayerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            PlayerClassData data = player.getData(ModAttachments.PLAYER_CLASS_DATA);
            ClassAttributeManager.applyAttributes(player);
            boolean shouldOpen = !data.hasClass();
            ModNetworking.syncToPlayer(player, shouldOpen);
        }
    }

    @SubscribeEvent
    public void onPlayerRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            ClassAttributeManager.applyAttributes(player);
            player.setHealth(player.getMaxHealth());
            ModNetworking.syncToPlayer(player, false);
        }
    }

    @SubscribeEvent
    public void onPlayerChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            ClassAttributeManager.applyAttributes(player);
            ModNetworking.syncToPlayer(player, false);
        }
    }

    @SubscribeEvent
    public void onMobKilled(LivingDeathEvent event) {
        LivingEntity victim = event.getEntity();
        if (victim.level() instanceof ServerLevel serverLevel && IceFreezeManager.isFrozen(victim)) {
            IceFreezeManager.shatterNow(victim, serverLevel);
        }

        if (!(victim instanceof Enemy)) {
            return;
        }
        if (!(event.getSource().getEntity() instanceof ServerPlayer killer)) {
            return;
        }
        PlayerClassData data = killer.getData(ModAttachments.PLAYER_CLASS_DATA);
        if (!data.hasClass() || data.getClassLevel() >= PlayerClassData.MAX_CLASS_LEVEL) {
            return;
        }

        int xpReward = calculateMobClassXp(victim);
        int prevLevel = data.getClassLevel();
        int gainedLevels = data.addClassXp(xpReward);

        if (gainedLevels > 0) {
            int newLevel = data.getClassLevel();
            killer.level().playSound(null, killer.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.8f, 1.1f);
            ModNetworking.spawnVfx(killer, VfxType.ARCANE_MANDALA, killer.position(), killer.position(),
                    data.getRpgClass().getColor(), 0xFFFFFF, 2.8f, 32);

            killer.sendSystemMessage(
                    Component.translatable("msg.astralclasses.class_level_up", newLevel, data.getSkillPoints())
                            .withStyle(ChatFormatting.GOLD)
            );

            if (!data.hasArchetype() && prevLevel < RpgArchetype.UNLOCK_LEVEL && newLevel >= RpgArchetype.UNLOCK_LEVEL) {
                killer.sendSystemMessage(
                        Component.translatable("msg.astralclasses.archetype_unlocked", RpgArchetype.UNLOCK_LEVEL)
                                .withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD)
                );
            }
        }

        killer.setData(ModAttachments.PLAYER_CLASS_DATA, data);
        ModNetworking.syncToPlayer(killer, false);
    }

    private int calculateMobClassXp(LivingEntity victim) {
        if (victim instanceof Slime slime) {
            int size = slime.getSize();
            if (size <= 1) return 2;
            if (size == 2) return 7;
            return 16;
        }
        float maxHp = victim.getMaxHealth();
        if (maxHp >= 150.0f) {
            return 320;
        }
        if (maxHp >= 80.0f) {
            return 120;
        }
        return Math.max(5, Math.min(85, Math.round(maxHp * 0.9f)));
    }

    @SubscribeEvent
    public void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        PlayerClassData data = player.getData(ModAttachments.PLAYER_CLASS_DATA);
        if (!data.hasClass()) {
            return;
        }

        boolean dirty = false;

        if (data.getAbilityCooldownTicks() > 0) {
            data.setAbilityCooldownTicks(data.getAbilityCooldownTicks() - 1);
            dirty = true;
        }

        if (data.getRageTicks() > 0) {
            data.setRageTicks(data.getRageTicks() - 1);
            if (data.getRageTicks() == 0) {
                ClassAttributeManager.applyAttributes(player);
                player.displayClientMessage(
                        Component.translatable("msg.astralclasses.rage_ended").withStyle(ChatFormatting.GRAY),
                        true
                );
            }
            dirty = true;
        }

        if (player.tickCount % 20 == 0) {
            float maxMana = data.getMaxMana();
            if (maxMana > 0 && data.getMana() < maxMana) {
                float regen = data.getRpgClass().getBaseManaRegenPerSecond();
                if (data.getArchetype() == RpgArchetype.RUNIC_SHAMAN || data.getArchetype() == RpgArchetype.MYSTIC_ARCHER) {
                    regen = Math.max(regen, 0.35f);
                }

                float regenMult = 1.0f
                        + data.getSkillRank("wiz_regen") * 0.25f
                        + data.getSkillRank("archivist_pool") * 0.15f
                        + data.getSkillRank("archer_mana") * 0.20f
                        + data.getSkillRank("shaman_mana") * 0.25f
                        + data.getSkillRank("star_mana") * 0.20f;
                if (data.getArchetype() == RpgArchetype.ARCHIVIST) {
                    regenMult += 0.35f;
                }
                if (data.getRpgClass() == RpgClass.STARCALLER && ClassAbilityHandler.isNightUnderSky(player)) {
                    regenMult *= 1.6f;
                }

                data.addMana(regen * regenMult);
                dirty = true;
            }

            if (data.getArchetype() == RpgArchetype.TWILIGHT_MIMIC) {
                int light = player.level().getMaxLocalRawBrightness(player.blockPosition());
                if (light <= 7) {
                    player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 260, 0, true, false));
                }
            }

            if (data.getArchetype() == RpgArchetype.BARRIER_WARDEN) {
                int aegisRank = data.getSkillRank("warden_aegis");
                int interval = Math.max(120, 240 - aegisRank * 30);
                float maxShield = 4.0f + aegisRank * 2.0f;
                if (player.tickCount % interval == 0 && player.getAbsorptionAmount() < maxShield && data.consumeMana(10.0f)) {
                    player.setAbsorptionAmount(Math.min(maxShield, player.getAbsorptionAmount() + 2.0f));
                    dirty = true;
                }
            }
        }

        if (dirty && (player.tickCount % 10 == 0 || data.getRageTicks() == 0 || data.getAbilityCooldownTicks() == 0)) {
            ModNetworking.syncToPlayer(player, false);
        }
    }

    @SubscribeEvent
    public void onLivingDamagePre(LivingDamageEvent.Pre event) {
        DamageSource source = event.getSource();
        LivingEntity victim = event.getEntity();

        // A. Игрок АТАКУЕТ
        if (source.getEntity() instanceof ServerPlayer attacker) {
            PlayerClassData data = attacker.getData(ModAttachments.PLAYER_CLASS_DATA);
            float damage = event.getNewDamage();

            if (data.getRpgClass() == RpgClass.WARRIOR) {
                if (source.getDirectEntity() instanceof AbstractArrow) {
                    float mult = (data.getArchetype() == RpgArchetype.MYSTIC_ARCHER) ? 1.35f : 1.20f;
                    mult += data.getSkillRank("war_bow") * 0.10f;
                    mult += data.getSkillRank("archer_pierce") * 0.12f;
                    damage *= mult;
                    if (data.getArchetype() == RpgArchetype.MYSTIC_ARCHER) {
                        int slowAmp = 1 + (data.getSkillRank("archer_pierce") >= 2 ? 1 : 0);
                        victim.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60 + data.getSkillRank("archer_pierce") * 20, slowAmp));
                    }
                } else if (attacker.getMainHandItem().getItem() instanceof SwordItem) {
                    damage *= (1.20f + data.getSkillRank("war_blade") * 0.10f);
                }

                int critRank = data.getSkillRank("war_crit");
                if (critRank > 0 && source.getDirectEntity() == attacker
                        && attacker.fallDistance > 0.0f && !attacker.onGround()) {
                    damage *= (1.0f + critRank * 0.15f);
                }
            }

            if (data.getRpgClass() == RpgClass.BARBARIAN && data.isRaging()) {
                int leechRank = data.getSkillRank("barb_lifesteal");
                if (leechRank > 0 && source.getDirectEntity() == attacker) {
                    attacker.heal(Math.min(4.0f, damage * (leechRank * 0.08f)));
                }
            }

            // Громобой: процедурная фрактальная молния + разряд при ударе
            if (data.getArchetype() == RpgArchetype.STORMCALLER && source.getDirectEntity() == attacker) {
                float chance = 0.25f + data.getSkillRank("storm_chance") * 0.10f;
                if (attacker.getRandom().nextFloat() < chance) {
                    ServerLevel level = attacker.serverLevel();
                    ModNetworking.spawnVfx(victim, VfxType.LIGHTNING_BOLT,
                            victim.position().add(0, 14.0, 0), victim.position().add(0, 0.6, 0),
                            0x38BDF8, 0xFFFFFF, 1.7f, 18);
                    LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(level);
                    if (bolt != null) {
                        bolt.moveTo(victim.position());
                        bolt.setCause(attacker);
                        level.addFreshEntity(bolt);
                    }
                }
            }

            if (data.getRpgClass() == RpgClass.STARCALLER) {
                int skyRank = data.getSkillRank("star_sky");
                if (ClassAbilityHandler.isNightUnderSky(attacker)) {
                    damage *= (1.20f + skyRank * 0.10f);
                } else if (skyRank > 0) {
                    damage *= (1.0f + skyRank * 0.05f);
                }

                if (data.getArchetype() == RpgArchetype.TWILIGHT_MIMIC) {
                    float leechPct = 0.15f + data.getSkillRank("twilight_leech") * 0.05f;
                    attacker.heal(Math.min(4.5f, damage * leechPct));
                } else if (data.getArchetype() == RpgArchetype.ECLIPSE_WEAVER) {
                    int mastery = data.getSkillRank("eclipse_mastery");
                    if (data.isEclipseSolarStance()) {
                        victim.igniteForSeconds(4.0f + mastery);
                        damage *= (1.15f + mastery * 0.06f);
                    } else {
                        victim.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60 + mastery * 20, mastery >= 2 ? 1 : 0));
                    }
                }
            }

            // Ледяной раскол (Shatter): сильный удар по замороженному в кристалле врагу разбивает лёд с бонусным уроном!
            if (IceFreezeManager.isFrozen(victim) && !source.is(DamageTypeTags.IS_FREEZING)) {
                damage = IceFreezeManager.tryTriggerShatter(victim, damage);
            }

            event.setNewDamage(damage);
        }

        // B. Игрок ЗАЩИЩАЕТСЯ
        if (victim instanceof ServerPlayer defender) {
            PlayerClassData data = defender.getData(ModAttachments.PLAYER_CLASS_DATA);

            if (data.getArchetype() == RpgArchetype.STORMCALLER && source.is(DamageTypeTags.IS_LIGHTNING)) {
                event.setNewDamage(0.0f);
                return;
            }

            if (data.getRpgClass() == RpgClass.BARBARIAN && data.isRaging()) {
                event.setNewDamage(event.getNewDamage() * 0.80f);
            }

            int shieldRank = data.getSkillRank("wiz_shield");
            if (shieldRank > 0 && event.getNewDamage() > 0.5f && data.getMana() > 5.0f) {
                float absorbPct = shieldRank * 0.12f;
                float absorbed = event.getNewDamage() * absorbPct;
                float manaNeeded = absorbed * 2.2f;
                if (data.consumeMana(manaNeeded)) {
                    event.setNewDamage(Math.max(0.0f, event.getNewDamage() - absorbed));
                    SpellVfxHelper.ring(defender.serverLevel(), defender.position().add(0, 1.0, 0), 1.0, 12,
                            SpellVfxHelper.dust(0x22D3EE, 1.1f));
                }
            }

            if (data.getArchetype() == RpgArchetype.ECLIPSE_WEAVER && !data.isEclipseSolarStance()) {
                if (source.getEntity() instanceof LivingEntity attacker) {
                    attacker.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 1));
                }
            }
        }
    }

    @SubscribeEvent
    public void onShieldBlock(LivingShieldBlockEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        PlayerClassData data = player.getData(ModAttachments.PLAYER_CLASS_DATA);
        if (data.getRpgClass() == RpgClass.WARRIOR) {
            float wearMult = Math.max(0.2f, 0.5f - data.getSkillRank("war_shield") * 0.15f);
            event.setShieldDamage(event.shieldDamage() * wearMult);

            if (data.getArchetype() == RpgArchetype.BLADE_MASTER) {
                Entity direct = event.getDamageSource().getDirectEntity();
                if (direct instanceof LivingEntity attacker && attacker != player) {
                    float reflectPct = 0.35f + data.getSkillRank("blade_thorns") * 0.20f;
                    float reflect = Math.max(2.0f, event.getOriginalBlockedDamage() * reflectPct);
                    attacker.hurt(player.damageSources().thorns(player), reflect);
                }
            }
        }
    }
}
