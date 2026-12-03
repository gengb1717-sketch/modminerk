package com.astralclasses.client;

import com.astralclasses.client.gui.ClassSelectionScreen;
import com.astralclasses.data.PlayerClassData;
import net.minecraft.client.Minecraft;

public class ClientHooks {
    public static void handleSync(PlayerClassData data, boolean openClassScreen) {
        ClientClassCache.set(data);
        if (openClassScreen) {
            Minecraft mc = Minecraft.getInstance();
            if (!(mc.screen instanceof ClassSelectionScreen)) {
                mc.setScreen(new ClassSelectionScreen());
            }
        }
    }
}
