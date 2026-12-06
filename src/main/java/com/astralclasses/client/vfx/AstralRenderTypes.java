package com.astralclasses.client.vfx;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;

public class AstralRenderTypes extends RenderType {

    private AstralRenderTypes(String name, VertexFormat format, VertexFormat.Mode mode, int bufferSize,
                              boolean affectsCrumbling, boolean sortOnUpload, Runnable setupState, Runnable clearState) {
        super(name, format, mode, bufferSize, affectsCrumbling, sortOnUpload, setupState, clearState);
    }

    /**
     * Твёрдые гранёные каменные/земляные глыбы и летящие валуны (Удар Холмового Великана).
     */
    public static final RenderType STONE_SOLID = RenderType.create(
            "astral_stone_solid",
            DefaultVertexFormat.POSITION_TEX_COLOR,
            VertexFormat.Mode.QUADS,
            1536,
            false,
            false,
            CompositeState.builder()
                    .setShaderState(new RenderStateShard.ShaderStateShard(AstralShaders::getStoneShader))
                    .setTransparencyState(NO_TRANSPARENCY)
                    .setCullState(NO_CULL)
                    .setWriteMaskState(COLOR_DEPTH_WRITE)
                    .setDepthTestState(LEQUAL_DEPTH_TEST)
                    .createCompositeState(false)
    );

    /**
     * Полупрозрачный 3D кристаллический шейдер с эффектом Френеля (ледяная тюрьма, шипы льда, купол-барьер).
     */
    public static final RenderType ICE_CRYSTAL = RenderType.create(
            "astral_ice_crystal",
            DefaultVertexFormat.POSITION_TEX_COLOR,
            VertexFormat.Mode.QUADS,
            1536,
            false,
            true,
            CompositeState.builder()
                    .setShaderState(new RenderStateShard.ShaderStateShard(AstralShaders::getIceShader))
                    .setTransparencyState(TRANSLUCENT_TRANSPARENCY)
                    .setCullState(NO_CULL)
                    .setWriteMaskState(COLOR_WRITE)
                    .setDepthTestState(LEQUAL_DEPTH_TEST)
                    .createCompositeState(false)
    );

    /**
     * Объёмные пылевые облака, густой дым и потоки ветра (Холмовой Великан, взрывы, вихри).
     */
    public static final RenderType CLOUD_VOLUMETRIC = RenderType.create(
            "astral_cloud_volumetric",
            DefaultVertexFormat.POSITION_TEX_COLOR,
            VertexFormat.Mode.QUADS,
            1536,
            false,
            true,
            CompositeState.builder()
                    .setShaderState(new RenderStateShard.ShaderStateShard(AstralShaders::getCloudShader))
                    .setTransparencyState(TRANSLUCENT_TRANSPARENCY)
                    .setCullState(NO_CULL)
                    .setWriteMaskState(COLOR_WRITE)
                    .setDepthTestState(LEQUAL_DEPTH_TEST)
                    .createCompositeState(false)
    );

    /**
     * Ревущее объёмное пламя с языками огня и температурой ядра (Огненный Великан, Солнечная вспышка, Ярость).
     */
    public static final RenderType FIRE_VOLUMETRIC = RenderType.create(
            "astral_fire_volumetric",
            DefaultVertexFormat.POSITION_TEX_COLOR,
            VertexFormat.Mode.QUADS,
            1536,
            false,
            false,
            CompositeState.builder()
                    .setShaderState(new RenderStateShard.ShaderStateShard(AstralShaders::getFireShader))
                    .setTransparencyState(ADDITIVE_TRANSPARENCY)
                    .setCullState(NO_CULL)
                    .setWriteMaskState(COLOR_WRITE)
                    .setDepthTestState(LEQUAL_DEPTH_TEST)
                    .createCompositeState(false)
    );

    /**
     * Аддитивный светящийся шейдер потоковой энергии (молнии, лучи, мандалы, рубящие дуги).
     */
    public static final RenderType ENERGY_ADDITIVE = RenderType.create(
            "astral_energy_additive",
            DefaultVertexFormat.POSITION_TEX_COLOR,
            VertexFormat.Mode.QUADS,
            1536,
            false,
            false,
            CompositeState.builder()
                    .setShaderState(new RenderStateShard.ShaderStateShard(AstralShaders::getEnergyShader))
                    .setTransparencyState(ADDITIVE_TRANSPARENCY)
                    .setCullState(NO_CULL)
                    .setWriteMaskState(COLOR_WRITE)
                    .setDepthTestState(LEQUAL_DEPTH_TEST)
                    .createCompositeState(false)
    );
}
