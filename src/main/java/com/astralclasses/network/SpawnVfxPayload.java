package com.astralclasses.network;

import com.astralclasses.AstralClassesMod;
import com.astralclasses.client.ClientHooks;
import com.astralclasses.logic.VfxType;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record SpawnVfxPayload(
        VfxType vfxType,
        double ox, double oy, double oz,
        double tx, double ty, double tz,
        int primaryColor,
        int secondaryColor,
        float radius,
        int durationTicks,
        long seed
) implements CustomPacketPayload {

    public static final Type<SpawnVfxPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(AstralClassesMod.MOD_ID, "spawn_vfx"));

    public static final StreamCodec<RegistryFriendlyByteBuf, SpawnVfxPayload> STREAM_CODEC = new StreamCodec<>() {
        @Override
        public SpawnVfxPayload decode(RegistryFriendlyByteBuf buf) {
            return new SpawnVfxPayload(
                    VfxType.byId(buf.readVarInt()),
                    buf.readDouble(), buf.readDouble(), buf.readDouble(),
                    buf.readDouble(), buf.readDouble(), buf.readDouble(),
                    buf.readInt(),
                    buf.readInt(),
                    buf.readFloat(),
                    buf.readVarInt(),
                    buf.readLong()
            );
        }

        @Override
        public void encode(RegistryFriendlyByteBuf buf, SpawnVfxPayload p) {
            buf.writeVarInt(p.vfxType.ordinal());
            buf.writeDouble(p.ox);
            buf.writeDouble(p.oy);
            buf.writeDouble(p.oz);
            buf.writeDouble(p.tx);
            buf.writeDouble(p.ty);
            buf.writeDouble(p.tz);
            buf.writeInt(p.primaryColor);
            buf.writeInt(p.secondaryColor);
            buf.writeFloat(p.radius);
            buf.writeVarInt(p.durationTicks);
            buf.writeLong(p.seed);
        }
    };

    public SpawnVfxPayload(VfxType type, Vec3 origin, Vec3 target, int primaryColor, int secondaryColor,
                           float radius, int durationTicks, long seed) {
        this(type, origin.x, origin.y, origin.z, target.x, target.y, target.z,
                primaryColor, secondaryColor, radius, durationTicks, seed);
    }

    public Vec3 origin() {
        return new Vec3(ox, oy, oz);
    }

    public Vec3 target() {
        return new Vec3(tx, ty, tz);
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handleClient(SpawnVfxPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> ClientHooks.handleSpawnVfx(payload));
    }
}
