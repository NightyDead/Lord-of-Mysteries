package com.nightydead.lordofmysteries.client.gui;

import com.nightydead.lordofmysteries.client.ClientDataCache;
import com.nightydead.lordofmysteries.client.ClientPreferences;
import com.nightydead.lordofmysteries.client.SkillIcons;
import com.nightydead.lordofmysteries.pathway.AbilityProfile;
import com.nightydead.lordofmysteries.skills.ModSkills.SkillEntry;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

import java.util.Arrays;
import java.util.List;

import static com.nightydead.lordofmysteries.client.gui.PanelButton.*;

/** 编辑期间使用草稿。切换途径或序列时关闭旧草稿，避免覆盖新身份。 */
final class SkillSetupScreen extends Screen {
    private static final String[] DIRECTIONS = {"↑", "→", "↓", "←"};
    private final Screen parent;
    private final String pathway = ClientDataCache.getPathway();
    private final int sequence = ClientDataCache.getSequence();
    private final AbilityProfile abilities = ClientDataCache.getAbilities();
    private final List<SkillEntry> pool = ClientPreferences.pool();
    private SkillEntry[] slots = ClientPreferences.slots(pathway, pool);
    private boolean quick = ClientPreferences.quickCast();
    private boolean changed;
    private boolean automatic;
    private int selected, page, pageSize, left, top, w, h;
    private PanelButton quickButton;

    static Component text(String key, Object... args) {
        return Component.translatable("screen.lordofmysteries.setup." + key, args);
    }

    SkillSetupScreen(Screen parent) {
        super(text("title"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        w = Math.min(406, width - 20);
        int rows = Math.max(2, Math.ceilDiv(pool.size(), 2));
        h = Math.min(Math.min(149 + rows * 25, 249), height - 16);
        left = (width - w) / 2;
        top = (height - h) / 2;
        int x = left + 10, inner = w - 20;
        addRenderableWidget(new PanelButton(left + w - 99, top + 6, 89, 18, text("hud"),
                () -> minecraft.setScreen(new HudLayoutScreen(this))));
        for (int i = 0; i < slots.length; i++) {
            int index = i;
            int from = x + i * (inner + 4) / slots.length;
            int to = x + (i + 1) * (inner + 4) / slots.length;
            addRenderableWidget(new PanelButton(from, top + 32, to - from - 4, 44, text("slot", DIRECTIONS[i]),
                    () -> selected = index) {
                @Override
                protected void renderWidget(GuiGraphics g, int mx, int my, float tick) {
                    boolean focused = selected == index;
                    frame(g, focused);
                    var skill = slots[index];
                    g.drawString(font, DIRECTIONS[index], getX() + 6, getY() + 6, focused ? GOLD : MUTED, false);
                    int center = getX() + getWidth() / 2;
                    if (skill != null) SkillIcons.render(g, skill, center - 8, getY() + 6);
                    else g.drawCenteredString(font, "—", center, getY() + 10, MUTED);
                    AbstractWidget.renderScrollingString(g, font, skill == null ? text("empty") : skill.displayName(abilities), center,
                            getX() + 4, getY() + 25, getRight() - 4, getBottom() - 3, skill == null ? MUTED : skill.color());
                }

                @Override
                public boolean mouseClicked(double mx, double my, int button) {
                    if (button == GLFW.GLFW_MOUSE_BUTTON_RIGHT && isMouseOver(mx, my)) {
                        selected = index;
                        slots[index] = null;
                        edited();
                        return true;
                    }
                    return super.mouseClicked(mx, my, button);
                }
            });
        }
        pageSize = 2 * Math.max(1, (h - 149) / 25);
        page = Math.clamp(page, 0, lastPage());
        if (lastPage() > 0) {
            addRenderableWidget(new PanelButton(left + w - 50, top + 94, 18, 15, Component.literal("<"),
                    () -> turn(-1))).active = page > 0;
            addRenderableWidget(new PanelButton(left + w - 28, top + 94, 18, 15, Component.literal(">"),
                    () -> turn(1))).active = page < lastPage();
        }
        int column = (inner + 4) / 2;
        for (int i = 0; i < pageSize && page * pageSize + i < pool.size(); i++) {
            var skill = pool.get(page * pageSize + i);
            addRenderableWidget(new PanelButton(x + i % 2 * column, top + 112 + i / 2 * 25,
                    column - 4, 22, skill.displayName(abilities), () -> equip(skill)) {
                @Override
                protected void renderWidget(GuiGraphics g, int mx, int my, float tick) {
                    int slot = Arrays.asList(slots).indexOf(skill);
                    frame(g, slot == selected);
                    SkillIcons.render(g, skill, getX() + 5, getY() + 3);
                    AbstractWidget.renderScrollingString(g, font, getMessage(), getX() + 24, getX() + 25,
                            getY(), getRight() - 19, getBottom(), skill.color());
                    g.drawString(font, slot < 0 ? "+" : DIRECTIONS[slot], getRight() - 14, getY() + 7,
                            slot < 0 ? MUTED : GOLD, false);
                }
            });
        }
        int y = top + h - 29, unit = inner / 5;
        quickButton = addRenderableWidget(new PanelButton(x, y, unit * 2 - 4, 20, quickLabel(), () -> {
            quick = !quick;
            quickButton.setMessage(quickLabel());
        }));
        addRenderableWidget(new PanelButton(x + unit * 2, y, unit - 3, 20, Component.translatable("controls.reset"), () -> {
            slots = ClientPreferences.defaults(pool);
            selected = 0;
            automatic = true;
            changed = true;
        }));
        addRenderableWidget(new PanelButton(x + unit * 3, y, unit - 3, 20, Component.translatable("gui.cancel"), this::onClose));
        addRenderableWidget(new PanelButton(x + unit * 4, y, inner - unit * 4, 20, Component.translatable("gui.done"), () -> {
            if (isCurrent()) ClientPreferences.saveWheel(pathway, slots, quick, changed, automatic);
            onClose();
        }));
    }

    private void edited() {
        changed = true;
        automatic = false;
    }

    private void equip(SkillEntry skill) {
        int old = Arrays.asList(slots).indexOf(skill);
        if (old >= 0) slots[old] = slots[selected];
        slots[selected] = skill;
        edited();
    }

    private Component quickLabel() { return text(quick ? "quick" : "select"); }

    private int lastPage() { return Math.max(0, pool.size() - 1) / pageSize; }

    private void turn(int delta) {
        page = Math.clamp(page + delta, 0, lastPage());
        rebuildWidgets();
    }

    @Override
    public boolean mouseScrolled(double x, double y, double dx, double dy) {
        if (lastPage() == 0 || dy == 0) return false;
        turn(dy > 0 ? -1 : 1);
        return true;
    }

    @Override
    public void tick() {
        if (!isCurrent()) onClose();
    }

    private boolean isCurrent() {
        return pathway.equals(ClientDataCache.getPathway()) && sequence == ClientDataCache.getSequence()
                && abilities.equals(ClientDataCache.getAbilities());
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(g, mouseX, mouseY, partialTick);
        g.fill(left, top, left + w, top + h, 0xFF181421);
        g.renderOutline(left, top, w, h, BORDER);
        g.fill(left, top, left + w, top + 1, GOLD);
        int x = left + 10;
        int equipped = (int) Arrays.stream(slots).filter(java.util.Objects::nonNull).count();
        g.drawString(font, title.copy().append("   " + equipped + " / 4"), x, top + 11, GOLD, false);
        AbstractWidget.renderScrollingString(g, font, text("guide"), x, x, top + 77,
                left + w - 10, top + 93, MUTED);
        g.drawString(font, text("pool", pool.size()), x, top + 98, GOLD, false);
        if (pool.isEmpty()) g.drawString(font, text("none"), x, top + 118, MUTED, false);
        if (lastPage() > 0) g.drawString(font, (page + 1) + " / " + (lastPage() + 1), left + w - 86, top + 98, MUTED, false);
    }

    @Override
    public boolean isPauseScreen() { return false; }

    @Override
    public void onClose() { minecraft.setScreen(parent); }
}
