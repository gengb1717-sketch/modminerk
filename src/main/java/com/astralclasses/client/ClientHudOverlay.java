package com.astralclasses.client;

import com.astralclasses.data.PlayerClassData;
import com.astralclasses.data.RpgAbility;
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
        int width = 172;
        int height = data.getMaxMana() > 0 ? 74 : 62;

        g.fill(x, y, x + width, y + height, 0xB00D101A);
        g.renderOutline(x, y, width, height, 0xFF000000 | data.getRpgClass().getColor());

        // Заголовок: Класс • Архетип + Уровень
        String header = data.getRpgClass().getDisplayName().getString();
        if (data.hasArchetype()) {
            header += " • " + data.getArchetype().getDisplayName().getString();
        }
        String lvlTxt = "Ур." + data.getClassLevel();
        g.drawString(font, header, x + 6, y + 5, data.getRpgClass().getColor(), true);
        g.drawString(font, lvlTxt, x + width - font.width(lvlTxt) - 6, y + 5, 0xFFD54F, true);

        // Полоска опыта класса
        int barW = width - 12;
        int nextY = y + 17;
        int needed = data.getXpForNextLevel();
        float xpRatio = needed <= 0 ? 1.0f : Math.max(0f, Math.min(1f, (float) data.getClassXp() / needed));
        g.fill(x + 6, nextY, x + 6 + barW, nextY + 5, 0xFF1F1D2B);
        g.fill(x + 6, nextY, x + 6 + (int) (barW * xpRatio), nextY + 5, 0xFFF59E0B);

        if (data.getSkillPoints() > 0) {
            String pts = "Очки: " + data.getSkillPoints() + " [K]";
            g.drawString(font, pts, x + width - font.width(pts) - 6, nextY + 7, 0x7CFC90, true);
        }
        nextY += 8;

        // Полоска маны
        if (data.getMaxMana() > 0) {
            nextY += 3;
            float ratio = Math.max(0f, Math.min(1f, data.getMana() / data.getMaxMana()));
            g.fill(x + 6, nextY, x + 6 + barW, nextY + 7, 0xFF1A2238);
            g.fill(x + 6, nextY, x + 6 + (int) (barW * ratio), nextY + 7, 0xFF3A86FF);
            String manaTxt = (int) data.getMana() + "/" + (int) data.getMaxMana();
            g.drawString(font, manaTxt, x + 9, nextY - 1, 0xE0F0FF, false);
            nextY += 11;
        } else {
            nextY += 6;
        }

        // Выбранная активная способность + [Z/X]
        RpgAbility selected = data.getSelectedAbility();
        if (selected != null) {
            String abName = selected.getDisplayName().getString();
            if (font.width(abName) > width - 38) {
                abName = font.plainSubstrByWidth(abName, width - 44) + "..";
            }
            g.drawString(font, abName, x + 6, nextY, selected.getColor(), true);
            g.drawString(font, "[Z/X]", x + width - font.width("[Z/X]") - 6, nextY, 0x94A3B8, false);
            nextY += 11;
        }

        // Статус КД / Ярость / Стойка
        String status;
        int statusColor;
        if (data.isRaging()) {
            int sec = (int) Math.ceil(data.getRageTicks() / 20.0);
            status = Component.translatable("hud.astralclasses.rage", sec).getString();
            statusColor = 0xFF7043;
        } else if (data.getAbilityCooldownTicks() > 0) {
            int sec = (int) Math.ceil(data.getAbilityCooldownTicks() / 20.0);
            status = "[R] КД: " + sec + "с";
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
