package com.nightydead.lordofmysteries.client;

import com.nightydead.lordofmysteries.LordofMysteries;
import com.nightydead.lordofmysteries.block.AlchemyCauldronBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.InputEvent;

import java.lang.ref.WeakReference;
import java.util.List;

/** 仅读取同步到本机的锅内物品。每次投料单独占一行，保留重复项和原始顺序。 */
@EventBusSubscriber(modid = LordofMysteries.MODID, value = Dist.CLIENT)
public final class CauldronOverlay {
    private static final String KEY = "screen.lordofmysteries.cauldron.";
    private static final int MARGIN = 8;
    private static final int BOTTOM_SPACE = 56;
    private static final int HEADER = 21;
    private static final int ROW = 17;
    // 不持有区块或客户端世界。切换锅时从头查看，增减材料后显示最新一件。
    private static WeakReference<AlchemyCauldronBlockEntity> shown = new WeakReference<>(null);
    private static int previousCount;
    private static int first;
    private static int maxFirst;

    private CauldronOverlay() {}

    private static AlchemyCauldronBlockEntity target(Minecraft mc) {
        if (mc.level == null || !(mc.hitResult instanceof BlockHitResult hit) || hit.getType() != HitResult.Type.BLOCK
                || !(mc.level.getBlockEntity(hit.getBlockPos()) instanceof AlchemyCauldronBlockEntity pot)
                || pot.isBrewed() || pot.isEmpty()) return null;
        return pot;
    }

    @SubscribeEvent
    public static void onScroll(InputEvent.MouseScrollingEvent event) {
        double delta = event.getScrollDeltaY();
        if (delta == 0 || maxFirst <= 0) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.player.isSpectator() || mc.screen != null || mc.getOverlay() != null
                || mc.options.hideGui || mc.getDebugOverlay().showDebugScreen()) return;
        var pot = target(mc);
        if (pot == null || !shown.refersTo(pot) || pot.getItems().size() != previousCount) return;
        first = Math.clamp(first - (int) Math.signum(delta), 0, maxFirst);
        // 到达首尾仍消费滚轮，避免翻看材料时意外切换手持物品。
        event.setCanceled(true);
    }

    static void render(Minecraft mc, GuiGraphics graphics, StatusPanel.Bounds status) {
        var pot = target(mc);
        if (pot == null || mc.player.isSpectator()) {
            if (previousCount > 0) {
                shown.clear();
                previousCount = maxFirst = 0;
            }
            return;
        }
        var items = pot.getItems();
        if (items.isEmpty()) return;

        var font = mc.font;
        var title = Component.translatable(KEY + (pot.isFull() ? "order_full" : "order"), items.size());
        var use = mc.options.keyUse.getTranslatedKeyMessage();
        var undo = Component.translatable(KEY + "withdraw", use);
        var mix = Component.translatable(KEY + "mix", mc.options.keyShift.getTranslatedKeyMessage(), use);
        var rows = new Component[items.size()];
        int width = Math.max(font.width(title), Math.max(font.width(undo), font.width(mix))) + 16;
        for (int i = 0; i < items.size(); i++) {
            rows[i] = Component.translatable(KEY + "row", i + 1, items.get(i).getHoverName());
            width = Math.max(width, font.width(rows[i]) + 34);
        }
        // 让出准星和玩家自定义的状态栏位置，小窗口下折行显示按键。
        width = Math.min(width, Math.clamp(graphics.guiWidth() / 2 - 18, 90, 210));
        var hints = font.split(undo.append("\n").append(mix), width - 16);
        int line = font.lineHeight + 1;
        int space = graphics.guiHeight() - MARGIN - BOTTOM_SPACE - HEADER - 10;
        if (space < ROW + (hints.size() + 1) * line) hints = List.of();
        space = Math.max(ROW, space - hints.size() * line);
        boolean overflow = space < ROW * items.size();
        int visible = overflow ? Math.max(1, (space - line) / ROW) : items.size();
        maxFirst = items.size() - visible;
        if (!shown.refersTo(pot)) {
            shown = new WeakReference<>(pot);
            first = 0;
        } else {
            first = previousCount != items.size() ? maxFirst : Math.min(first, maxFirst);
        }
        previousCount = items.size();
        int height = HEADER + ROW * visible + 10 + (hints.size() + (overflow ? 1 : 0)) * line;
        int x = status.x() + status.width() / 2 < graphics.guiWidth() / 2
                ? graphics.guiWidth() - width - MARGIN : MARGIN;
        int y = MARGIN;
        graphics.fill(x, y, x + width, y + height, 0xDF181421);
        graphics.renderOutline(x, y, width, height, 0xB69B8055);
        graphics.drawString(font, title, x + 8, y + 6, 0xFFE6C47B, false);
        y += HEADER;
        graphics.fill(x + 7, y - 3, x + width - 7, y - 2, 0x665E516F);
        if (overflow) {
            int track = visible * ROW - 2;
            int thumb = Math.max(6, track * visible / items.size());
            int top = y + first * (track - thumb) / maxFirst;
            graphics.fill(x + width - 5, y, x + width - 3, y + track, 0x665E516F);
            graphics.fill(x + width - 5, top, x + width - 3, top + thumb, 0xFFE6C47B);
        }
        for (int i = first; i < first + visible; i++) {
            graphics.renderItem(items.get(i), x + 6, y);
            Component row = rows[i];
            if (font.width(row) > width - 34) {
                row = Component.literal(font.plainSubstrByWidth(row.getString(), width - 34 - font.width("…")) + "…");
            }
            graphics.drawString(font, row, x + 26, y + 4, 0xFFF0EAF6, false);
            y += ROW;
        }
        graphics.fill(x + 7, y + 1, x + width - 7, y + 2, 0x665E516F);
        y += 6;
        if (overflow) {
            var range = Component.translatable(KEY + "scroll", first + 1, first + visible);
            graphics.drawString(font, range, x + 8, y, 0xFFE6C47B, false);
            y += line;
        }
        for (var hint : hints) {
            graphics.drawString(font, hint, x + 8, y, 0xFFC9BDD7, false);
            y += line;
        }
    }
}
