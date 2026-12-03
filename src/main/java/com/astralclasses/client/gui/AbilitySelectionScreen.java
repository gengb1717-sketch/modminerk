package com.astralclasses.client.gui;

import com.astralclasses.client.ClientClassCache;
import com.astralclasses.data.PlayerClassData;
import com.astralclasses.data.RpgAbility;
import com.astralclasses.network.SelectAbilityPayload;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.List;

public class AbilitySelectionScreen extends Screen {

    public AbilitySelectionScreen() {
        super(Component.translatable("screen.astralclasses.abilities.title"));
    }

    public void refreshFromSync() {
        this.rebuildWidgets();
    }

    @Override
    protected void init() {
        PlayerClassData data = ClientClassCache.get();
        List<RpgAbility> abilities = data.getUnlockedAbilities();
        RpgAbility selected = data.getSelectedAbility();

        int cols = Math.min(3, Math.max(1, abilities.size()));
        int cardW = Math.min(155, (this.width - 40) / Math.max(1, cols));
        int cardH = 84;
        int gapX = 10;
        int gapY = 10;
        int totalW = cols * cardW + (cols - 1) * gapX;
        int startX = (this.width - totalW) / 2;
        int startY = 48;

        for (int i = 0; i < abilities.size(); i++) {
            final RpgAbility ab = abilities.get(i);
            int col = i % cols;
            int row = i / cols;
            int cx = startX + col * (cardW + gapX);
            int cy = startY + row * (cardH + gapY);
            boolean isSel = (ab == selected);

            int halfW = (cardW - 14) / 2;
            Button selectBtn = Button.builder(Component.literal(isSel ? "Выбрано" : "Выбрать"), b -> {
                PacketDistributor.sendToServer(new SelectAbilityPayload(ab.getId(), false));
            }).bounds(cx + 5, cy + cardH - 22, halfW, 17).build();
            selectBtn.active = !isSel;
            addRenderableWidget(selectBtn);

            Button castBtn = Button.builder(Component.literal("Применить"), b -> {
                PacketDistributor.sendToServer(new SelectAbilityPayload(ab.getId(), true));
                this.onClose();
            }).bounds(cx + 9 + halfW, cy + cardH - 22, halfW, 17).build();
            addRenderableWidget(castBtn);
        }

        int bottomY = this.height - 28;
        addRenderableWidget(Button.builder(Component.literal("Древо навыков [K]"), b -> {
            if (this.minecraft != null) {
                this.minecraft.setScreen(new ArchetypeSelectionScreen());
            }
        }).bounds(this.width / 2 - 115, bottomY, 110, 20).build());

        addRenderableWidget(Button.builder(Component.translatable("screen.astralclasses.archetype.close"), b -> this.onClose())
                .bounds(this.width / 2 + 5, bottomY, 110, 20).build());
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        g.fill(0, 0, this.width, this.height, 0xD0090C14);
        PlayerClassData data = ClientClassCache.get();
        List<RpgAbility> abilities = data.getUnlockedAbilities();
        RpgAbility selected = data.getSelectedAbility();

        g.drawCenteredString(this.font, this.title, this.width / 2, 12, 0xFFFFFF);
        g.drawCenteredString(this.font,
                Component.literal("Выберите активный навык для [R] или примените сразу • Быстрая смена: [X]"),
                this.width / 2, 26, 0x94A3B8);

        int cols = Math.min(3, Math.max(1, abilities.size()));
        int cardW = Math.min(155, (this.width - 40) / Math.max(1, cols));
        int cardH = 84;
        int gapX = 10;
        int gapY = 10;
        int totalW = cols * cardW + (cols - 1) * gapX;
        int startX = (this.width - totalW) / 2;
        int startY = 48;

        for (int i = 0; i < abilities.size(); i++) {
            RpgAbility ab = abilities.get(i);
            int col = i % cols;
            int row = i / cols;
            int cx = startX + col * (cardW + gapX);
            int cy = startY + row * (cardH + gapY);
            boolean isSel = (ab == selected);

            g.fill(cx, cy, cx + cardW, cy + cardH, isSel ? 0xE81C263B : 0xCC111623);
            g.renderOutline(cx, cy, cardW, cardH, isSel ? (0xFF000000 | ab.getColor()) : 0xFF334155);

            g.drawCenteredString(this.font, ab.getDisplayName(), cx + cardW / 2, cy + 6, ab.getColor());

            int cdSec = Math.max(1, Math.round((ab.getCooldownTicks() * data.getCooldownMultiplier()) / 20.0f));
            String meta = (ab.getManaCost() > 0 ? "Мана: " + (int) ab.getManaCost() + " • " : "") + "КД: " + cdSec + "с";
            g.drawCenteredString(this.font, meta, cx + cardW / 2, cy + 18, 0x93C5FD);

            int ty = cy + 30;
            List<FormattedCharSequence> lines = this.font.split(ab.getDescription(), cardW - 12);
            for (int l = 0; l < Math.min(3, lines.size()); l++) {
                g.drawString(this.font, lines.get(l), cx + 6, ty, 0xD0D8E8, false);
                ty += 10;
            }
        }
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
    }
}
