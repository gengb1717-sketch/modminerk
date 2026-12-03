package com.astralclasses.client.gui;

import com.astralclasses.client.ClientClassCache;
import com.astralclasses.data.PlayerClassData;
import com.astralclasses.data.RpgArchetype;
import com.astralclasses.network.SelectArchetypePayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.List;

public class ArchetypeSelectionScreen extends Screen {

    public ArchetypeSelectionScreen() {
        super(Component.translatable("screen.astralclasses.archetype.title"));
    }

    @Override
    protected void init() {
        PlayerClassData data = ClientClassCache.get();
        List<RpgArchetype> archetypes = data.getRpgClass().getArchetypes();
        int playerLevel = Minecraft.getInstance().player != null ? Minecraft.getInstance().player.experienceLevel : 0;
        boolean canPick = data.hasClass() && !data.hasArchetype() && playerLevel >= RpgArchetype.UNLOCK_LEVEL;

        int cardW = Math.min(145, (this.width - 40) / 3);
        int gap = 10;
        int totalW = cardW * archetypes.size() + gap * Math.max(0, archetypes.size() - 1);
        int startX = (this.width - totalW) / 2;
        int cardTop = Math.max(54, this.height / 2 - 75);
        int cardH = 135;

        for (int i = 0; i < archetypes.size(); i++) {
            final RpgArchetype arch = archetypes.get(i);
            int cx = startX + i * (cardW + gap);

            Button btn = Button.builder(
                            Component.translatable("screen.astralclasses.archetype.select_btn"),
                            b -> {
                                PacketDistributor.sendToServer(new SelectArchetypePayload(arch.name()));
                                this.onClose();
                            })
                    .bounds(cx + 10, cardTop + cardH - 26, cardW - 20, 18)
                    .build();
            btn.active = canPick;
            addRenderableWidget(btn);
        }

        addRenderableWidget(Button.builder(
                        Component.translatable("screen.astralclasses.archetype.close"),
                        b -> this.onClose())
                .bounds((this.width - 100) / 2, cardTop + cardH + 14, 100, 20)
                .build());
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        g.fill(0, 0, this.width, this.height, 0xCC0A0D16);

        PlayerClassData data = ClientClassCache.get();
        int playerLevel = Minecraft.getInstance().player != null ? Minecraft.getInstance().player.experienceLevel : 0;

        g.drawCenteredString(this.font,
                data.getRpgClass().getDisplayName(),
                this.width / 2, 16, data.getRpgClass().getColor());

        Component statusLine;
        int statusColor;
        if (data.hasArchetype()) {
            statusLine = Component.translatable("screen.astralclasses.archetype.chosen", data.getArchetype().getDisplayName());
            statusColor = 0x7CFC90;
        } else if (playerLevel < RpgArchetype.UNLOCK_LEVEL) {
            statusLine = Component.translatable("screen.astralclasses.archetype.locked", RpgArchetype.UNLOCK_LEVEL, playerLevel);
            statusColor = 0xFF8A80;
        } else {
            statusLine = Component.translatable("screen.astralclasses.archetype.ready");
            statusColor = 0xFFD54F;
        }
        g.drawCenteredString(this.font, statusLine, this.width / 2, 32, statusColor);

        List<RpgArchetype> archetypes = data.getRpgClass().getArchetypes();
        int cardW = Math.min(145, (this.width - 40) / 3);
        int gap = 10;
        int totalW = cardW * archetypes.size() + gap * Math.max(0, archetypes.size() - 1);
        int startX = (this.width - totalW) / 2;
        int cardTop = Math.max(54, this.height / 2 - 75);
        int cardH = 135;

        for (int i = 0; i < archetypes.size(); i++) {
            RpgArchetype arch = archetypes.get(i);
            int cx = startX + i * (cardW + gap);
            boolean isChosen = data.getArchetype() == arch;

            g.fill(cx, cardTop, cx + cardW, cardTop + cardH, isChosen ? 0xE01B2938 : 0xC0121622);
            g.renderOutline(cx, cardTop, cardW, cardH, isChosen ? (0xFF000000 | arch.getColor()) : 0xFF343D52);

            g.drawCenteredString(this.font, arch.getDisplayName(), cx + cardW / 2, cardTop + 10, arch.getColor());

            int y = cardTop + 28;
            List<FormattedCharSequence> lines = this.font.split(arch.getDescription(), cardW - 14);
            for (int l = 0; l < Math.min(7, lines.size()); l++) {
                g.drawString(this.font, lines.get(l), cx + 7, y, 0xD4DCEB, false);
                y += 11;
            }
        }
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
    }
}
