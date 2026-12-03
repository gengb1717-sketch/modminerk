package com.astralclasses.network;

import com.astralclasses.AstralClassesMod;
import com.astralclasses.logic.ClassAbilityHandler;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record UseClassAbilityPayload() implements CustomPacketPayload {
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
                ClassAbilityHandler.triggerAbility(player);
            }
        });
    }
}
