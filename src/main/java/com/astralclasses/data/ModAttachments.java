package com.astralclasses.data;

import com.astralclasses.AstralClassesMod;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

import java.util.function.Supplier;

public class ModAttachments {
    public static final DeferredRegister<AttachmentType<?>> ATTACHMENT_TYPES =
            DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, AstralClassesMod.MOD_ID);

    public static final Supplier<AttachmentType<PlayerClassData>> PLAYER_CLASS_DATA =
            ATTACHMENT_TYPES.register("player_class_data", () ->
                    AttachmentType.builder(PlayerClassData::new)
                            .serialize(PlayerClassData.CODEC)
                            .copyOnDeath()
                            .build()
            );

    public static void register(IEventBus modEventBus) {
        ATTACHMENT_TYPES.register(modEventBus);
    }
}
