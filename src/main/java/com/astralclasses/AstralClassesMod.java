package com.astralclasses;

import com.astralclasses.commands.ClassCommand;
import com.astralclasses.data.ModAttachments;
import com.astralclasses.events.ClassGameEvents;
import com.astralclasses.network.ModNetworking;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

@Mod(AstralClassesMod.MOD_ID)
public class AstralClassesMod {
    public static final String MOD_ID = "astralclasses";

    public AstralClassesMod(IEventBus modEventBus, ModContainer modContainer) {
        ModAttachments.register(modEventBus);
        modEventBus.addListener(ModNetworking::registerPayloads);

        NeoForge.EVENT_BUS.register(new ClassGameEvents());
        NeoForge.EVENT_BUS.addListener(this::onRegisterCommands);
    }

    private void onRegisterCommands(RegisterCommandsEvent event) {
        ClassCommand.register(event.getDispatcher());
    }
}
