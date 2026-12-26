package com.nightydead.lordofmysteries.client.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;

class PanelButton extends Button {
    static final int GOLD = 0xFFD9B66B;
    static final int TEXT = 0xFFEDE6DB;
    static final int MUTED = 0xFFBDB2C9;
    static final int BORDER = 0xFF54475F;

    PanelButton(int x, int y, int width, int height, Component label, Runnable action) {
        super(x, y, width, height, label, button -> action.run(), DEFAULT_NARRATION);
    }

    protected void frame(GuiGraphics g, boolean selected) {
        boolean hover = active && isHoveredOrFocused();
        g.fill(getX(), getY(), getRight(), getBottom(), selected ? 0xFF443448 : hover ? 0xFF3C3146 : 0xFF292234);
        g.renderOutline(getX(), getY(), width, height, selected || hover ? GOLD : BORDER);
    }

    @Override
    protected void renderWidget(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        frame(g, false);
        renderScrollingString(g, Minecraft.getInstance().font, 3, !active ? MUTED : isHoveredOrFocused() ? GOLD : TEXT);
    }
}
