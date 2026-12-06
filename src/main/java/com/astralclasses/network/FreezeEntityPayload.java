package com.astralclasses.network;

import com.astralclasses.AstralClassesMod;
import com.astralclasses.client.ClientHooks;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record FreezeEntityPayload(
        int entityId,
        int durationTicks,
        boolean shatterVfx,
        float lockedYRot,
        float lockedXRot,
        float lockedYHeadRot,
        float lockedYBodyRot
) implements CustomPacketPayload {
    public static final Type<FreezeEntityPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(AstralClassesMod.MOD_ID, "freeze_entity"));

    public static final StreamCodec<RegistryFriendlyByteBuf, FreezeEntityPayload> STREAM_CODEC = new StreamCodec<>() {
        @Override
        public FreezeEntityPayload decode(RegistryFriendlyByteBuf buf) {
            return new FreezeEntityPayload(
                    buf.readVarInt(),
                    buf.readVarInt(),
                    buf.readBoolean(),
                    buf.readFloat(),
                    buf.readFloat(),
                    buf.readFloat(),
                    buf.readFloat()
            );
        }

        @Override
        public void encode(RegistryFriendlyByteBuf buf, FreezeEntityPayload p) {
            buf.writeVarInt(p.entityId);
            buf.writeVarInt(p.durationTicks);
            buf.writeBoolean(p.shatterVfx);
            buf.writeFloat(p.lockedYRot);
            buf.writeFloat(p.lockedXRot);
            buf.writeFloat(p.lockedYHeadRot);
            buf.writeFloat(p.lockedYBodyRot);
        }
    };

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handleClient(FreezeEntityPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> ClientHooks.handleFreezeEntity(payload));
    }
}
