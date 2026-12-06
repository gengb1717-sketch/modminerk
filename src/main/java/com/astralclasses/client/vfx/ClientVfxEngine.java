package com.astralclasses.client.vfx;

import com.astralclasses.AstralClassesMod;
import com.astralclasses.logic.VfxType;
import com.astralclasses.network.FreezeEntityPayload;
import com.astralclasses.network.SpawnVfxPayload;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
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

        boolean usesIcePass() {
            return type == VfxType.FROST_NOVA || type == VfxType.ICE_SHATTER || type == VfxType.ENERGY_DOME;
        }
    }

    private static final class FrozenVisual {
        int remainingTicks;
        final int maxTicks;
        final long seed;

        FrozenVisual(int ticks, long seed) {
            this.remainingTicks = ticks;
            this.maxTicks = Math.max(1, ticks);
            this.seed = seed;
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
            FROZEN_ENTITIES.put(payload.entityId(),
                    new FrozenVisual(payload.durationTicks(), payload.entityId() * 341873128712L));
        }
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
            FrozenVisual fv = fit.next().getValue();
            fv.remainingTicks--;
            if (fv.remainingTicks <= 0) {
                fit.remove();
            }
        }
    }

    /**
     * Рендерит 3D ледяную тюрьму с шейдером Френеля прямо вокруг замороженного существа.
     */
    @SubscribeEvent
    public static void onRenderLivingPost(RenderLivingEvent.Post<?, ?> event) {
        LivingEntity entity = event.getEntity();
        FrozenVisual fv = FROZEN_ENTITIES.get(entity.getId());
        if (fv == null) {
            return;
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
     * Основной цикл потокового рендера всех активных 3D шейдерных эффектов (60-144 FPS).
     * ВАЖНО: В Minecraft 1.21.1 кастомные RenderType делят один sharedBuffer внутри BufferSource,
     * поэтому мы строго разделяем рендер на 2 отдельных прохода (сначала ICE_CRYSTAL, затем ENERGY_ADDITIVE)
     * с обязательным endBatch после каждого прохода.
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

            // ПРОХОД 1: Полупрозрачный 3D лёд и купола (ICE_CRYSTAL)
            boolean hasIce = false;
            for (ActiveVfx vfx : ACTIVE_VFX) {
                if (vfx.usesIcePass()) {
                    hasIce = true;
                    break;
                }
            }
            if (hasIce) {
                VertexConsumer iceVc = bufferSource.getBuffer(AstralRenderTypes.ICE_CRYSTAL);
                for (ActiveVfx vfx : ACTIVE_VFX) {
                    if (!vfx.usesIcePass()) continue;
                    float age = vfx.ageTicks + partialTick;
                    float progress = Math.max(0.0f, Math.min(1.0f, age / vfx.maxTicks));
                    double timeSec = age / 20.0;

                    switch (vfx.type) {
                        case FROST_NOVA -> renderFrostNovaIce(iceVc, mat, vfx, progress);
                        case ICE_SHATTER -> renderIceShatterIce(iceVc, mat, vfx, progress, timeSec);
                        case ENERGY_DOME -> renderEnergyDomeIce(iceVc, mat, vfx, progress);
                        default -> {}
                    }
                }
                bufferSource.endBatch(AstralRenderTypes.ICE_CRYSTAL);
            }

            // ПРОХОД 2: Аддитивная светящаяся энергия (ENERGY_ADDITIVE)
            VertexConsumer energyVc = bufferSource.getBuffer(AstralRenderTypes.ENERGY_ADDITIVE);
            for (ActiveVfx vfx : ACTIVE_VFX) {
                float age = vfx.ageTicks + partialTick;
                float progress = Math.max(0.0f, Math.min(1.0f, age / vfx.maxTicks));
                double timeSec = age / 20.0;

                switch (vfx.type) {
                    case LIGHTNING_BOLT -> renderLightningBolt(energyVc, mat, vfx, progress);
                    case LIGHTNING_STORM_RING -> renderLightningStormRing(energyVc, mat, vfx, progress, timeSec);
                    case FROST_NOVA -> renderFrostNovaEnergy(energyVc, mat, vfx, progress, timeSec);
                    case ICE_SHATTER -> renderIceShatterEnergy(energyVc, mat, vfx, progress, timeSec);
                    case FLAME_NOVA -> renderFlameNova(energyVc, mat, vfx, progress, timeSec);
                    case EARTH_SLAM -> renderEarthSlam(energyVc, mat, vfx, progress, timeSec);
                    case ARCANE_MANDALA -> renderArcaneMandala(energyVc, mat, vfx, progress, timeSec);
                    case CELESTIAL_BEAM -> renderCelestialBeam(energyVc, mat, vfx, progress, timeSec);
                    case ENERGY_DOME -> renderEnergyDomeEnergy(energyVc, mat, vfx, progress, timeSec);
                    case SLASH_ARC -> renderSlashArc(energyVc, mat, vfx, progress);
                    case ENERGY_STREAM -> renderEnergyStream(energyVc, mat, vfx, progress, timeSec);
                }
            }
            bufferSource.endBatch(AstralRenderTypes.ENERGY_ADDITIVE);
        } catch (Exception e) {
            LOGGER.error("Error rendering Astral Classes VFX", e);
        } finally {
            poseStack.popPose();
        }
    }

    // ==================== PROCEDURAL EFFECT RENDERERS ====================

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

    private static void renderFlameNova(VertexConsumer energyVc, Matrix4f mat, ActiveVfx vfx, float p, double t) {
        float ease = 1.0f - (1.0f - p) * (1.0f - p);
        float alpha = 1.0f - p;
        double curR = Math.max(0.4, vfx.radius * ease);

        VfxGeometry.drawFlatRing(energyVc, mat, vfx.origin.add(0, 0.12, 0),
                curR * 0.55, curR, 40, t * 2.0, vfx.primaryColor, alpha);
        VfxGeometry.drawVerticalCylinder(energyVc, mat, vfx.origin,
                curR * 0.85, curR * 1.08, 1.8 * (1.0 - p * 0.3), 28, -t * 2.5, vfx.secondaryColor, alpha * 0.72f);
        VfxGeometry.drawHelixRibbon(energyVc, mat, vfx.origin, curR * 0.55, 3.6 * ease, 2.0,
                t * 5.0, 0.22, 26, vfx.primaryColor, alpha * 0.85f);
        VfxGeometry.drawHelixRibbon(energyVc, mat, vfx.origin, curR * 0.55, 3.6 * ease, 2.0,
                t * 5.0 + Math.PI, 0.22, 26, vfx.secondaryColor, alpha * 0.85f);
    }

    private static void renderEarthSlam(VertexConsumer energyVc, Matrix4f mat, ActiveVfx vfx, float p, double t) {
        float ease = 1.0f - (1.0f - p) * (1.0f - p);
        float alpha = 1.0f - p;

        for (int wave = 0; wave < 3; wave++) {
            float wp = Math.max(0.0f, Math.min(1.0f, p * 1.35f - wave * 0.16f));
            if (wp <= 0.0f || wp >= 1.0f) continue;
            double r = vfx.radius * (1.0 - (1.0 - wp) * (1.0 - wp));
            VfxGeometry.drawFlatRing(energyVc, mat, vfx.origin.add(0, 0.12 + wave * 0.08, 0),
                    r * 0.74, r, 36, t * (wave % 2 == 0 ? 1.0 : -1.0),
                    wave == 0 ? vfx.primaryColor : vfx.secondaryColor, (1.0f - wp) * 0.9f);
        }

        Random rand = new Random(vfx.seed);
        for (int i = 0; i < 10; i++) {
            double angle = (2.0 * Math.PI * i) / 10.0 + rand.nextDouble() * 0.3;
            double dist = vfx.radius * (0.35 + rand.nextDouble() * 0.55) * ease;
            Vec3 base = vfx.origin.add(Math.cos(angle) * dist, 0.05, Math.sin(angle) * dist);
            Vec3 top = base.add(Math.cos(angle) * 0.7, 2.2 * (1.0 - p * 0.4), Math.sin(angle) * 0.7);
            VfxGeometry.crossedBeam(energyVc, mat, base, top, 0.26 * (1.0 - p * 0.5), 0f, 2f,
                    VfxGeometry.r(vfx.primaryColor), VfxGeometry.g(vfx.primaryColor), VfxGeometry.b(vfx.primaryColor), alpha * 0.85f);
        }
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
