package com.astralclasses.network;

import com.astralclasses.AstralClassesMod;
import com.astralclasses.data.ModAttachments;
import com.astralclasses.data.PlayerClassData;
import com.astralclasses.data.RpgArchetype;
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

public record SelectArchetypePayload(String archetypeId) implements CustomPacketPayload {
    public static final Type<SelectArchetypePayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(AstralClassesMod.MOD_ID, "select_archetype"));

    public static final StreamCodec<RegistryFriendlyByteBuf, SelectArchetypePayload> STREAM_CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.STRING_UTF8, SelectArchetypePayload::archetypeId,
                    SelectArchetypePayload::new
            );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handleServer(SelectArchetypePayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) {
                return;
            }
            PlayerClassData data = player.getData(ModAttachments.PLAYER_CLASS_DATA);
            if (!data.hasClass() || data.hasArchetype()) {
                return;
            }
            if (player.experienceLevel < RpgArchetype.UNLOCK_LEVEL) {
                player.sendSystemMessage(
                        Component.translatable("msg.astralclasses.archetype_need_level", RpgArchetype.UNLOCK_LEVEL)
                                .withStyle(ChatFormatting.RED)
                );
                return;
            }
            RpgArchetype chosen = RpgArchetype.fromName(payload.archetypeId());
            if (chosen == RpgArchetype.NONE || chosen.getParentClass() != data.getRpgClass()) {
                return;
            }
            data.setArchetype(chosen);
            player.setData(ModAttachments.PLAYER_CLASS_DATA, data);
            ClassAttributeManager.applyAttributes(player);

            player.sendSystemMessage(
                    Component.translatable("msg.astralclasses.archetype_selected", chosen.getDisplayName())
                            .withStyle(ChatFormatting.AQUA)
            );
            ModNetworking.syncToPlayer(player, false);
        });
    }
}
