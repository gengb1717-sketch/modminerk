package com.astralclasses.network;

import com.astralclasses.data.ModAttachments;
import com.astralclasses.data.PlayerClassData;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

public class ModNetworking {
    public static void registerPayloads(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("2");

        registrar.playToClient(
                SyncClassDataPayload.TYPE,
                SyncClassDataPayload.STREAM_CODEC,
                SyncClassDataPayload::handleClient
        );
        registrar.playToServer(
                SelectClassPayload.TYPE,
                SelectClassPayload.STREAM_CODEC,
                SelectClassPayload::handleServer
        );
        registrar.playToServer(
                SelectArchetypePayload.TYPE,
                SelectArchetypePayload.STREAM_CODEC,
                SelectArchetypePayload::handleServer
        );
        registrar.playToServer(
                UseClassAbilityPayload.TYPE,
                UseClassAbilityPayload.STREAM_CODEC,
                UseClassAbilityPayload::handleServer
        );
        registrar.playToServer(
                UpgradeSkillPayload.TYPE,
                UpgradeSkillPayload.STREAM_CODEC,
                UpgradeSkillPayload::handleServer
        );
        registrar.playToServer(
                SelectAbilityPayload.TYPE,
                SelectAbilityPayload.STREAM_CODEC,
                SelectAbilityPayload::handleServer
        );
        registrar.playToServer(
                CycleAbilityPayload.TYPE,
                CycleAbilityPayload.STREAM_CODEC,
                CycleAbilityPayload::handleServer
        );
    }

    public static void syncToPlayer(ServerPlayer player, boolean openClassScreen) {
        PlayerClassData data = player.getData(ModAttachments.PLAYER_CLASS_DATA);
        PacketDistributor.sendToPlayer(player, new SyncClassDataPayload(data, openClassScreen));
    }
}
