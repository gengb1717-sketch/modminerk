package com.astralclasses.client;

import com.astralclasses.AstralClassesMod;
import com.astralclasses.client.gui.AbilitySelectionScreen;
import com.astralclasses.client.gui.ArchetypeSelectionScreen;
import com.astralclasses.client.gui.ClassSelectionScreen;
import com.astralclasses.data.PlayerClassData;
import com.astralclasses.network.CycleAbilityPayload;
import com.astralclasses.network.UseClassAbilityPayload;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

@EventBusSubscriber(modid = AstralClassesMod.MOD_ID, bus = EventBusSubscriber.Bus.GAME, value = Dist.CLIENT)
public class ClientEvents {

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.screen != null) {
            return;
        }

        while (ModKeyBindings.ABILITY_KEY.consumeClick()) {
            PacketDistributor.sendToServer(new UseClassAbilityPayload());
        }

        while (ModKeyBindings.MENU_KEY.consumeClick()) {
            PlayerClassData data = ClientClassCache.get();
            if (!data.hasClass()) {
                mc.setScreen(new ClassSelectionScreen());
            } else {
                mc.setScreen(new ArchetypeSelectionScreen());
            }
        }

        while (ModKeyBindings.ABILITY_MENU_KEY.consumeClick()) {
            PlayerClassData data = ClientClassCache.get();
            if (data.hasClass()) {
                mc.setScreen(new AbilitySelectionScreen());
            }
        }

        while (ModKeyBindings.CYCLE_ABILITY_KEY.consumeClick()) {
            PlayerClassData data = ClientClassCache.get();
            if (data.hasClass()) {
                PacketDistributor.sendToServer(new CycleAbilityPayload());
            }
        }
    }
}
