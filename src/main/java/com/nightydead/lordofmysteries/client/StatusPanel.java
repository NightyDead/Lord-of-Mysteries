package com.nightydead.lordofmysteries.client;

import com.nightydead.lordofmysteries.skills.ModSkills;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

/** 实际 HUD 和拖动预览共用排版。只变换身份、状态条与倒计时，不移动准星提示。 */
public final class StatusPanel {
    private static final int MARGIN = 10;
    private static final int BAR = 100;
    private static final String HUD = "hud.lordofmysteries.";
    private record Line(Component text, int color, int y, int fill, int barColor) {}
    private final List<Line> lines = new ArrayList<>(8);
    private int height;

    public StatusPanel() {
        String pathway = ClientDataCache.getPathway();
        int sequence = ClientDataCache.getSequence();
        boolean mortal = pathway == null || pathway.equalsIgnoreCase("none") || sequence >= 10;
        if (mortal) {
            text(Component.translatable(HUD + "identity.mortal"), 0xFFAAAAAA, 15);
        } else {
            if (ClientDataCache.isSpiritVisionActive()) {
                text(Component.translatable(HUD + "vision.running"), 0xFF55FFFF, 12);
            }
            var identity = Component.translatable(HUD + "identity.format",
                    Component.translatable("pathway.lordofmysteries." + pathway), sequence);
            text(sequence <= 4 ? Component.literal("👑 ").append(identity) : identity,
                    sequence <= 4 ? 0xFFFFAA00 : sequence <= 7 ? 0xFF55FFFF : 0xFF55FF55, 15);
        }
        int sanity = ClientDataCache.getSanity();
        bar("sanity", sanity, ClientDataCache.getMaxSanity(),
                sanity <= 30 ? 0xFFAA0000 : sanity <= 70 ? 0xFFFFAA00 : 0xFFFFFFFF, 0xFFFF5555);
        if (!mortal && ClientDataCache.getMaxSpirituality() > 0) {
            bar("spirituality", ClientDataCache.getSpirituality(), ClientDataCache.getMaxSpirituality(),
                    0xFFCC55FF, 0xFF5555FF);
            int digestion = ClientDataCache.getDigestion(), max = ClientDataCache.getMaxDigestion();
            bar("digestion", digestion, max, digestion >= max ? 0xFFFFFF55 : 0xFF55FFFF, 0xFF55FF55);
        }
        if (ClientDataCache.isAssassin() && AssassinVision.hasAssassinView()) {
            var state = ClientDataCache.getAssassinState();
            String status = AssassinVision.isTargetAlerted() ? "alerted" : state.hidden() ? "hidden" : "exposed";
            text(Component.translatable(HUD + "assassin." + status), assassinColor(), 13);
            timer(ModSkills.LIGHTNESS, state.lightnessTicks(), state.lightnessCooldown());
            timer(ModSkills.MIGHTY_BLOW, state.blowTicks(), state.blowCooldown());
        }
    }

    static int assassinColor() {
        return AssassinVision.isTargetAlerted() ? 0xFFFF8078 :
                ClientDataCache.getAssassinState().hidden() ? 0xFF98DFD3 : 0xFFE2D4B8;
    }

    private void text(Component label, int color, int spacing) {
        lines.add(new Line(label, color, height, -1, 0));
        height += spacing;
    }

    private void bar(String key, int value, int max, int color, int barColor) {
        int fill = max > 0 ? (int) (Math.clamp((float) value / max, 0, 1) * BAR) : 0;
        lines.add(new Line(Component.translatable(HUD + key + ".text", value, max), color, height, fill, barColor));
        height += 18;
    }

    private void timer(ModSkills.SkillEntry skill, int active, int cooldown) {
        if (active <= 0 && cooldown <= 0) return;
        int seconds = Math.ceilDiv(active > 0 ? active : cooldown, 20);
        text(active > 0 ? Component.translatable(HUD + "assassin." + skill.id(), seconds)
                : Component.translatable(HUD + "assassin.cooldown", skill.name(), seconds),
                active > 0 ? skill.color() : 0xFFB1ABB9, 12);
    }

    public record Bounds(int x, int y, int width, int height, int travelX, int travelY) {
        public ClientPreferences.Layout move(double left, double top, int scale) {
            return new ClientPreferences.Layout(fraction(left, travelX), fraction(top, travelY), scale);
        }

        private static double fraction(double pos, int travel) {
            return travel == 0 ? 0 : Math.clamp((pos - MARGIN) / travel, 0, 1);
        }
    }

    public Bounds draw(GuiGraphics graphics, Font font, ClientPreferences.Layout layout, boolean editing) {
        int width = BAR;
        for (var line : lines) width = Math.max(width, font.width(line.text) + 1);
        int availableX = Math.max(1, graphics.guiWidth() - MARGIN * 2);
        int availableY = Math.max(1, graphics.guiHeight() - MARGIN * 2);
        float scale = Math.min(layout.scale() / 100F, Math.min((float) availableX / width, (float) availableY / height));
        int w = (int) Math.ceil(width * scale), h = (int) Math.ceil(height * scale);
        int travelX = Math.max(0, availableX - w), travelY = Math.max(0, availableY - h);
        int x = MARGIN + (int) Math.round(layout.x() * travelX);
        int y = MARGIN + (int) Math.round(layout.y() * travelY);
        if (editing) {
            graphics.fill(x - 5, y - 5, x + w + 5, y + h + 5, 0xC0181421);
            graphics.renderOutline(x - 5, y - 5, w + 10, h + 10, 0xFFD9B66B);
        }
        graphics.pose().pushPose();
        graphics.pose().translate(x, y, 0);
        graphics.pose().scale(scale, scale, 1);
        for (var line : lines) {
            graphics.drawString(font, line.text, 0, line.y, line.color, true);
            if (line.fill < 0) continue;
            graphics.fill(0, line.y + 10, BAR, line.y + 14, 0x55555555);
            graphics.fill(0, line.y + 10, line.fill, line.y + 14, line.barColor);
        }
        graphics.pose().popPose();
        return new Bounds(x, y, w, h, travelX, travelY);
    }
}
