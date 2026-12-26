package com.nightydead.lordofmysteries.client.gui;

import com.nightydead.lordofmysteries.client.ClientPreferences;
import com.nightydead.lordofmysteries.client.ClientPreferences.Layout;
import com.nightydead.lordofmysteries.client.ModHUDOverlay;
import com.nightydead.lordofmysteries.client.StatusPanel;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

/** 使用实际角色数据预览，保存前不影响本机配置。 */
public class HudLayoutScreen extends Screen {
    private final Screen parent;
    private Layout layout = ClientPreferences.layout();
    private StatusPanel.Bounds bounds;
    private final List<PanelButton> buttons = new ArrayList<>();
    private boolean dragging;
    private double grabX, grabY;

    HudLayoutScreen(Screen parent) {
        super(Component.translatable("screen.lordofmysteries.setup.hud"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        buttons.clear();
        int x = (width - 270) / 2;
        add(x, 20, Component.literal("−"), () -> scale(-5));
        add(x + 62, 20, Component.literal("+"), () -> scale(5));
        add(x + 88, 58, Component.translatable("controls.reset"), () -> layout = Layout.DEFAULT);
        add(x + 150, 58, Component.translatable("gui.cancel"), this::onClose);
        add(x + 212, 58, Component.translatable("gui.done"), () -> {
            layout.save();
            onClose();
        });
    }

    private void add(int x, int w, Component label, Runnable action) {
        buttons.add(addRenderableWidget(new PanelButton(x, 0, w, 19, label, action)));
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        g.fill(0, 0, width, height, 0x380A0711);
        bounds = new StatusPanel().draw(g, font, layout, true);
        ModHUDOverlay.renderSelectedSkill(g, font, bounds);
        // 面板靠近底部时把工具条移到上方，拖动中不挡落点。
        int y = bounds.y() + bounds.height() > height - 60 ? 8 : height - 52;
        for (var button : buttons) {
            button.visible = !dragging;
            button.setY(y + 20);
        }
        if (dragging) return;
        int x = (width - 270) / 2;
        g.fill(x - 6, y, x + 276, y + 45, 0xEF181421);
        g.renderOutline(x - 6, y, 282, 45, PanelButton.BORDER);
        g.drawCenteredString(font, Component.translatable("screen.lordofmysteries.setup.drag"), width / 2, y + 6, PanelButton.GOLD);
        g.drawCenteredString(font, layout.scale() + "%", x + 41, y + 26, PanelButton.TEXT);
        buttons.get(0).active = layout.scale() > ClientPreferences.MIN_SCALE;
        buttons.get(1).active = layout.scale() < ClientPreferences.MAX_SCALE;
    }

    private void scale(int delta) {
        layout = new Layout(layout.x(), layout.y(),
                Math.clamp(layout.scale() + delta, ClientPreferences.MIN_SCALE, ClientPreferences.MAX_SCALE));
    }

    @Override
    public boolean mouseScrolled(double x, double y, double dx, double dy) {
        if (dy == 0) return false;
        scale(dy > 0 ? 5 : -5);
        return true;
    }

    @Override
    public boolean mouseClicked(double x, double y, int button) {
        if (super.mouseClicked(x, y, button)) return true;
        if (button != GLFW.GLFW_MOUSE_BUTTON_LEFT || bounds == null || x < bounds.x() - 5
                || x > bounds.x() + bounds.width() + 5 || y < bounds.y() - 5
                || y > bounds.y() + bounds.height() + 5) return false;
        dragging = true;
        grabX = x - bounds.x();
        grabY = y - bounds.y();
        return true;
    }

    @Override
    public boolean mouseDragged(double x, double y, int button, double dx, double dy) {
        if (!dragging) return super.mouseDragged(x, y, button, dx, dy);
        layout = bounds.move(x - grabX, y - grabY, layout.scale());
        return true;
    }

    @Override
    public boolean mouseReleased(double x, double y, int button) {
        if (dragging && button == GLFW.GLFW_MOUSE_BUTTON_LEFT) {
            dragging = false;
            return true;
        }
        return super.mouseReleased(x, y, button);
    }

    @Override
    public void onClose() { minecraft.setScreen(parent); }

    @Override
    public boolean isPauseScreen() { return false; }
}
