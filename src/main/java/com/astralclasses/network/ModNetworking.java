package com.astralclasses.network;

import com.astralclasses.data.ModAttachments;
import com.astralclasses.data.PlayerClassData;
import com.astralclasses.logic.VfxType;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

public class ModNetworking {
    public static void registerPayloads(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("4");

        registrar.playToClient(
                SyncClassDataPayload.TYPE,
                SyncClassDataPayload.STREAM_CODEC,
                SyncClassDataPayload::handleClient
        );
        registrar.playToClient(
                SpawnVfxPayload.TYPE,
                SpawnVfxPayload.STREAM_CODEC,
                SpawnVfxPayload::handleClient
        );
        registrar.playToClient(
                FreezeEntityPayload.TYPE,
                FreezeEntityPayload.STREAM_CODEC,
                FreezeEntityPayload::handleClient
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

    public static void spawnVfx(Entity anchor, VfxType type, Vec3 origin, Vec3 target,
                                int primaryColor, int secondaryColor, float radius, int durationTicks) {
        long seed = anchor.level().random.nextLong();
        SpawnVfxPayload payload = new SpawnVfxPayload(type, origin, target, primaryColor, secondaryColor, radius, durationTicks, seed);
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(anchor, payload);
    }

    public static void syncFreeze(LivingEntity target, int durationTicks, boolean shatterVfx,
                                  float yRot, float xRot, float yHeadRot, float yBodyRot) {
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(target,
                new FreezeEntityPayload(target.getId(), durationTicks, shatterVfx, yRot, xRot, yHeadRot, yBodyRot));
    }
}
