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

    @SubscribeEvent
    public static void onRegisterShaders(RegisterShadersEvent event) {
        try {
            event.registerShader(
                    new ShaderInstance(
                            event.getResourceProvider(),
                            ResourceLocation.fromNamespaceAndPath(AstralClassesMod.MOD_ID, "astral_energy"),
                            DefaultVertexFormat.POSITION_TEX_COLOR
                    ),
                    shader -> energyShader = shader
            );
            event.registerShader(
                    new ShaderInstance(
                            event.getResourceProvider(),
                            ResourceLocation.fromNamespaceAndPath(AstralClassesMod.MOD_ID, "astral_ice"),
                            DefaultVertexFormat.POSITION_TEX_COLOR
                    ),
                    shader -> iceShader = shader
            );
        } catch (IOException e) {
            LOGGER.error("Failed to load Astral Classes custom shaders; falling back to vanilla shaders.", e);
        }
    }

    public static ShaderInstance getEnergyShader() {
        return energyShader != null ? energyShader : GameRenderer.getPositionTexColorShader();
    }

    public static ShaderInstance getIceShader() {
        return iceShader != null ? iceShader : GameRenderer.getPositionTexColorShader();
    }
}
