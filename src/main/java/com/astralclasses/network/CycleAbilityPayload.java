package com.astralclasses.network;

import com.astralclasses.AstralClassesMod;
import com.astralclasses.data.ModAttachments;
import com.astralclasses.data.PlayerClassData;
import com.astralclasses.data.RpgAbility;
import net.minecraft.ChatFormatting;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record CycleAbilityPayload() implements CustomPacketPayload {
    public static final Type<CycleAbilityPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(AstralClassesMod.MOD_ID, "cycle_ability"));

    public static final StreamCodec<RegistryFriendlyByteBuf, CycleAbilityPayload> STREAM_CODEC =
            StreamCodec.unit(new CycleAbilityPayload());

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handleServer(CycleAbilityPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) {
                return;
            }
            PlayerClassData data = player.getData(ModAttachments.PLAYER_CLASS_DATA);
            RpgAbility next = data.cycleSelectedAbility();
            if (next != null) {
                player.setData(ModAttachments.PLAYER_CLASS_DATA, data);
                player.displayClientMessage(
                        Component.translatable("msg.astralclasses.ability_selected", next.getDisplayName())
                                .withStyle(ChatFormatting.AQUA),
                        true
                );
                ModNetworking.syncToPlayer(player, false);
            }
        });
    }
}
