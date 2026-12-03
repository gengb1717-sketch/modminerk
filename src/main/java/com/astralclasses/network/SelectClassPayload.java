package com.astralclasses.network;

import com.astralclasses.AstralClassesMod;
import com.astralclasses.data.ModAttachments;
import com.astralclasses.data.PlayerClassData;
import com.astralclasses.data.RpgClass;
import com.astralclasses.logic.ClassAttributeManager;
import net.minecraft.ChatFormatting;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record SelectClassPayload(String classId) implements CustomPacketPayload {
    public static final Type<SelectClassPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(AstralClassesMod.MOD_ID, "select_class"));

    public static final StreamCodec<RegistryFriendlyByteBuf, SelectClassPayload> STREAM_CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.STRING_UTF8, SelectClassPayload::classId,
                    SelectClassPayload::new
            );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handleServer(SelectClassPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) {
                return;
            }
            PlayerClassData data = player.getData(ModAttachments.PLAYER_CLASS_DATA);
            if (data.hasClass()) {
                return; // Prevent re-selecting without /rpgclass reset
            }
            RpgClass chosen = RpgClass.fromName(payload.classId());
            if (chosen == RpgClass.NONE) {
                return;
            }
            data.setRpgClass(chosen);
            player.setData(ModAttachments.PLAYER_CLASS_DATA, data);
            ClassAttributeManager.applyAttributes(player);
            player.setHealth(player.getMaxHealth());

            player.sendSystemMessage(
                    Component.translatable("msg.astralclasses.class_selected", chosen.getDisplayName())
                            .withStyle(ChatFormatting.GOLD)
            );
            ModNetworking.syncToPlayer(player, false);
        });
    }
}
