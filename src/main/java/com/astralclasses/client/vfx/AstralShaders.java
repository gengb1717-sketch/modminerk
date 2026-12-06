package com.astralclasses.client.vfx;

import com.astralclasses.AstralClassesMod;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterShadersEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;

@EventBusSubscriber(modid = AstralClassesMod.MOD_ID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class AstralShaders {
    private static final Logger LOGGER = LoggerFactory.getLogger(AstralShaders.class);

    private static ShaderInstance energyShader;
    private static ShaderInstance iceShader;
    private static ShaderInstance fireShader;
    private static ShaderInstance cloudShader;
    private static ShaderInstance stoneShader;

    @SubscribeEvent
    public static void onRegisterShaders(RegisterShadersEvent event) {
        try {
            event.registerShader(new ShaderInstance(
                    event.getResourceProvider(),
                    ResourceLocation.fromNamespaceAndPath(AstralClassesMod.MOD_ID, "astral_energy"),
                    DefaultVertexFormat.POSITION_TEX_COLOR), s -> energyShader = s);

            event.registerShader(new ShaderInstance(
                    event.getResourceProvider(),
                    ResourceLocation.fromNamespaceAndPath(AstralClassesMod.MOD_ID, "astral_ice"),
                    DefaultVertexFormat.POSITION_TEX_COLOR), s -> iceShader = s);

            event.registerShader(new ShaderInstance(
                    event.getResourceProvider(),
                    ResourceLocation.fromNamespaceAndPath(AstralClassesMod.MOD_ID, "astral_fire"),
                    DefaultVertexFormat.POSITION_TEX_COLOR), s -> fireShader = s);

            event.registerShader(new ShaderInstance(
                    event.getResourceProvider(),
                    ResourceLocation.fromNamespaceAndPath(AstralClassesMod.MOD_ID, "astral_cloud"),
                    DefaultVertexFormat.POSITION_TEX_COLOR), s -> cloudShader = s);

            event.registerShader(new ShaderInstance(
                    event.getResourceProvider(),
                    ResourceLocation.fromNamespaceAndPath(AstralClassesMod.MOD_ID, "astral_stone"),
                    DefaultVertexFormat.POSITION_TEX_COLOR), s -> stoneShader = s);
        } catch (IOException e) {
            LOGGER.error("Failed to load Astral Classes custom shaders; falling back to vanilla shaders.", e);
        }
    }

    public static ShaderInstance getEnergyShader() {
        return energyShader != null ? energyShader : GameRenderer.getPositionColorShader();
    }

    public static ShaderInstance getIceShader() {
        return iceShader != null ? iceShader : GameRenderer.getPositionColorShader();
    }

    public static ShaderInstance getFireShader() {
        return fireShader != null ? fireShader : GameRenderer.getPositionColorShader();
    }

    public static ShaderInstance getCloudShader() {
        return cloudShader != null ? cloudShader : GameRenderer.getPositionColorShader();
    }

    public static ShaderInstance getStoneShader() {
        return stoneShader != null ? stoneShader : GameRenderer.getPositionColorShader();
    }
}
