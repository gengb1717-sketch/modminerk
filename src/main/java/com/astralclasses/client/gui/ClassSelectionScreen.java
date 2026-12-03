package com.astralclasses.client.gui;

import com.astralclasses.data.RpgArchetype;
import com.astralclasses.data.RpgClass;
import com.astralclasses.network.SelectClassPayload;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.List;

public class ClassSelectionScreen extends Screen {
    private static final RpgClass[] PLAYABLE_CLASSES = {
            RpgClass.WARRIOR, RpgClass.BARBARIAN, RpgClass.WIZARD, RpgClass.STARCALLER
    };

    private RpgClass selectedClass = RpgClass.WARRIOR;

    public ClassSelectionScreen() {
        super(Component.translatable("screen.astralclasses.choose_class.title"));
    }

    @Override
    protected void init() {
        int cardWidth = Math.min(115, (this.width - 50) / 4);
        int gap = 8;
        int totalWidth = cardWidth * 4 + gap * 3;
        int startX = (this.width - totalWidth) / 2;
        int cardTop = Math.max(44, this.height / 2 - 95);
        int cardHeight = 165;

        for (int i = 0; i < PLAYABLE_CLASSES.length; i++) {
            final RpgClass rpgClass = PLAYABLE_CLASSES[i];
            int cx = startX + i * (cardWidth + gap);
            addRenderableWidget(Button.builder(rpgClass.getDisplayName(), btn -> this.selectedClass = rpgClass)
                    .bounds(cx + 6, cardTop + cardHeight - 24, cardWidth - 12, 18)
                    .build());
        }

        int confirmW = 160;
        addRenderableWidget(Button.builder(
                        Component.translatable("screen.astralclasses.choose_class.confirm"),
                        btn -> {
                            PacketDistributor.sendToServer(new SelectClassPayload(selectedClass.name()));
                            this.onClose();
                        })
                .bounds((this.width - confirmW) / 2, cardTop + cardHeight + 12, confirmW, 22)
                .build());
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return false; // Player must pick a starting class
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        g.fill(0, 0, this.width, this.height, 0xCC0A0D16);

        g.drawCenteredString(this.font, this.title, this.width / 2, 14, 0xFFFFFF);
        g.drawCenteredString(this.font,
                Component.translatable("screen.astralclasses.choose_class.subtitle"),
                this.width / 2, 27, 0xB8C4D9);

        int cardWidth = Math.min(115, (this.width - 50) / 4);
        int gap = 8;
        int totalWidth = cardWidth * 4 + gap * 3;
        int startX = (this.width - totalWidth) / 2;
        int cardTop = Math.max(44, this.height / 2 - 95);
        int cardHeight = 165;

        for (int i = 0; i < PLAYABLE_CLASSES.length; i++) {
            RpgClass rpgClass = PLAYABLE_CLASSES[i];
            int cx = startX + i * (cardWidth + gap);
            boolean isSelected = (rpgClass == selectedClass);

            int bgColor = isSelected ? 0xE01A2236 : 0xC0121622;
            int borderColor = isSelected ? (0xFF000000 | rpgClass.getColor()) : 0xFF343D52;

            g.fill(cx, cardTop, cx + cardWidth, cardTop + cardHeight, bgColor);
            g.renderOutline(cx, cardTop, cardWidth, cardHeight, borderColor);

            // Title
            g.drawCenteredString(this.font, rpgClass.getDisplayName(), cx + cardWidth / 2, cardTop + 8, rpgClass.getColor());

            // Stats
            int hp = (int) rpgClass.getBaseMaxHealth();
            int hearts = hp / 2;
            g.drawString(this.font,
                    Component.translatable("screen.astralclasses.choose_class.hp", hp, hearts),
                    cx + 6, cardTop + 24, 0xFF8A80, false);

            g.drawString(this.font,
                    Component.translatable("screen.astralclasses.choose_class.mana", (int) rpgClass.getBaseMaxMana()),
                    cx + 6, cardTop + 35, 0x80BFFF, false);

            // Description wrapped
            int textY = cardTop + 49;
            List<FormattedCharSequence> lines = this.font.split(rpgClass.getDescription(), cardWidth - 12);
            for (int l = 0; l < Math.min(4, lines.size()); l++) {
                g.drawString(this.font, lines.get(l), cx + 6, textY, 0xD0D8E8, false);
                textY += 10;
            }

            // Archetypes preview
            int archY = cardTop + 95;
            g.drawString(this.font,
                    Component.translatable("screen.astralclasses.choose_class.archetypes_preview"),
                    cx + 6, archY, 0xFFD54F, false);
            archY += 11;
            for (RpgArchetype arch : rpgClass.getArchetypes()) {
                g.drawString(this.font, "• " + arch.getDisplayName().getString(), cx + 6, archY, 0xC8D2E6, false);
                archY += 10;
            }
        }
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
    }
}
