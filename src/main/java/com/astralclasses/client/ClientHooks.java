package com.astralclasses.client;

import com.astralclasses.client.gui.AbilitySelectionScreen;
import com.astralclasses.client.gui.ArchetypeSelectionScreen;
import com.astralclasses.client.gui.ClassSelectionScreen;
import com.astralclasses.client.vfx.ClientVfxEngine;
import com.astralclasses.data.PlayerClassData;
import com.astralclasses.network.FreezeEntityPayload;
import com.astralclasses.network.SpawnVfxPayload;
import net.minecraft.client.Minecraft;

public class ClientHooks {
    public static void handleSync(PlayerClassData data, boolean openClassScreen) {
        ClientClassCache.set(data);
        Minecraft mc = Minecraft.getInstance();
        if (openClassScreen) {
            if (!(mc.screen instanceof ClassSelectionScreen)) {
                mc.setScreen(new ClassSelectionScreen());
            }
            return;
        }
        if (mc.screen instanceof ArchetypeSelectionScreen hub) {
            hub.refreshFromSync();
        } else if (mc.screen instanceof AbilitySelectionScreen ab) {
            ab.refreshFromSync();
        }
    }

    public static void handleSpawnVfx(SpawnVfxPayload payload) {
        ClientVfxEngine.addVfx(payload);
    }

    public static void handleFreezeEntity(FreezeEntityPayload payload) {
        ClientVfxEngine.handleFreeze(payload);
    }
}
