package com.astralclasses.network;

import com.astralclasses.AstralClassesMod;
import com.astralclasses.logic.ClassAbilityHandler;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public record UseClassAbilityPayload() implements CustomPacketPayload {
    private static final Logger LOGGER = LoggerFactory.getLogger(UseClassAbilityPayload.class);

    public static final Type<UseClassAbilityPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(AstralClassesMod.MOD_ID, "use_class_ability"));

    public static final StreamCodec<RegistryFriendlyByteBuf, UseClassAbilityPayload> STREAM_CODEC =
            StreamCodec.unit(new UseClassAbilityPayload());

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handleServer(UseClassAbilityPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer player) {
                try {
                    ClassAbilityHandler.triggerAbility(player);
                } catch (Exception e) {
                    LOGGER.error("Error executing class ability for player {}", player.getName().getString(), e);
                }
            }
        });
    }
}
