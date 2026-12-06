package com.astralclasses.logic;

import com.astralclasses.network.ModNetworking;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;

public class IceFreezeManager {
    private static final Map<UUID, FrozenEntry> FROZEN = new HashMap<>();

    private static final class FrozenEntry {
        final ServerLevel level;
        int remainingTicks;
        int elapsedTicks;

        FrozenEntry(ServerLevel level, int remainingTicks) {
            this.level = level;
            this.remainingTicks = remainingTicks;
            this.elapsedTicks = 0;
        }
    }

    /**
     * Замораживает цель в 3D ледяной глыбе на durationTicks тиков.
     */
    public static void freezeEntity(LivingEntity target, int durationTicks) {
        if (!(target.level() instanceof ServerLevel level) || !target.isAlive()) {
            return;
        }
        FROZEN.put(target.getUUID(), new FrozenEntry(level, durationTicks));
        target.setTicksFrozen(Math.max(target.getTicksFrozen(), durationTicks + 80));
        target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, durationTicks, 6, false, false));
        target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, durationTicks, 2, false, false));
        target.setDeltaMovement(Vec3.ZERO);
        target.hurtMarked = true;
        if (target instanceof Mob mob) {
            mob.getNavigation().stop();
        }

        level.playSound(null, target.blockPosition(), SoundEvents.GLASS_PLACE, SoundSource.PLAYERS, 0.9f, 1.35f);
        level.sendParticles(ParticleTypes.SNOWFLAKE, target.getX(), target.getY() + target.getBbHeight() * 0.5, target.getZ(),
                18, target.getBbWidth() * 0.5, target.getBbHeight() * 0.4, target.getBbWidth() * 0.5, 0.04);
        ModNetworking.syncFreeze(target, durationTicks, false);
    }

    public static boolean isFrozen(LivingEntity entity) {
        return FROZEN.containsKey(entity.getUUID());
    }

    /**
     * Если по замороженному врагу нанести сильный удар (после 10 тиков заморозки),
     * лёд эффектно раскалывается и наносит бонусный урон!
     */
    public static float tryTriggerShatter(LivingEntity target, float incomingDamage) {
        FrozenEntry entry = FROZEN.get(target.getUUID());
        if (entry == null || entry.elapsedTicks < 10 || incomingDamage < 3.5f) {
            return incomingDamage;
        }
        shatterNow(target, entry.level);
        float bonus = Math.min(10.0f, incomingDamage * 0.45f + 2.5f);
        return incomingDamage + bonus;
    }

    public static void shatterNow(LivingEntity target, ServerLevel level) {
        FROZEN.remove(target.getUUID());
        target.removeEffect(MobEffects.MOVEMENT_SLOWDOWN);
        level.playSound(null, target.blockPosition(), SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 1.15f, 1.15f);
        Vec3 center = target.position().add(0, target.getBbHeight() * 0.5, 0);
        ModNetworking.syncFreeze(target, 0, true);
        ModNetworking.spawnVfx(target, VfxType.ICE_SHATTER, center, center,
                0x67E8F9, 0xE0F2FE, Math.max(1.2f, target.getBbWidth() * 1.6f), 26);
    }

    public static void tick(MinecraftServer server) {
        if (FROZEN.isEmpty()) {
            return;
        }
        Iterator<Map.Entry<UUID, FrozenEntry>> it = FROZEN.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<UUID, FrozenEntry> mapEntry = it.next();
            FrozenEntry entry = mapEntry.getValue();
            Entity raw = entry.level.getEntity(mapEntry.getKey());
            if (!(raw instanceof LivingEntity target) || !target.isAlive()) {
                it.remove();
                continue;
            }

            entry.elapsedTicks++;
            entry.remainingTicks--;

            // Удерживаем замороженного моба на месте внутри кристалла
            Vec3 motion = target.getDeltaMovement();
            double downY = target.onGround() ? 0.0 : Math.min(0.0, motion.y);
            target.setDeltaMovement(0.0, downY, 0.0);
            target.hurtMarked = true;
            if (target instanceof Mob mob) {
                mob.getNavigation().stop();
            }
            if (target.getTicksFrozen() < 150) {
                target.setTicksFrozen(180);
            }

            if (entry.remainingTicks <= 0) {
                it.remove();
                entry.level.playSound(null, target.blockPosition(), SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 0.9f, 1.3f);
                Vec3 center = target.position().add(0, target.getBbHeight() * 0.5, 0);
                ModNetworking.syncFreeze(target, 0, true);
                ModNetworking.spawnVfx(target, VfxType.ICE_SHATTER, center, center,
                        0x67E8F9, 0xECFEFF, Math.max(1.1f, target.getBbWidth() * 1.4f), 22);
            }
        }
    }
}
