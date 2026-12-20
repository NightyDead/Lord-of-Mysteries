package com.nightydead.lordofmysteries.client.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.ObjectSelectionList;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/** 目录和正文独立滚动，长名称沿用原版的滚动文字和键盘导航。 */
final class KnowledgeIndex extends ObjectSelectionList<KnowledgeIndex.Entry> {
    KnowledgeIndex(Minecraft client, int x, int y, int width, int height) {
        super(client, width, height, y, 22);
        setX(x);
    }

    void add(String id, ItemStack icon, Component name, Runnable showPage) {
        addEntry(new Entry(id, icon, name, showPage));
    }

    void open(String preferred) {
        Entry entry = children().stream().filter(e -> e.id.equals(preferred)).findFirst().orElseGet(this::getFirstElement);
        setSelected(entry);
        ensureVisible(entry);
    }

    @Override
    public void setSelected(Entry entry) {
        if (entry == getSelected()) return;
        super.setSelected(entry);
        if (entry != null) entry.showPage.run();
    }

    @Override
    public int getRowWidth() {
        return getWidth() - (scrollbarVisible() ? 14 : 6);
    }

    @Override
    protected int getScrollbarPosition() {
        return getRight() - 6;
    }

    @Override
    protected void renderListBackground(GuiGraphics graphics) {
        graphics.fill(getX(), getY(), getRight(), getBottom(), KnowledgeScreen.HEADER);
    }

    @Override
    protected void renderListSeparators(GuiGraphics graphics) {}

    @Override
    protected void renderSelection(GuiGraphics graphics, int y, int width, int height, int outer, int inner) {
        int x = getRowLeft() - 3;
        graphics.fill(x, y - 2, x + width, y + height + 1, KnowledgeScreen.BORDER);
        graphics.fill(x, y - 2, x + 2, y + height + 1, KnowledgeScreen.GOLD);
    }

    final class Entry extends ObjectSelectionList.Entry<Entry> {
        final String id;
        private final ItemStack icon;
        private final Component name;
        private final Runnable showPage;

        Entry(String id, ItemStack icon, Component name, Runnable showPage) {
            this.id = id;
            this.icon = icon;
            this.name = name;
            this.showPage = showPage;
        }

        @Override
        public Component getNarration() {
            return name;
        }

        @Override
        public void render(GuiGraphics graphics, int index, int y, int x, int width, int height,
                           int mouseX, int mouseY, boolean hovered, float partialTick) {
            boolean selected = getSelected() == this;
            if (hovered && !selected) {
                graphics.fill(x - 3, y - 2, x + width - 3, y + height + 1, KnowledgeScreen.CARD);
            }
            graphics.renderFakeItem(icon, x, y + 1);
            AbstractWidget.renderScrollingString(graphics, minecraft.font, name, x + 20,
                    x + 20, y, x + width - 5, y + height, selected || hovered ? KnowledgeScreen.GOLD : KnowledgeScreen.BODY);
        }
    }
}
