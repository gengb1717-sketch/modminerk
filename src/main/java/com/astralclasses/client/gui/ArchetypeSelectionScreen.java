package com.astralclasses.client.gui;

import com.astralclasses.client.ClientClassCache;
import com.astralclasses.data.PlayerClassData;
import com.astralclasses.data.RpgArchetype;
import com.astralclasses.data.SkillNode;
import com.astralclasses.network.SelectArchetypePayload;
import com.astralclasses.network.UpgradeSkillPayload;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.List;

public class ArchetypeSelectionScreen extends Screen {
    private static final int TAB_CLASS_TREE = 0;
    private static final int TAB_ARCHETYPE = 1;
    private static final int TAB_ARCHETYPE_TREE = 2;

    private int activeTab = TAB_CLASS_TREE;

    public ArchetypeSelectionScreen() {
        super(Component.translatable("screen.astralclasses.archetype.title"));
    }

    public void refreshFromSync() {
        this.rebuildWidgets();
    }

    @Override
    protected void init() {
        PlayerClassData data = ClientClassCache.get();

        // Верхние вкладки
        int tabW = 114;
        int tabGap = 6;
        int totalTabW = tabW * 3 + tabGap * 2;
        int tabStartX = (this.width - totalTabW) / 2;
        int tabY = 34;

        Button tabClass = Button.builder(Component.literal("Древо класса"), b -> {
            this.activeTab = TAB_CLASS_TREE;
            this.rebuildWidgets();
        }).bounds(tabStartX, tabY, tabW, 18).build();
        tabClass.active = (activeTab != TAB_CLASS_TREE);
        addRenderableWidget(tabClass);

        Button tabArch = Button.builder(Component.literal("Архетипы"), b -> {
            this.activeTab = TAB_ARCHETYPE;
            this.rebuildWidgets();
        }).bounds(tabStartX + tabW + tabGap, tabY, tabW, 18).build();
        tabArch.active = (activeTab != TAB_ARCHETYPE);
        addRenderableWidget(tabArch);

        Button tabArchTree = Button.builder(Component.literal("Древо архетипа"), b -> {
            this.activeTab = TAB_ARCHETYPE_TREE;
            this.rebuildWidgets();
        }).bounds(tabStartX + (tabW + tabGap) * 2, tabY, tabW, 18).build();
        tabArchTree.active = (activeTab != TAB_ARCHETYPE_TREE) && data.hasArchetype();
        addRenderableWidget(tabArchTree);

        // Контент активной вкладки
        if (activeTab == TAB_CLASS_TREE) {
            initSkillTreeWidgets(SkillNode.getClassTree(data.getRpgClass()), data);
        } else if (activeTab == TAB_ARCHETYPE) {
            initArchetypeWidgets(data);
        } else if (activeTab == TAB_ARCHETYPE_TREE) {
            initSkillTreeWidgets(SkillNode.getArchetypeTree(data.getArchetype()), data);
        }

        // Нижние кнопки: Открыть навыки [Z] и Закрыть
        int bottomY = this.height - 28;
        addRenderableWidget(Button.builder(Component.literal("Меню навыков [Z]"), b -> {
            if (this.minecraft != null) {
                this.minecraft.setScreen(new AbilitySelectionScreen());
            }
        }).bounds(this.width / 2 - 115, bottomY, 110, 20).build());

        addRenderableWidget(Button.builder(Component.translatable("screen.astralclasses.archetype.close"), b -> this.onClose())
                .bounds(this.width / 2 + 5, bottomY, 110, 20).build());
    }

    private void initSkillTreeWidgets(List<SkillNode> nodes, PlayerClassData data) {
        if (nodes.isEmpty()) return;
        int maxCol = nodes.stream().mapToInt(SkillNode::getCol).max().orElse(2);
        int cols = Math.max(3, maxCol + 1);
        int gapX = 8;
        int gapY = 10;
        int cardW = Math.min(126, (this.width - 36 - gapX * (cols - 1)) / cols);
        int cardH = 74;
        int totalW = cols * cardW + (cols - 1) * gapX;
        int startX = (this.width - totalW) / 2;
        int startY = 66;

        for (SkillNode node : nodes) {
            int cx = startX + node.getCol() * (cardW + gapX);
            int cy = startY + node.getRow() * (cardH + gapY);
            int rank = data.getSkillRank(node.getId());
            boolean maxed = rank >= node.getMaxRank();
            boolean canUp = data.canUpgradeSkill(node);

            String label = maxed ? "МАКС" : (canUp ? "Улучшить (" + rank + "/" + node.getMaxRank() + ")" : rank + "/" + node.getMaxRank());
            Button btn = Button.builder(Component.literal(label), b ->
                            PacketDistributor.sendToServer(new UpgradeSkillPayload(node.getId())))
                    .bounds(cx + 6, cy + cardH - 21, cardW - 12, 16)
                    .build();
            btn.active = canUp;
            addRenderableWidget(btn);
        }
    }

    private void initArchetypeWidgets(PlayerClassData data) {
        List<RpgArchetype> archetypes = data.getRpgClass().getArchetypes();
        boolean canPick = data.hasClass() && !data.hasArchetype() && data.getClassLevel() >= RpgArchetype.UNLOCK_LEVEL;

        int cardW = Math.min(145, (this.width - 40) / 3);
        int gap = 10;
        int totalW = cardW * archetypes.size() + gap * Math.max(0, archetypes.size() - 1);
        int startX = (this.width - totalW) / 2;
        int cardTop = 78;
        int cardH = 135;

        for (int i = 0; i < archetypes.size(); i++) {
            final RpgArchetype arch = archetypes.get(i);
            int cx = startX + i * (cardW + gap);

            Button btn = Button.builder(
                            Component.translatable("screen.astralclasses.archetype.select_btn"),
                            b -> {
                                PacketDistributor.sendToServer(new SelectArchetypePayload(arch.name()));
                                this.activeTab = TAB_ARCHETYPE_TREE;
                            })
                    .bounds(cx + 10, cardTop + cardH - 26, cardW - 20, 18)
                    .build();
            btn.active = canPick;
            addRenderableWidget(btn);
        }
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        g.fill(0, 0, this.width, this.height, 0xD20A0D16);
        PlayerClassData data = ClientClassCache.get();

        // Шапка: Класс, Уровень, Опыт, Очки навыков
        String titleLine = data.getRpgClass().getDisplayName().getString()
                + (data.hasArchetype() ? " • " + data.getArchetype().getDisplayName().getString() : "");
        g.drawCenteredString(this.font, titleLine, this.width / 2, 8, data.getRpgClass().getColor());

        String statsLine = "Уровень класса: " + data.getClassLevel()
                + " (" + data.getClassXp() + "/" + data.getXpForNextLevel() + " опыта)"
                + "   |   Очки навыков: " + data.getSkillPoints();
        g.drawCenteredString(this.font, statsLine, this.width / 2, 20, data.getSkillPoints() > 0 ? 0x7CFC90 : 0xCBD5E1);

        if (activeTab == TAB_CLASS_TREE) {
            renderSkillTreeCards(g, SkillNode.getClassTree(data.getRpgClass()), data);
        } else if (activeTab == TAB_ARCHETYPE) {
            renderArchetypeCards(g, data);
        } else if (activeTab == TAB_ARCHETYPE_TREE) {
            renderSkillTreeCards(g, SkillNode.getArchetypeTree(data.getArchetype()), data);
        }
    }

    private void renderSkillTreeCards(GuiGraphics g, List<SkillNode> nodes, PlayerClassData data) {
        if (nodes.isEmpty()) {
            g.drawCenteredString(this.font, "Выберите архетип на 10-м уровне класса, чтобы открыть это древо.",
                    this.width / 2, this.height / 2 - 10, 0x94A3B8);
            return;
        }

        int maxCol = nodes.stream().mapToInt(SkillNode::getCol).max().orElse(2);
        int cols = Math.max(3, maxCol + 1);
        int gapX = 8;
        int gapY = 10;
        int cardW = Math.min(126, (this.width - 36 - gapX * (cols - 1)) / cols);
        int cardH = 74;
        int totalW = cols * cardW + (cols - 1) * gapX;
        int startX = (this.width - totalW) / 2;
        int startY = 66;

        // Сначала рисуем линии-связи к требованиям
        for (SkillNode node : nodes) {
            if (node.getPrerequisiteId() == null) continue;
            SkillNode pre = SkillNode.fromId(node.getPrerequisiteId());
            if (pre == null || !nodes.contains(pre)) continue;
            int x1 = startX + pre.getCol() * (cardW + gapX) + cardW / 2;
            int y1 = startY + pre.getRow() * (cardH + gapY) + cardH;
            int x2 = startX + node.getCol() * (cardW + gapX) + cardW / 2;
            int y2 = startY + node.getRow() * (cardH + gapY);
            int lineColor = data.getSkillRank(pre.getId()) > 0 ? 0xFF7CFC90 : 0xFF475569;
            int midY = (y1 + y2) / 2;
            g.fill(x1 - 1, y1, x1 + 1, midY + 1, lineColor);
            g.fill(Math.min(x1, x2), midY - 1, Math.max(x1, x2) + 1, midY + 1, lineColor);
            g.fill(x2 - 1, midY, x2 + 1, y2, lineColor);
        }

        // Карточки узлов
        for (SkillNode node : nodes) {
            int cx = startX + node.getCol() * (cardW + gapX);
            int cy = startY + node.getRow() * (cardH + gapY);
            int rank = data.getSkillRank(node.getId());
            boolean unlocked = rank > 0;
            boolean canUp = data.canUpgradeSkill(node);

            int bg = unlocked ? 0xE6182436 : (canUp ? 0xDC141C2B : 0xC810131E);
            int border = unlocked ? (0xFF000000 | node.getColor()) : (canUp ? 0xFF7CFC90 : 0xFF334155);

            g.fill(cx, cy, cx + cardW, cy + cardH, bg);
            g.renderOutline(cx, cy, cardW, cardH, border);

            // Название
            String title = node.getDisplayName().getString();
            if (this.font.width(title) > cardW - 10) {
                title = this.font.plainSubstrByWidth(title, cardW - 16) + "..";
            }
            g.drawCenteredString(this.font, title, cx + cardW / 2, cy + 5, node.getColor());

            // Описание
            int textY = cy + 17;
            List<FormattedCharSequence> lines = this.font.split(node.getDescription(), cardW - 10);
            for (int l = 0; l < Math.min(3, lines.size()); l++) {
                g.drawString(this.font, lines.get(l), cx + 5, textY, 0xD0D8E8, false);
                textY += 10;
            }
        }
    }

    private void renderArchetypeCards(GuiGraphics g, PlayerClassData data) {
        Component statusLine;
        int statusColor;
        if (data.hasArchetype()) {
            statusLine = Component.translatable("screen.astralclasses.archetype.chosen", data.getArchetype().getDisplayName());
            statusColor = 0x7CFC90;
        } else if (data.getClassLevel() < RpgArchetype.UNLOCK_LEVEL) {
            statusLine = Component.translatable("screen.astralclasses.archetype.locked", RpgArchetype.UNLOCK_LEVEL, data.getClassLevel());
            statusColor = 0xFF8A80;
        } else {
            statusLine = Component.translatable("screen.astralclasses.archetype.ready");
            statusColor = 0xFFD54F;
        }
        g.drawCenteredString(this.font, statusLine, this.width / 2, 60, statusColor);

        List<RpgArchetype> archetypes = data.getRpgClass().getArchetypes();
        int cardW = Math.min(145, (this.width - 40) / 3);
        int gap = 10;
        int totalW = cardW * archetypes.size() + gap * Math.max(0, archetypes.size() - 1);
        int startX = (this.width - totalW) / 2;
        int cardTop = 78;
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
