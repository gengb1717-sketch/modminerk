package com.astralclasses.network;

import com.astralclasses.AstralClassesMod;
import com.astralclasses.client.ClientHooks;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record FreezeEntityPayload(int entityId, int durationTicks, boolean shatterVfx) implements CustomPacketPayload {
    public static final Type<FreezeEntityPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(AstralClassesMod.MOD_ID, "freeze_entity"));

    public static final StreamCodec<RegistryFriendlyByteBuf, FreezeEntityPayload> STREAM_CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.VAR_INT, FreezeEntityPayload::entityId,
                    ByteBufCodecs.VAR_INT, FreezeEntityPayload::durationTicks,
                    ByteBufCodecs.BOOL, FreezeEntityPayload::shatterVfx,
                    FreezeEntityPayload::new
            );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handleClient(FreezeEntityPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> ClientHooks.handleFreezeEntity(payload));
    }
}
