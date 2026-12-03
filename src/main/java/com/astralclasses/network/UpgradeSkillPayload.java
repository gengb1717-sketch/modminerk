package com.astralclasses.network;

import com.astralclasses.AstralClassesMod;
import com.astralclasses.data.ModAttachments;
import com.astralclasses.data.PlayerClassData;
import com.astralclasses.data.SkillNode;
import com.astralclasses.logic.ClassAttributeManager;
import net.minecraft.ChatFormatting;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record UpgradeSkillPayload(String skillId) implements CustomPacketPayload {
    public static final Type<UpgradeSkillPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(AstralClassesMod.MOD_ID, "upgrade_skill"));

    public static final StreamCodec<RegistryFriendlyByteBuf, UpgradeSkillPayload> STREAM_CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.STRING_UTF8, UpgradeSkillPayload::skillId,
                    UpgradeSkillPayload::new
            );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handleServer(UpgradeSkillPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) {
                return;
            }
            PlayerClassData data = player.getData(ModAttachments.PLAYER_CLASS_DATA);
            SkillNode node = SkillNode.fromId(payload.skillId());
            if (node == null || !data.upgradeSkill(node)) {
                return;
            }
            player.setData(ModAttachments.PLAYER_CLASS_DATA, data);
            ClassAttributeManager.applyAttributes(player);
            player.level().playSound(null, player.blockPosition(), SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.7f, 1.3f);

            if (node.getUnlocksAbility() != null) {
                player.sendSystemMessage(
                        Component.translatable("msg.astralclasses.ability_unlocked", node.getUnlocksAbility().getDisplayName())
                                .withStyle(ChatFormatting.AQUA)
                );
            }
            ModNetworking.syncToPlayer(player, false);
        });
    }
}
