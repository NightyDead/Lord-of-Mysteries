package com.nightydead.lordofmysteries.client;

import com.nightydead.lordofmysteries.LordofMysteries;
import com.nightydead.lordofmysteries.client.gui.HudLayoutScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;

/**
 * 模组 HUD 覆盖层渲染器
 * 负责按本机布局绘制非凡者的神秘学核心状态面板
 */
@EventBusSubscriber(modid = LordofMysteries.MODID, value = Dist.CLIENT)
public class ModHUDOverlay {

    /**
     * HUD 覆盖层渲染回调
     * 在原版 TAB_LIST 层渲染后叠加神秘学状态面板
     * 包括身份看板、理智度、灵性值、魔药消化度等核心状态显示
     *
     * @param event GUI 层渲染事件
     */
    @SubscribeEvent
    public static void onRenderOverlay(RenderGuiLayerEvent.Post event) {
        // 仅在原版 TAB_LIST 层渲染后叠加，确保不会因虚空图层触发重复重绘
        if (!event.getName().equals(VanillaGuiLayers.TAB_LIST)) {
            return;
        }

        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui) return;

        // 当 F3 调试界面打开时隐藏模组 HUD，避免遮挡调试信息
        if (mc.getDebugOverlay().showDebugScreen()) return;

        GuiGraphics graphics = event.getGuiGraphics();
        Font font = mc.font;

        // 获取当前游戏屏幕的实际动态宽高
        int width = graphics.guiWidth();
        int height = graphics.guiHeight();

        // ==================== 👁️ 灵视全屏幽蓝滤镜特效 ====================
        // 从客户端本地数据缓存中提取灵视激活状态
        if (ClientDataCache.isSpiritVisionActive()) {
            // 使用 fill 绘制一个覆盖全屏幕的半透明灵界幽蓝色（2F 前两位为十六进制透明度，后六位为幽蓝色）
            graphics.fill(0, 0, width, height, 0x2F003366);
        }

        VisionGlowHandler.renderSenses(graphics, mc.player);

        if (!(mc.screen instanceof HudLayoutScreen)) {
            var bounds = new StatusPanel().draw(graphics, font, ClientPreferences.layout(), false);
            renderSelectedSkill(graphics, font, bounds);
            if (mc.screen == null) CauldronOverlay.render(mc, graphics, bounds);
        }
        if (mc.screen == null && AssassinVision.hasAssassinView()) {
            var state = ClientDataCache.getAssassinState();
            boolean alerted = AssassinVision.isTargetAlerted();
            if (mc.player.isShiftKeyDown() || alerted || state.blowTicks() > 0) {
                renderEye(graphics, width / 2 - 6, height / 2 - 19, StatusPanel.assassinColor(),
                        alerted ? 4 : state.hidden() ? 0 : 2);
            }
        }
    }

    /** 状态栏拖到右下角时，技能提示改放在面板上方，预览也使用相同位置。 */
    public static void renderSelectedSkill(GuiGraphics graphics, Font font, StatusPanel.Bounds panel) {
        var skill = ClientDataCache.getAvailableSelectedSkill();
        if (skill == null) return;
        int width = graphics.guiWidth(), height = graphics.guiHeight();
        Component name = skill.displayName(ClientDataCache.getAbilities());
        Component label = Component.translatable("hud.lordofmysteries.selected_skill", name);
        boolean narrow = width - font.width(label) - 29 < width / 2 + 96;
        if (narrow) label = name;
        int textX = width - font.width(label) - 10;
        int iconX = narrow ? width - 26 : textX - 19;
        int y = height - 29;
        int top = narrow ? y - 11 : y;
        if (panel.x() + panel.width() + 6 > Math.min(iconX, textX) && panel.y() + panel.height() + 6 > top) {
            if (panel.y() >= (narrow ? 39 : 28)) {
                y = panel.y() - 25;
            } else {
                // 极小窗口与大缩放下，面板上方可能放不下提示。
                int shift = Math.max(0, width - panel.x());
                textX = Math.max(23, textX - shift);
                iconX = textX - 19;
                y = Math.max(18, height - 70);
            }
        }
        SkillIcons.render(graphics, skill, iconX, y);
        graphics.drawString(font, label, textX, narrow ? y - 11 : y + 4, skill.color(), true);
    }

    /** 闭眼为藏身，半睁为未藏身，睁眼仅表示当前目标正在追击自己。 */
    private static void renderEye(GuiGraphics graphics, int x, int y, int color, int opening) {
        graphics.fill(x - 1, y - 5, x + 14, y + 6, 0xA0181421);
        graphics.fill(x, y, x + 2, y + 1, color);
        graphics.fill(x + 11, y, x + 13, y + 1, color);
        if (opening == 0) {
            graphics.fill(x + 2, y + 1, x + 11, y + 2, color);
            graphics.fill(x + 2, y + 2, x + 3, y + 3, color);
            graphics.fill(x + 6, y + 2, x + 7, y + 4, color);
            graphics.fill(x + 10, y + 2, x + 11, y + 3, color);
            return;
        }
        for (int offset = 1; offset < opening; offset++) {
            graphics.fill(x + offset, y - offset, x + offset + 2, y - offset + 1, color);
            graphics.fill(x + offset, y + offset, x + offset + 2, y + offset + 1, color);
            graphics.fill(x + 11 - offset, y - offset, x + 13 - offset, y - offset + 1, color);
            graphics.fill(x + 11 - offset, y + offset, x + 13 - offset, y + offset + 1, color);
        }
        graphics.fill(x + opening, y - opening, x + 13 - opening, y - opening + 1, color);
        graphics.fill(x + opening, y + opening, x + 13 - opening, y + opening + 1, color);
        graphics.fill(x + 5, y - opening + 2, x + 8, y + opening - 1, color);
    }
}
