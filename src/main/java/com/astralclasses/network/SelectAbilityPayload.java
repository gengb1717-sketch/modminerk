package com.astralclasses.network;

import com.astralclasses.AstralClassesMod;
import com.astralclasses.data.ModAttachments;
import com.astralclasses.data.PlayerClassData;
import com.astralclasses.data.RpgAbility;
import com.astralclasses.logic.ClassAbilityHandler;
import net.minecraft.ChatFormatting;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record SelectAbilityPayload(String abilityId, boolean castImmediately) implements CustomPacketPayload {
    public static final Type<SelectAbilityPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(AstralClassesMod.MOD_ID, "select_ability"));

    public static final StreamCodec<RegistryFriendlyByteBuf, SelectAbilityPayload> STREAM_CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.STRING_UTF8, SelectAbilityPayload::abilityId,
                    ByteBufCodecs.BOOL, SelectAbilityPayload::castImmediately,
                    SelectAbilityPayload::new
            );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handleServer(SelectAbilityPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) {
                return;
            }
            PlayerClassData data = player.getData(ModAttachments.PLAYER_CLASS_DATA);
            RpgAbility ability = RpgAbility.fromName(payload.abilityId());
            if (ability == null || !data.setSelectedAbility(ability)) {
                return;
            }
            player.setData(ModAttachments.PLAYER_CLASS_DATA, data);
            if (payload.castImmediately()) {
                ClassAbilityHandler.triggerSpecificAbility(player, ability);
            } else {
                player.displayClientMessage(
                        Component.translatable("msg.astralclasses.ability_selected", ability.getDisplayName())
                                .withStyle(ChatFormatting.AQUA),
                        true
                );
                ModNetworking.syncToPlayer(player, false);
            }
        });
    }
}
