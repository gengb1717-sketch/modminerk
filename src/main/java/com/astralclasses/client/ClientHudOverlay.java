package com.astralclasses.client;

import com.astralclasses.data.PlayerClassData;
import com.astralclasses.data.RpgArchetype;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

public class ClientHudOverlay {

    public static void render(GuiGraphics g, DeltaTracker deltaTracker) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui) {
            return;
        }

        PlayerClassData data = ClientClassCache.get();
        if (!data.hasClass()) {
            return;
        }

        Font font = mc.font;
        int x = 10;
        int y = 10;
        int width = 148;
        int height = data.getMaxMana() > 0 ? 50 : 38;

        // Translucent dark panel
        g.fill(x, y, x + width, y + height, 0xA80D101A);
        g.renderOutline(x, y, width, height, 0xFF000000 | data.getRpgClass().getColor());

        // Class + Archetype title
        String header = data.getRpgClass().getDisplayName().getString();
        if (data.hasArchetype()) {
            header += " • " + data.getArchetype().getDisplayName().getString();
        }
        g.drawString(font, header, x + 6, y + 6, data.getRpgClass().getColor(), true);

        // Mana bar (if class/archetype has mana)
        int nextY = y + 18;
        if (data.getMaxMana() > 0) {
            int barW = width - 12;
            int barH = 7;
            float ratio = Math.max(0f, Math.min(1f, data.getMana() / data.getMaxMana()));
            g.fill(x + 6, nextY, x + 6 + barW, nextY + barH, 0xFF1A2238);
            g.fill(x + 6, nextY, x + 6 + (int) (barW * ratio), nextY + barH, 0xFF3A86FF);
            String manaTxt = (int) data.getMana() + "/" + (int) data.getMaxMana();
            g.drawString(font, manaTxt, x + width - font.width(manaTxt) - 6, nextY - 1, 0xE0F0FF, false);
            nextY += 12;
        }

        // Ability status / Rage / Eclipse stance
        String status;
        int statusColor;
        if (data.isRaging()) {
            int sec = (int) Math.ceil(data.getRageTicks() / 20.0);
            status = Component.translatable("hud.astralclasses.rage", sec).getString();
            statusColor = 0xFF7043;
        } else if (data.getAbilityCooldownTicks() > 0) {
            int sec = (int) Math.ceil(data.getAbilityCooldownTicks() / 20.0);
            status = "[R] " + sec + "s";
            statusColor = 0xAAAAAA;
        } else {
            status = Component.translatable("hud.astralclasses.ready").getString();
            statusColor = 0x7CFC90;
        }

        if (data.getArchetype() == RpgArchetype.ECLIPSE_WEAVER) {
            String stance = Component.translatable(
                    data.isEclipseSolarStance() ? "hud.astralclasses.solar" : "hud.astralclasses.lunar"
            ).getString();
            status += " | " + stance;
        }
        g.drawString(font, status, x + 6, nextY, statusColor, true);
    }
}
