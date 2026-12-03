package com.astralclasses.network;

import com.astralclasses.AstralClassesMod;
import com.astralclasses.client.ClientHooks;
import com.astralclasses.data.PlayerClassData;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record SyncClassDataPayload(PlayerClassData data, boolean openClassScreen) implements CustomPacketPayload {
    public static final Type<SyncClassDataPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(AstralClassesMod.MOD_ID, "sync_class_data"));

    public static final StreamCodec<RegistryFriendlyByteBuf, SyncClassDataPayload> STREAM_CODEC =
            StreamCodec.composite(
                    PlayerClassData.STREAM_CODEC, SyncClassDataPayload::data,
                    ByteBufCodecs.BOOL, SyncClassDataPayload::openClassScreen,
                    SyncClassDataPayload::new
            );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handleClient(SyncClassDataPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> ClientHooks.handleSync(payload.data(), payload.openClassScreen()));
    }
}
