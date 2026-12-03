package com.astralclasses.events;

import com.astralclasses.data.ModAttachments;
import com.astralclasses.data.PlayerClassData;
import com.astralclasses.data.RpgArchetype;
import com.astralclasses.data.RpgClass;
import com.astralclasses.logic.ClassAbilityHandler;
import com.astralclasses.logic.ClassAttributeManager;
import com.astralclasses.network.ModNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.SwordItem;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingShieldBlockEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerXpEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

public class ClassGameEvents {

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
    public void onLevelChange(PlayerXpEvent.LevelChange event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            int newLevel = player.experienceLevel + event.getLevels();
            PlayerClassData data = player.getData(ModAttachments.PLAYER_CLASS_DATA);
            if (data.hasClass() && !data.hasArchetype()
                    && player.experienceLevel < RpgArchetype.UNLOCK_LEVEL
                    && newLevel >= RpgArchetype.UNLOCK_LEVEL) {
                player.sendSystemMessage(
                        Component.translatable("msg.astralclasses.archetype_unlocked")
                                .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD)
                );
            }
        }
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

        // 1. Cooldown tick
        if (data.getAbilityCooldownTicks() > 0) {
            data.setAbilityCooldownTicks(data.getAbilityCooldownTicks() - 1);
            dirty = true;
        }

        // 2. Barbarian Rage tick
        if (data.getRageTicks() > 0) {
            data.setRageTicks(data.getRageTicks() - 1);
            if (data.getRageTicks() == 0) {
                ClassAttributeManager.applyAttributes(player); // Shrinks Giant back to 1.0x
                player.displayClientMessage(
                        Component.translatable("msg.astralclasses.rage_ended").withStyle(ChatFormatting.GRAY),
                        true
                );
            }
            dirty = true;
        }

        // 3. Once per second: Mana regeneration & subtle passives
        if (player.tickCount % 20 == 0) {
            float maxMana = data.getMaxMana();
            if (maxMana > 0 && data.getMana() < maxMana) {
                float regen = data.getRpgClass().getBaseManaRegenPerSecond();
                if (data.getArchetype() == RpgArchetype.ARCHIVIST) {
                    regen *= 1.35f;
                } else if (data.getArchetype() == RpgArchetype.RUNIC_SHAMAN || data.getArchetype() == RpgArchetype.MYSTIC_ARCHER) {
                    regen = Math.max(regen, 0.30f);
                }
                if (data.getRpgClass() == RpgClass.STARCALLER && ClassAbilityHandler.isNightUnderSky(player)) {
                    regen *= 1.6f; // Starcaller recovers mana much faster under night sky
                }
                data.addMana(regen);
                dirty = true;
            }

            // Twilight Spirit Mimic passive: night vision in darkness
            if (data.getArchetype() == RpgArchetype.TWILIGHT_MIMIC) {
                int light = player.level().getMaxLocalRawBrightness(player.blockPosition());
                if (light <= 7) {
                    player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 260, 0, true, false));
                }
            }

            // Barrier Warden passive: small regenerating magic barrier every 12 seconds
            if (data.getArchetype() == RpgArchetype.BARRIER_WARDEN && player.tickCount % 240 == 0) {
                if (player.getAbsorptionAmount() < 4.0f && data.consumeMana(10.0f)) {
                    player.setAbsorptionAmount(Math.min(4.0f, player.getAbsorptionAmount() + 2.0f));
                    dirty = true;
                }
            }
        }

        // Sync periodically (every 10 ticks when active values change) to avoid packet spam
        if (dirty && (player.tickCount % 10 == 0 || data.getRageTicks() == 0 || data.getAbilityCooldownTicks() == 0)) {
            ModNetworking.syncToPlayer(player, false);
        }
    }

    @SubscribeEvent
    public void onLivingDamagePre(LivingDamageEvent.Pre event) {
        DamageSource source = event.getSource();
        LivingEntity victim = event.getEntity();

        // A. Player as ATTACKER
        if (source.getEntity() instanceof ServerPlayer attacker) {
            PlayerClassData data = attacker.getData(ModAttachments.PLAYER_CLASS_DATA);
            float damage = event.getNewDamage();

            // Warrior bonuses: swords & bows
            if (data.getRpgClass() == RpgClass.WARRIOR) {
                if (source.getDirectEntity() instanceof AbstractArrow) {
                    float mult = (data.getArchetype() == RpgArchetype.MYSTIC_ARCHER) ? 1.35f : 1.20f;
                    damage *= mult;
                    if (data.getArchetype() == RpgArchetype.MYSTIC_ARCHER) {
                        victim.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 1));
                    }
                } else if (attacker.getMainHandItem().getItem() instanceof SwordItem) {
                    damage *= 1.20f;
                }
            }

            // Stormcaller: 25% chance to call lightning on melee hit
            if (data.getArchetype() == RpgArchetype.STORMCALLER
                    && source.getDirectEntity() == attacker
                    && attacker.getRandom().nextFloat() < 0.25f) {
                ServerLevel level = attacker.serverLevel();
                LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(level);
                if (bolt != null) {
                    bolt.moveTo(victim.position());
                    bolt.setCause(attacker);
                    level.addFreshEntity(bolt);
                }
            }

            // Starcaller bonuses
            if (data.getRpgClass() == RpgClass.STARCALLER) {
                if (ClassAbilityHandler.isNightUnderSky(attacker)) {
                    damage *= 1.20f;
                }
                if (data.getArchetype() == RpgArchetype.TWILIGHT_MIMIC) {
                    attacker.heal(Math.min(3.0f, damage * 0.15f)); // 15% lifesteal
                } else if (data.getArchetype() == RpgArchetype.ECLIPSE_WEAVER) {
                    if (data.isEclipseSolarStance()) {
                        victim.igniteForSeconds(4.0f);
                        damage *= 1.15f;
                    } else {
                        victim.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 0));
                    }
                }
            }

            event.setNewDamage(damage);
        }

        // B. Player as DEFENDER
        if (victim instanceof ServerPlayer defender) {
            PlayerClassData data = defender.getData(ModAttachments.PLAYER_CLASS_DATA);

            // Stormcaller immunity to lightning damage
            if (data.getArchetype() == RpgArchetype.STORMCALLER && source.is(DamageTypeTags.IS_LIGHTNING)) {
                event.setNewDamage(0.0f);
                return;
            }

            // Barbarian Rage damage reduction
            if (data.getRpgClass() == RpgClass.BARBARIAN && data.isRaging()) {
                event.setNewDamage(event.getNewDamage() * 0.80f);
            }

            // Eclipse Weaver Lunar stance slows melee attackers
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
            // Warriors take half durability wear on shields
            event.setShieldDamage(event.shieldDamage() * 0.5f);

            // Blade Master reflects 35% of blocked melee damage back to attacker
            if (data.getArchetype() == RpgArchetype.BLADE_MASTER) {
                Entity direct = event.getDamageSource().getDirectEntity();
                if (direct instanceof LivingEntity attacker && attacker != player) {
                    float reflect = Math.max(1.5f, event.getOriginalBlockedDamage() * 0.35f);
                    attacker.hurt(player.damageSources().thorns(player), reflect);
                }
            }
        }
    }
}
