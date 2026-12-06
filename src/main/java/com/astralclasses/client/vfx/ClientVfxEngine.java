package com.astralclasses.client.vfx;

import com.astralclasses.AstralClassesMod;
import com.astralclasses.logic.VfxType;
import com.astralclasses.network.FreezeEntityPayload;
import com.astralclasses.network.SpawnVfxPayload;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.RenderLivingEvent;
import org.joml.Matrix4f;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Random;

@EventBusSubscriber(modid = AstralClassesMod.MOD_ID, bus = EventBusSubscriber.Bus.GAME, value = Dist.CLIENT)
public class ClientVfxEngine {
    private static final Logger LOGGER = LoggerFactory.getLogger(ClientVfxEngine.class);

    private static final List<ActiveVfx> ACTIVE_VFX = new ArrayList<>();
    private static final Map<Integer, FrozenVisual> FROZEN_ENTITIES = new HashMap<>();

    private static final class ActiveVfx {
        final VfxType type;
        final Vec3 origin;
        final Vec3 target;
        final int primaryColor;
        final int secondaryColor;
        final float radius;
        final int maxTicks;
        final long seed;
        int ageTicks = 0;

        ActiveVfx(SpawnVfxPayload p) {
            this.type = p.vfxType();
            this.origin = p.origin();
            this.target = p.target();
            this.primaryColor = p.primaryColor();
            this.secondaryColor = p.secondaryColor();
            this.radius = p.radius();
            this.maxTicks = Math.max(4, p.durationTicks());
            this.seed = p.seed();
        }

        boolean usesStonePass() {
            return type == VfxType.EARTH_SLAM;
        }

        boolean usesIcePass() {
            return type == VfxType.FROST_NOVA || type == VfxType.ICE_SHATTER || type == VfxType.ENERGY_DOME;
        }

        boolean usesCloudPass() {
            return type == VfxType.EARTH_SLAM
                    || type == VfxType.FLAME_NOVA
                    || type == VfxType.WIND_VORTEX
                    || type == VfxType.SLASH_ARC
                    || type == VfxType.CELESTIAL_BEAM
                    || type == VfxType.FROST_NOVA;
        }

        boolean usesFirePass() {
            return type == VfxType.FLAME_NOVA;
        }
    }

    private static final class FrozenVisual {
        int remainingTicks;
        final int maxTicks;
        final long seed;
        final float lockedYRot;
        final float lockedXRot;
        final float lockedYHeadRot;
        final float lockedYBodyRot;

        boolean poseCaptured = false;
        int frozenTickCount = 0;
        int savedTickCount = 0;
        boolean tickCountSwapped = false;

        FrozenVisual(int ticks, long seed, float yRot, float xRot, float yHeadRot, float yBodyRot) {
            this.remainingTicks = ticks;
            this.maxTicks = Math.max(1, ticks);
            this.seed = seed;
            this.lockedYRot = yRot;
            this.lockedXRot = xRot;
            this.lockedYHeadRot = yHeadRot;
            this.lockedYBodyRot = yBodyRot;
        }
    }

    public static void addVfx(SpawnVfxPayload payload) {
        if (ACTIVE_VFX.size() > 160) {
            ACTIVE_VFX.remove(0);
        }
        ACTIVE_VFX.add(new ActiveVfx(payload));
    }

    public static void handleFreeze(FreezeEntityPayload payload) {
        if (payload.durationTicks() <= 0) {
            FROZEN_ENTITIES.remove(payload.entityId());
        } else {
            FrozenVisual existing = FROZEN_ENTITIES.get(payload.entityId());
            if (existing != null) {
                existing.remainingTicks = Math.max(existing.remainingTicks, payload.durationTicks());
            } else {
                FROZEN_ENTITIES.put(payload.entityId(), new FrozenVisual(
                        payload.durationTicks(),
                        payload.entityId() * 341873128712L,
                        payload.lockedYRot(),
                        payload.lockedXRot(),
                        payload.lockedYHeadRot(),
                        payload.lockedYBodyRot()
                ));
            }
        }
    }

    private static void lockClientEntityPose(LivingEntity entity, FrozenVisual fv) {
        entity.setYRot(fv.lockedYRot);
        entity.yRotO = fv.lockedYRot;
        entity.setXRot(fv.lockedXRot);
        entity.xRotO = fv.lockedXRot;
        entity.setYHeadRot(fv.lockedYHeadRot);
        entity.yHeadRotO = fv.lockedYHeadRot;
        entity.setYBodyRot(fv.lockedYBodyRot);
        entity.yBodyRotO = fv.lockedYBodyRot;
        entity.walkAnimation.setSpeed(0.0f);
        entity.attackAnim = 0.0f;
        entity.oAttackAnim = 0.0f;
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            ACTIVE_VFX.clear();
            FROZEN_ENTITIES.clear();
            return;
        }
        if (mc.isPaused()) {
            return;
        }

        Iterator<ActiveVfx> it = ACTIVE_VFX.iterator();
        while (it.hasNext()) {
            ActiveVfx vfx = it.next();
            vfx.ageTicks++;
            if (vfx.ageTicks >= vfx.maxTicks) {
                it.remove();
            }
        }

        Iterator<Map.Entry<Integer, FrozenVisual>> fit = FROZEN_ENTITIES.entrySet().iterator();
        while (fit.hasNext()) {
            Map.Entry<Integer, FrozenVisual> entry = fit.next();
            FrozenVisual fv = entry.getValue();
            fv.remainingTicks--;

            Entity raw = mc.level.getEntity(entry.getKey());
            if (raw instanceof LivingEntity living && living.isAlive()) {
                if (!fv.poseCaptured) {
                    fv.frozenTickCount = living.tickCount;
                    fv.poseCaptured = true;
                }
                lockClientEntityPose(living, fv);
            }

            if (fv.remainingTicks <= 0) {
                fit.remove();
            }
        }
    }

    /**
     * Замораживает позу, поворот головы, ходьбу и даже idle-анимацию (tickCount) прямо перед рендером моба!
     */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onRenderLivingPre(RenderLivingEvent.Pre<?, ?> event) {
        LivingEntity entity = event.getEntity();
        FrozenVisual fv = FROZEN_ENTITIES.get(entity.getId());
        if (fv == null || !entity.isAlive()) {
            return;
        }
        if (!fv.poseCaptured) {
            fv.frozenTickCount = entity.tickCount;
            fv.poseCaptured = true;
        }
        lockClientEntityPose(entity, fv);
        fv.savedTickCount = entity.tickCount;
        entity.tickCount = fv.frozenTickCount;
        fv.tickCountSwapped = true;
    }

    /**
     * Восстанавливает tickCount и рендерит 3D ледяную тюрьму с шейдером Френеля вокруг неподвижного моба.
     */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onRenderLivingPost(RenderLivingEvent.Post<?, ?> event) {
        LivingEntity entity = event.getEntity();
        FrozenVisual fv = FROZEN_ENTITIES.get(entity.getId());
        if (fv == null) {
            return;
        }

        if (fv.tickCountSwapped) {
            entity.tickCount = fv.savedTickCount;
            fv.tickCountSwapped = false;
        }

        float fadeIn = Math.min(1.0f, (fv.maxTicks - fv.remainingTicks + event.getPartialTick()) / 6.0f);
        float fadeOut = Math.min(1.0f, fv.remainingTicks / 10.0f);
        float alpha = Math.min(fadeIn, fadeOut) * 0.92f;
        if (alpha <= 0.02f) {
            return;
        }

        PoseStack poseStack = event.getPoseStack();
        poseStack.pushPose();
        try {
            Matrix4f mat = poseStack.last().pose();
            VertexConsumer iceVc = event.getMultiBufferSource().getBuffer(AstralRenderTypes.ICE_CRYSTAL);
            VfxGeometry.drawEntityIcePrison(iceVc, mat, entity.getBbWidth(), entity.getBbHeight(), alpha, fv.seed);
        } catch (Exception e) {
            LOGGER.error("Error rendering ice prison VFX", e);
        } finally {
            poseStack.popPose();
        }
    }

    /**
     * 5-проходный потоковый рендер 3D шейдерных эффектов (каждый RenderType строго открывается и закрывается отдельно!).
     */
    @SubscribeEvent
    public static void onRenderLevelStage(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES || ACTIVE_VFX.isEmpty()) {
            return;
        }

        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            return;
        }

        float partialTick = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        Vec3 cam = event.getCamera().getPosition();

        PoseStack poseStack = event.getPoseStack();
        poseStack.pushPose();
        try {
            poseStack.translate(-cam.x, -cam.y, -cam.z);
            Matrix4f mat = poseStack.last().pose();
            MultiBufferSource.BufferSource bufferSource = mc.renderBuffers().bufferSource();

            boolean hasStone = false, hasIce = false, hasCloud = false, hasFire = false;
            for (ActiveVfx vfx : ACTIVE_VFX) {
                if (vfx.usesStonePass()) hasStone = true;
                if (vfx.usesIcePass()) hasIce = true;
                if (vfx.usesCloudPass()) hasCloud = true;
                if (vfx.usesFirePass()) hasFire = true;
            }

            // ПРОХОД 1: Твёрдые 3D каменные глыбы и валуны (STONE_SOLID)
            if (hasStone) {
                VertexConsumer stoneVc = bufferSource.getBuffer(AstralRenderTypes.STONE_SOLID);
                for (ActiveVfx vfx : ACTIVE_VFX) {
                    if (!vfx.usesStonePass()) continue;
                    float age = vfx.ageTicks + partialTick;
                    float p = Math.max(0f, Math.min(1f, age / vfx.maxTicks));
                    renderEarthSlamStone(stoneVc, mat, vfx, p, age / 20.0);
                }
                bufferSource.endBatch(AstralRenderTypes.STONE_SOLID);
            }

            // ПРОХОД 2: Полупрозрачный 3D лёд и купола с Френелем (ICE_CRYSTAL)
            if (hasIce) {
                VertexConsumer iceVc = bufferSource.getBuffer(AstralRenderTypes.ICE_CRYSTAL);
                for (ActiveVfx vfx : ACTIVE_VFX) {
                    if (!vfx.usesIcePass()) continue;
                    float age = vfx.ageTicks + partialTick;
                    float p = Math.max(0f, Math.min(1f, age / vfx.maxTicks));
                    double t = age / 20.0;
                    switch (vfx.type) {
                        case FROST_NOVA -> renderFrostNovaIce(iceVc, mat, vfx, p);
                        case ICE_SHATTER -> renderIceShatterIce(iceVc, mat, vfx, p, t);
                        case ENERGY_DOME -> renderEnergyDomeIce(iceVc, mat, vfx, p);
                        default -> {}
                    }
                }
                bufferSource.endBatch(AstralRenderTypes.ICE_CRYSTAL);
            }

            // ПРОХОД 3: Объёмные пылевые облака, густой дым и потоки ветра (CLOUD_VOLUMETRIC)
            if (hasCloud) {
                VertexConsumer cloudVc = bufferSource.getBuffer(AstralRenderTypes.CLOUD_VOLUMETRIC);
                for (ActiveVfx vfx : ACTIVE_VFX) {
                    if (!vfx.usesCloudPass()) continue;
                    float age = vfx.ageTicks + partialTick;
                    float p = Math.max(0f, Math.min(1f, age / vfx.maxTicks));
                    double t = age / 20.0;
                    switch (vfx.type) {
                        case EARTH_SLAM -> renderEarthSlamClouds(cloudVc, mat, cam, vfx, p, t);
                        case FLAME_NOVA -> renderFlameNovaSmoke(cloudVc, mat, cam, vfx, p, t);
                        case WIND_VORTEX -> renderWindVortexClouds(cloudVc, mat, cam, vfx, p, t);
                        case SLASH_ARC -> renderSlashMist(cloudVc, mat, cam, vfx, p, t);
                        case CELESTIAL_BEAM -> renderCelestialImpactClouds(cloudVc, mat, cam, vfx, p, t);
                        case FROST_NOVA -> renderFrostMistClouds(cloudVc, mat, cam, vfx, p, t);
                        default -> {}
                    }
                }
                bufferSource.endBatch(AstralRenderTypes.CLOUD_VOLUMETRIC);
            }

            // ПРОХОД 4: Ревущее объёмное пламя (FIRE_VOLUMETRIC)
            if (hasFire) {
                VertexConsumer fireVc = bufferSource.getBuffer(AstralRenderTypes.FIRE_VOLUMETRIC);
                for (ActiveVfx vfx : ACTIVE_VFX) {
                    if (!vfx.usesFirePass()) continue;
                    float age = vfx.ageTicks + partialTick;
                    float p = Math.max(0f, Math.min(1f, age / vfx.maxTicks));
                    renderFlameNovaFire(fireVc, mat, vfx, p, age / 20.0);
                }
                bufferSource.endBatch(AstralRenderTypes.FIRE_VOLUMETRIC);
            }

            // ПРОХОД 5: Аддитивная светящаяся энергия (ENERGY_ADDITIVE)
            VertexConsumer energyVc = bufferSource.getBuffer(AstralRenderTypes.ENERGY_ADDITIVE);
            for (ActiveVfx vfx : ACTIVE_VFX) {
                float age = vfx.ageTicks + partialTick;
                float p = Math.max(0f, Math.min(1f, age / vfx.maxTicks));
                double t = age / 20.0;

                switch (vfx.type) {
                    case LIGHTNING_BOLT -> renderLightningBolt(energyVc, mat, vfx, p);
                    case LIGHTNING_STORM_RING -> renderLightningStormRing(energyVc, mat, vfx, p, t);
                    case FROST_NOVA -> renderFrostNovaEnergy(energyVc, mat, vfx, p, t);
                    case ICE_SHATTER -> renderIceShatterEnergy(energyVc, mat, vfx, p, t);
                    case FLAME_NOVA -> renderFlameNovaEnergy(energyVc, mat, vfx, p, t);
                    case EARTH_SLAM -> renderEarthSlamEnergy(energyVc, mat, vfx, p, t);
                    case ARCANE_MANDALA -> renderArcaneMandala(energyVc, mat, vfx, p, t);
                    case CELESTIAL_BEAM -> renderCelestialBeam(energyVc, mat, vfx, p, t);
                    case ENERGY_DOME -> renderEnergyDomeEnergy(energyVc, mat, vfx, p, t);
                    case SLASH_ARC -> renderSlashArc(energyVc, mat, vfx, p);
                    case ENERGY_STREAM -> renderEnergyStream(energyVc, mat, vfx, p, t);
                    case WIND_VORTEX -> renderWindVortexEnergy(energyVc, mat, vfx, p, t);
                }
            }
            bufferSource.endBatch(AstralRenderTypes.ENERGY_ADDITIVE);
        } catch (Exception e) {
            LOGGER.error("Error rendering Astral Classes VFX", e);
        } finally {
            poseStack.popPose();
        }
    }

    // ==================== UPGRADED FIRE (VOLUMETRIC ROARING FLAMES + SMOKE) ====================

    private static void renderFlameNovaSmoke(VertexConsumer cloudVc, Matrix4f mat, Vec3 cam, ActiveVfx vfx, float p, double t) {
        float ease = 1.0f - (1.0f - p) * (1.0f - p);
        float fade = p < 0.2f ? p / 0.2f : (1.0f - p) / 0.8f;
        Random rand = new Random(vfx.seed + 71L);

        // Густой тёмный дым и пепел, создающие контраст для яркого пламени
        int puffs = 18;
        for (int i = 0; i < puffs; i++) {
            double angle = (2.0 * Math.PI * i) / puffs + (rand.nextDouble() - 0.5) * 0.35;
            double dist = vfx.radius * (0.28 + rand.nextDouble() * 0.72) * (0.35 + 0.75 * ease);
            double rise = 0.6 + (1.6 + rand.nextDouble() * 2.6) * p;
            Vec3 pos = vfx.origin.add(Math.cos(angle) * dist, rise, Math.sin(angle) * dist);
            double size = (0.9 + rand.nextDouble() * 0.9) * (0.65 + 0.85 * p);
            int smokeColor = (i % 3 == 0) ? 0x3D261C : 0x262124;
            VfxGeometry.drawBillboardPuff(cloudVc, mat, pos, cam, size, t * (i % 2 == 0 ? 0.6 : -0.6) + i, smokeColor, fade * 0.72f);
        }
    }

    private static void renderFlameNovaFire(VertexConsumer fireVc, Matrix4f mat, ActiveVfx vfx, float p, double t) {
        float ease = 1.0f - (1.0f - p) * (1.0f - p);
        float open = Math.min(1.0f, p * 4.5f);
        float alpha = (1.0f - p * p);
        double curR = Math.max(0.5, vfx.radius * ease);

        // 1. Расширяющаяся ревущая стена языков пламени
        VfxGeometry.drawFlameWallRing(fireVc, mat, vfx.origin.add(0, -0.05, 0),
                curR * 0.78, curR * 1.12, 2.4 + (1.0 - p) * 1.8, 16, t * 1.3, vfx.primaryColor, alpha * 0.95f);

        // 2. Внутреннее более высокое кольцо огня (вращается навстречу)
        VfxGeometry.drawFlameWallRing(fireVc, mat, vfx.origin.add(0, -0.05, 0),
                curR * 0.42, curR * 0.68, 3.2 + (1.0 - p) * 2.2, 12, -t * 1.8, vfx.secondaryColor, alpha * 0.90f);

        // 3. 20 отдельных 3D языков пламени разной высоты и наклона, вырывающихся из земли
        Random rand = new Random(vfx.seed);
        for (int i = 0; i < 20; i++) {
            double angle = (2.0 * Math.PI * i) / 20.0 + (rand.nextDouble() - 0.5) * 0.25;
            double dist = vfx.radius * (0.20 + rand.nextDouble() * 0.78) * (0.30 + 0.75 * ease);
            Vec3 base = vfx.origin.add(Math.cos(angle) * dist, -0.05, Math.sin(angle) * dist);
            double tilt = 0.15 + rand.nextDouble() * 0.35;
            Vec3 dir = new Vec3(Math.cos(angle) * tilt, 1.0, Math.sin(angle) * tilt).normalize();
            double h = (2.2 + rand.nextDouble() * 2.8) * open * (1.0 - p * 0.35);
            double w = (0.55 + rand.nextDouble() * 0.45) * (1.0 - p * 0.3);
            VfxGeometry.drawFlameTongue(fireVc, mat, base, dir, h, w, angle + t * 2.0, vfx.primaryColor, alpha);
        }

        // 4. Мощный центральный огненный столб в эпицентре
        VfxGeometry.drawFlameTongue(fireVc, mat, vfx.origin, new Vec3(0, 1, 0),
                (4.6 + vfx.radius * 0.3) * open * (1.0 - p * 0.3), 1.35 * (1.0 - p * 0.4), t * 2.5, vfx.secondaryColor, alpha);

        // 5. Летящие вверх огненные искры-язычки
        for (int i = 0; i < 16; i++) {
            double a = rand.nextDouble() * Math.PI * 2.0 + t * (1.8 + (i % 3) * 0.6);
            double r = vfx.radius * (0.15 + rand.nextDouble() * 0.85) * ease;
            double y = 0.4 + p * (4.0 + rand.nextDouble() * 3.5);
            Vec3 pos = vfx.origin.add(Math.cos(a) * r, y, Math.sin(a) * r);
            VfxGeometry.drawFlameTongue(fireVc, mat, pos, new Vec3(0, 1, 0), 0.55, 0.24, a, vfx.secondaryColor, alpha * 0.9f);
        }
    }

    private static void renderFlameNovaEnergy(VertexConsumer energyVc, Matrix4f mat, ActiveVfx vfx, float p, double t) {
        float ease = 1.0f - (1.0f - p) * (1.0f - p);
        float alpha = 1.0f - p;
        double curR = Math.max(0.4, vfx.radius * ease);

        // Яркая тепловая волна по земле и раскалённое ядро
        VfxGeometry.drawFlatRing(energyVc, mat, vfx.origin.add(0, 0.12, 0),
                curR * 0.68, curR * 1.08, 40, t * 2.2, vfx.primaryColor, alpha * 0.95f);
        VfxGeometry.drawFlatRing(energyVc, mat, vfx.origin.add(0, 0.16, 0),
                curR * 0.25, curR * 0.55, 28, -t * 3.0, vfx.secondaryColor, alpha * 0.8f);
    }

    // ==================== UPGRADED HILL GIANT SLAM (STONE PILLARS + BILLOWING DUST CLOUDS) ====================

    private static void renderEarthSlamStone(VertexConsumer stoneVc, Matrix4f mat, ActiveVfx vfx, float p, double t) {
        float erupt = Math.min(1.0f, p * 6.0f);
        float easeErupt = 1.0f - (1.0f - erupt) * (1.0f - erupt);
        float sink = p > 0.68f ? (1.0f - p) / 0.32f : 1.0f;
        float scale = easeErupt * sink;

        Random rand = new Random(vfx.seed);

        // 1. Кольцо из 14 острых каменных глыб, вырывающихся из земли под углом
        int pillars = 14;
        for (int i = 0; i < pillars; i++) {
            double angle = (2.0 * Math.PI * i) / pillars + (rand.nextDouble() - 0.5) * 0.22;
            double dist = vfx.radius * (0.42 + (i % 2) * 0.36 + rand.nextDouble() * 0.16);
            Vec3 base = vfx.origin.add(Math.cos(angle) * dist, -0.15, Math.sin(angle) * dist);
            double tilt = 0.32 + rand.nextDouble() * 0.35;
            Vec3 dir = new Vec3(Math.cos(angle) * tilt, 1.0, Math.sin(angle) * tilt).normalize();
            double len = (1.7 + rand.nextDouble() * 1.8) * scale;
            double rad = (0.36 + rand.nextDouble() * 0.22) * Math.max(0.2, scale);
            int rockHex = (i % 3 == 0) ? 0x78716C : ((i % 3 == 1) ? 0x8B7355 : 0x6B6560);
            VfxGeometry.drawCrystalSpike(stoneVc, mat, base, dir, len, rad, 5, rockHex, 1.0f);
        }

        // 2. 16 летящих в воздухе 3D каменных валунов и обломков с гравитацией
        for (int i = 0; i < 16; i++) {
            double yaw = rand.nextDouble() * Math.PI * 2.0;
            double speedH = (2.4 + rand.nextDouble() * 3.8) * (vfx.radius / 6.5);
            double speedY = 4.2 + rand.nextDouble() * 4.0;
            Vec3 pos = vfx.origin.add(
                    Math.cos(yaw) * speedH * t,
                    Math.max(-0.2, 0.3 + speedY * t - 6.8 * t * t),
                    Math.sin(yaw) * speedH * t
            );
            if (pos.y < vfx.origin.y - 0.15) continue;
            double spin = t * (4.5 + i * 0.5);
            Vec3 axis = new Vec3(Math.cos(spin + i), Math.sin(spin), Math.sin(spin + i * 1.4)).normalize();
            double boulderR = (0.24 + rand.nextDouble() * 0.24) * (1.0 - p * 0.35);
            int hex = (i % 2 == 0) ? 0x7A736D : 0x9C8468;
            VfxGeometry.drawRockBoulder(stoneVc, mat, pos, axis, boulderR, hex, 1.0f);
        }
    }

    private static void renderEarthSlamClouds(VertexConsumer cloudVc, Matrix4f mat, Vec3 cam, ActiveVfx vfx, float p, double t) {
        float ease = 1.0f - (1.0f - p) * (1.0f - p) * (1.0f - p);
        float fade = p < 0.12f ? (p / 0.12f) : (1.0f - p) / 0.88f;
        Random rand = new Random(vfx.seed + 303L);

        // 1. Внешнее густое ударное кольцо пылевых облаков, катящееся по земле!
        int outerPuffs = 22;
        for (int i = 0; i < outerPuffs; i++) {
            double angle = (2.0 * Math.PI * i) / outerPuffs + (rand.nextDouble() - 0.5) * 0.18;
            double dist = vfx.radius * (0.22 + 0.92 * ease) * (0.85 + rand.nextDouble() * 0.28);
            double y = 0.55 + (0.6 + rand.nextDouble() * 1.4) * p;
            Vec3 pos = vfx.origin.add(Math.cos(angle) * dist, y, Math.sin(angle) * dist);
            double size = (0.95 + rand.nextDouble() * 0.85) * (0.55 + 0.95 * ease);
            int dustHex = (i % 3 == 0) ? 0xD6C7B2 : ((i % 3 == 1) ? 0xBFA98E : 0xA89B8C);
            VfxGeometry.drawBillboardPuff(cloudVc, mat, pos, cam, size, t * (i % 2 == 0 ? 0.9 : -0.9) + i, dustHex, fade * 0.88f);
        }

        // 2. Внутренние высокие клубы пыли и тумана вокруг эпицентра удара
        int innerPuffs = 12;
        for (int i = 0; i < innerPuffs; i++) {
            double angle = (2.0 * Math.PI * i) / innerPuffs + rand.nextDouble() * 0.4;
            double dist = vfx.radius * (0.12 + 0.45 * ease);
            double y = 0.9 + (1.6 + rand.nextDouble() * 2.2) * p;
            Vec3 pos = vfx.origin.add(Math.cos(angle) * dist, y, Math.sin(angle) * dist);
            double size = (1.1 + rand.nextDouble() * 0.9) * (0.65 + 0.8 * p);
            int dustHex = (i % 2 == 0) ? 0xCFC2B0 : 0x9E8F7B;
            VfxGeometry.drawBillboardPuff(cloudVc, mat, pos, cam, size, -t * 0.7 + i * 1.2, dustHex, fade * 0.75f);
        }
    }

    private static void renderEarthSlamEnergy(VertexConsumer energyVc, Matrix4f mat, ActiveVfx vfx, float p, double t) {
        for (int wave = 0; wave < 2; wave++) {
            float wp = Math.max(0.0f, Math.min(1.0f, p * 1.45f - wave * 0.18f));
            if (wp <= 0.0f || wp >= 1.0f) continue;
            double r = vfx.radius * (1.0 - (1.0 - wp) * (1.0 - wp));
            VfxGeometry.drawFlatRing(energyVc, mat, vfx.origin.add(0, 0.14 + wave * 0.06, 0),
                    r * 0.78, r, 36, t * (wave == 0 ? 0.8 : -0.8),
                    wave == 0 ? vfx.primaryColor : vfx.secondaryColor, (1.0f - wp) * 0.85f);
        }
    }

    // ==================== UPGRADED WIND VORTEX (SWIRLING AIR STREAMS + WIND CLOUDS) ====================

    private static void renderWindVortexClouds(VertexConsumer cloudVc, Matrix4f mat, Vec3 cam, ActiveVfx vfx, float p, double t) {
        float ease = 1.0f - (1.0f - p) * (1.0f - p);
        float fade = p < 0.15f ? p / 0.15f : (1.0f - p) / 0.85f;

        // 18 закручивающихся воздушных и пылевых облаков по спирали торнадо
        for (int i = 0; i < 18; i++) {
            double frac = (double) i / 18.0;
            double angle = frac * Math.PI * 4.0 + t * 7.5;
            double r = vfx.radius * (0.28 + 0.68 * frac) * (0.45 + 0.65 * ease);
            double y = 0.35 + frac * 2.8 + p * 0.8;
            Vec3 pos = vfx.origin.add(Math.cos(angle) * r, y, Math.sin(angle) * r);
            double size = (0.55 + frac * 0.75) * (0.7 + 0.5 * p);
            int hex = (i % 2 == 0) ? 0xE2F8FF : 0xCBD5E1;
            VfxGeometry.drawBillboardPuff(cloudVc, mat, pos, cam, size, angle, hex, fade * 0.68f);
        }
    }

    private static void renderWindVortexEnergy(VertexConsumer energyVc, Matrix4f mat, ActiveVfx vfx, float p, double t) {
        float ease = 1.0f - (1.0f - p) * (1.0f - p);
        float alpha = 1.0f - p;
        double curR = Math.max(0.6, vfx.radius * (0.45 + 0.65 * ease));

        // 3 стремительно вращающиеся ленты ветра-вихря
        for (int i = 0; i < 3; i++) {
            double phase = t * 9.5 + i * (2.0 * Math.PI / 3.0);
            VfxGeometry.drawHelixRibbon(energyVc, mat, vfx.origin.add(0, 0.25, 0),
                    curR * (0.65 + i * 0.14), 2.6 + i * 0.5, 1.6,
                    phase, 0.20 * (1.0 - p * 0.3), 26,
                    i % 2 == 0 ? vfx.primaryColor : vfx.secondaryColor, alpha * 0.92f);
        }

        // Режущие кольца давления ветра
        VfxGeometry.drawFlatRing(energyVc, mat, vfx.origin.add(0, 0.85, 0),
                curR * 0.78, curR * 1.08, 36, t * 8.0, vfx.primaryColor, alpha * 0.85f);
        VfxGeometry.drawFlatRing(energyVc, mat, vfx.origin.add(0, 1.35, 0),
                curR * 0.55, curR * 0.82, 32, -t * 10.0, vfx.secondaryColor, alpha * 0.75f);
    }

    // ==================== SLASH, CELESTIAL & FROST MIST CLOUDS ====================

    private static void renderSlashMist(VertexConsumer cloudVc, Matrix4f mat, Vec3 cam, ActiveVfx vfx, float p, double t) {
        float alpha = (1.0f - p) * 0.62f;
        Vec3 fwd = vfx.target.subtract(vfx.origin);
        fwd = new Vec3(fwd.x, 0, fwd.z);
        if (fwd.lengthSqr() < 1e-4) fwd = new Vec3(0, 0, 1);
        fwd = fwd.normalize();
        Vec3 right = new Vec3(-fwd.z, 0, fwd.x);
        double curR = vfx.radius * (0.75 + p * 0.45);

        for (int i = 0; i < 8; i++) {
            double frac = (double) i / 7.0;
            double a = (frac - 0.5) * Math.PI * 1.15;
            Vec3 dir = fwd.scale(Math.cos(a)).add(right.scale(Math.sin(a)));
            Vec3 pos = vfx.origin.add(dir.scale(curR * 0.92)).add(0, (frac - 0.5) * 0.4, 0);
            VfxGeometry.drawBillboardPuff(cloudVc, mat, pos, cam, 0.55 + p * 0.4, t * 4.0 + i, 0xE2E8F0, alpha);
        }
    }

    private static void renderCelestialImpactClouds(VertexConsumer cloudVc, Matrix4f mat, Vec3 cam, ActiveVfx vfx, float p, double t) {
        float ease = 1.0f - (1.0f - p) * (1.0f - p);
        float fade = p < 0.15f ? p / 0.15f : (1.0f - p) / 0.85f;
        Random rand = new Random(vfx.seed + 55L);
        for (int i = 0; i < 14; i++) {
            double a = (2.0 * Math.PI * i) / 14.0 + rand.nextDouble() * 0.25;
            double dist = vfx.radius * (0.35 + 0.85 * ease);
            Vec3 pos = vfx.origin.add(Math.cos(a) * dist, 0.45 + p * 1.5, Math.sin(a) * dist);
            VfxGeometry.drawBillboardPuff(cloudVc, mat, pos, cam, 0.75 + p * 0.75, t * 1.4 + i, vfx.secondaryColor, fade * 0.52f);
        }
    }

    private static void renderFrostMistClouds(VertexConsumer cloudVc, Matrix4f mat, Vec3 cam, ActiveVfx vfx, float p, double t) {
        float ease = 1.0f - (1.0f - p) * (1.0f - p);
        float fade = p < 0.15f ? p / 0.15f : (1.0f - p) / 0.85f;
        for (int i = 0; i < 14; i++) {
            double a = (2.0 * Math.PI * i) / 14.0 + t * 0.35;
            double dist = vfx.radius * (0.28 + 0.72 * ease);
            Vec3 pos = vfx.origin.add(Math.cos(a) * dist, 0.45 + p * 0.7, Math.sin(a) * dist);
            VfxGeometry.drawBillboardPuff(cloudVc, mat, pos, cam, 0.85 + p * 0.65, -t * 0.8 + i, 0xCFFAFE, fade * 0.55f);
        }
    }

    // ==================== LIGHTNING, ICE, ARCANE, CELESTIAL, DOME, SLASH ====================

    private static void renderLightningBolt(VertexConsumer energyVc, Matrix4f mat, ActiveVfx vfx, float p) {
        float alpha = (1.0f - p) * (1.0f - p * 0.3f);
        long dynamicSeed = vfx.seed + (vfx.ageTicks / 2) * 31L;
        VfxGeometry.drawProceduralLightning(energyVc, mat, vfx.origin, vfx.target,
                vfx.primaryColor, vfx.secondaryColor, Math.max(0.06f, vfx.radius * 0.08f), alpha, dynamicSeed);
        VfxGeometry.drawFlatRing(energyVc, mat, vfx.target.add(0, 0.12, 0),
                0.2 + p * 0.8, 0.6 + p * 1.8, 20, p * 4.0, vfx.primaryColor, alpha * 0.8f);
    }

    private static void renderLightningStormRing(VertexConsumer energyVc, Matrix4f mat, ActiveVfx vfx, float p, double t) {
        float easeOut = 1.0f - (1.0f - p) * (1.0f - p);
        float alpha = 1.0f - p;
        double curR = Math.max(0.4, vfx.radius * easeOut);

        VfxGeometry.drawFlatRing(energyVc, mat, vfx.origin.add(0, 0.14, 0),
                curR * 0.72, curR, 36, t * 2.4, vfx.primaryColor, alpha);
        VfxGeometry.drawArcaneMandala(energyVc, mat, vfx.origin, vfx.radius * 0.65 * Math.min(1f, p * 3f),
                t, vfx.primaryColor, vfx.secondaryColor, alpha * 0.75f);

        Random rand = new Random(vfx.seed);
        long frameSalt = (vfx.ageTicks / 2) * 97L;
        for (int i = 0; i < 7; i++) {
            double angle = (2.0 * Math.PI * i) / 7.0 + rand.nextDouble() * 0.4;
            double dist = vfx.radius * (0.55 + rand.nextDouble() * 0.55);
            Vec3 end = vfx.origin.add(Math.cos(angle) * dist, 0.4 + rand.nextDouble() * 3.8, Math.sin(angle) * dist);
            VfxGeometry.drawProceduralLightning(energyVc, mat, vfx.origin.add(0, 0.5, 0), end,
                    vfx.primaryColor, vfx.secondaryColor, 0.11f, alpha * 0.95f, vfx.seed + i * 13L + frameSalt);
        }
    }

    private static void renderFrostNovaIce(VertexConsumer iceVc, Matrix4f mat, ActiveVfx vfx, float p) {
        float fadeOut = p > 0.72f ? (1.0f - p) / 0.28f : 1.0f;
        float grow = Math.min(1.0f, p * 4.5f);

        Random rand = new Random(vfx.seed);
        int spikes = 14;
        for (int i = 0; i < spikes; i++) {
            double angle = (2.0 * Math.PI * i) / spikes + (rand.nextDouble() - 0.5) * 0.2;
            double dist = vfx.radius * (0.35 + (i % 2) * 0.42 + rand.nextDouble() * 0.18);
            Vec3 base = vfx.origin.add(Math.cos(angle) * dist, -0.05, Math.sin(angle) * dist);
            double tilt = 0.28 + rand.nextDouble() * 0.35;
            Vec3 dir = new Vec3(Math.cos(angle) * tilt, 1.0, Math.sin(angle) * tilt).normalize();
            double len = (1.6 + rand.nextDouble() * 1.8) * grow;
            double rad = (0.28 + rand.nextDouble() * 0.18) * grow;
            VfxGeometry.drawCrystalSpike(iceVc, mat, base, dir, len, rad, 5, vfx.primaryColor, fadeOut * 0.92f);
        }
    }

    private static void renderFrostNovaEnergy(VertexConsumer energyVc, Matrix4f mat, ActiveVfx vfx, float p, double t) {
        float ease = 1.0f - (1.0f - p) * (1.0f - p) * (1.0f - p);
        float fadeOut = p > 0.72f ? (1.0f - p) / 0.28f : 1.0f;
        float grow = Math.min(1.0f, p * 4.5f);

        double ringR = vfx.radius * ease;
        VfxGeometry.drawFlatRing(energyVc, mat, vfx.origin.add(0, 0.10, 0),
                ringR * 0.68, ringR, 40, t * 0.8, vfx.primaryColor, (1.0f - p) * 0.95f);
        VfxGeometry.drawArcaneMandala(energyVc, mat, vfx.origin, vfx.radius * 0.75 * grow,
                t * 0.6, vfx.primaryColor, vfx.secondaryColor, fadeOut * 0.75f);
    }

    private static void renderIceShatterIce(VertexConsumer iceVc, Matrix4f mat, ActiveVfx vfx, float p, double t) {
        float alpha = 1.0f - p;
        Random rand = new Random(vfx.seed);
        for (int i = 0; i < 14; i++) {
            double yaw = rand.nextDouble() * Math.PI * 2.0;
            double pitch = -0.2 + rand.nextDouble() * 1.1;
            double speed = (2.2 + rand.nextDouble() * 3.4) * Math.max(0.8, vfx.radius * 0.6);
            Vec3 vel = new Vec3(Math.cos(yaw) * Math.cos(pitch), Math.sin(pitch), Math.sin(yaw) * Math.cos(pitch)).scale(speed);
            Vec3 pos = vfx.origin.add(vel.scale(t)).add(0, -4.5 * t * t, 0);

            double spin = t * (4.0 + i * 0.6);
            Vec3 dir = new Vec3(Math.cos(spin + i), Math.sin(spin), Math.sin(spin + i * 1.3)).normalize();
            double shardLen = (0.35 + rand.nextDouble() * 0.35) * (1.0 - p * 0.4);
            VfxGeometry.drawCrystalSpike(iceVc, mat, pos, dir, shardLen, shardLen * 0.34, 4, vfx.primaryColor, alpha);
        }
    }

    private static void renderIceShatterEnergy(VertexConsumer energyVc, Matrix4f mat, ActiveVfx vfx, float p, double t) {
        float alpha = 1.0f - p;
        VfxGeometry.drawFlatRing(energyVc, mat, vfx.origin,
                0.15 + p * vfx.radius * 0.6, 0.5 + p * vfx.radius * 1.35, 24, t * 3.0, vfx.primaryColor, alpha * 0.9f);
    }

    private static void renderArcaneMandala(VertexConsumer energyVc, Matrix4f mat, ActiveVfx vfx, float p, double t) {
        float open = Math.min(1.0f, p * 4.5f);
        float easeOpen = 1.0f - (1.0f - open) * (1.0f - open);
        float fade = p > 0.65f ? (1.0f - p) / 0.35f : 1.0f;

        double r = vfx.radius * easeOpen;
        VfxGeometry.drawArcaneMandala(energyVc, mat, vfx.origin, r, t, vfx.primaryColor, vfx.secondaryColor, fade);
        VfxGeometry.drawHelixRibbon(energyVc, mat, vfx.origin, r * 0.45, 2.8 * easeOpen, 1.5,
                t * 3.5, 0.14, 24, vfx.secondaryColor, fade * 0.75f);
        VfxGeometry.drawHelixRibbon(energyVc, mat, vfx.origin, r * 0.45, 2.8 * easeOpen, 1.5,
                t * 3.5 + Math.PI, 0.14, 24, vfx.primaryColor, fade * 0.75f);
    }

    private static void renderCelestialBeam(VertexConsumer energyVc, Matrix4f mat, ActiveVfx vfx, float p, double t) {
        float open = Math.min(1.0f, p * 5.0f);
        float fade = 1.0f - p * p;
        double beamHeight = 22.0;
        double coreR = Math.max(0.35, vfx.radius * 0.22) * (1.0 - p * 0.55);

        VfxGeometry.drawVerticalCylinder(energyVc, mat, vfx.origin,
                coreR * 1.9, coreR * 1.3, beamHeight, 24, t * 2.2, vfx.primaryColor, fade * 0.78f);
        VfxGeometry.drawVerticalCylinder(energyVc, mat, vfx.origin,
                coreR * 0.7, coreR * 0.55, beamHeight, 16, -t * 3.5, vfx.secondaryColor, fade);

        VfxGeometry.drawHelixRibbon(energyVc, mat, vfx.origin, coreR * 2.6, beamHeight * 0.75, 4.0,
                t * 6.0, 0.18, 36, vfx.primaryColor, fade * 0.85f);
        VfxGeometry.drawHelixRibbon(energyVc, mat, vfx.origin, coreR * 2.6, beamHeight * 0.75, 4.0,
                t * 6.0 + Math.PI, 0.18, 36, vfx.secondaryColor, fade * 0.85f);

        VfxGeometry.drawArcaneMandala(energyVc, mat, vfx.origin, vfx.radius * open, t * 1.4,
                vfx.primaryColor, vfx.secondaryColor, fade * 0.9f);
        double shockR = vfx.radius * 1.35 * (1.0 - (1.0 - p) * (1.0 - p));
        VfxGeometry.drawFlatRing(energyVc, mat, vfx.origin.add(0, 0.16, 0),
                shockR * 0.74, shockR, 36, -t * 2.0, vfx.primaryColor, (1.0f - p) * 0.95f);
    }

    private static void renderEnergyDomeIce(VertexConsumer iceVc, Matrix4f mat, ActiveVfx vfx, float p) {
        float open = Math.min(1.0f, p * 5.0f);
        float ease = 1.0f - (1.0f - open) * (1.0f - open);
        float fade = p > 0.65f ? (1.0f - p) / 0.35f : 1.0f;
        double r = vfx.radius * ease;

        VfxGeometry.drawSphereDome(iceVc, mat, vfx.origin.add(0, 1.0, 0), r, 14, 24, vfx.primaryColor, fade * 0.88f);
    }

    private static void renderEnergyDomeEnergy(VertexConsumer energyVc, Matrix4f mat, ActiveVfx vfx, float p, double t) {
        float open = Math.min(1.0f, p * 5.0f);
        float ease = 1.0f - (1.0f - open) * (1.0f - open);
        float fade = p > 0.65f ? (1.0f - p) / 0.35f : 1.0f;
        double r = vfx.radius * ease;

        VfxGeometry.drawArcaneMandala(energyVc, mat, vfx.origin, r * 1.12, t * 1.2,
                vfx.primaryColor, vfx.secondaryColor, fade * 0.85f);
        VfxGeometry.drawFlatRing(energyVc, mat, vfx.origin.add(0, 0.15, 0),
                r * 0.95, r * (1.05 + p * 0.55), 36, -t * 2.0, vfx.secondaryColor, (1.0f - p) * 0.8f);
    }

    private static void renderSlashArc(VertexConsumer energyVc, Matrix4f mat, ActiveVfx vfx, float p) {
        float alpha = 1.0f - p;
        Vec3 forward = vfx.target.subtract(vfx.origin);
        double curR = vfx.radius * (0.75 + p * 0.45);
        VfxGeometry.drawSlashArc(energyVc, mat, vfx.origin, forward, curR, curR * 0.42,
                Math.PI * 1.25, 22, vfx.primaryColor, alpha);
        VfxGeometry.drawSlashArc(energyVc, mat, vfx.origin.add(0, 0.12, 0), forward, curR * 0.92, curR * 0.18,
                Math.PI * 1.15, 20, vfx.secondaryColor, alpha * 0.95f);
    }

    private static void renderEnergyStream(VertexConsumer energyVc, Matrix4f mat, ActiveVfx vfx, float p, double t) {
        float alpha = 1.0f - p;
        double w = Math.max(0.08, vfx.radius * 0.16) * (1.0 - p * 0.45);
        VfxGeometry.crossedBeam(energyVc, mat, vfx.origin, vfx.target, w * 1.8, (float) (-t * 6.0), (float) (4.0 - t * 6.0),
                VfxGeometry.r(vfx.primaryColor), VfxGeometry.g(vfx.primaryColor), VfxGeometry.b(vfx.primaryColor), alpha * 0.85f);
        VfxGeometry.crossedBeam(energyVc, mat, vfx.origin, vfx.target, w * 0.65, (float) (-t * 8.0), (float) (5.0 - t * 8.0),
                VfxGeometry.r(vfx.secondaryColor), VfxGeometry.g(vfx.secondaryColor), VfxGeometry.b(vfx.secondaryColor), alpha);
        VfxGeometry.drawFlatRing(energyVc, mat, vfx.target, 0.2, 0.7 + p * 1.2, 20, t * 4.0, vfx.primaryColor, alpha * 0.85f);
    }
}
