package com.nightydead.lordofmysteries.client;

import com.nightydead.lordofmysteries.LordofMysteries;
import com.nightydead.lordofmysteries.skills.ModSkills;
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
 * 负责在游戏客户端界面的左上角优雅绘制非凡者的神秘学核心状态面板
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

        // 设定神秘学面板的左上角绝对基准坐标（左上角）
        int startX = 10;
        int currentY = 10;

        // ==================== 👁️ 灵视全屏幽蓝滤镜特效 ====================
        // 从客户端本地数据缓存中提取灵视激活状态
        if (ClientDataCache.isSpiritVisionActive()) {
            // 使用 fill 绘制一个覆盖全屏幕的半透明灵界幽蓝色（2F 前两位为十六进制透明度，后六位为幽蓝色）
            graphics.fill(0, 0, width, height, 0x2F003366);
        }

        VisionGlowHandler.renderSenses(graphics, mc.player);

        // 提取当前的非凡身份缓存数据
        String pathway = ClientDataCache.getPathway();
        int sequence = ClientDataCache.getSequence();

        // ==================== 👁️ 0. 神秘学身份看板 ====================
        Component identityText;
        int identityColor;

        boolean isMortal = pathway == null || pathway.equalsIgnoreCase("none") || sequence >= 10; //

        if (isMortal) {
            identityText = Component.translatable("hud.lordofmysteries.identity.mortal"); //
            identityColor = 0xFFAAAAAA; // 凡人为朴素灰色
        } else {
            // 通过统一的语言包 key 动态获取途径名称，完全解耦硬编码
            String translationKey = "pathway." + LordofMysteries.MODID + "." + pathway.toLowerCase(); //
            Component pathwayName = Component.translatable(translationKey); //
            identityText = Component.translatable("hud.lordofmysteries.identity.format", pathwayName, sequence); //

            // 根据序列层级赋予尊贵的颜色变化
            if (sequence <= 4) {
                identityText = Component.literal("👑 ").append(identityText); // 半神及以上冠以神圣冠冕
                identityColor = 0xFFFFAA00; // 尊贵金
            } else if (sequence <= 7) {
                identityColor = 0xFF55FFFF; // 中序列青色
            } else {
                identityColor = 0xFF55FF55; // 低序列绿色
            }
        }

        // 如果开启了灵视，在身份牌上方显示灵视运行标记
        if (ClientDataCache.isSpiritVisionActive() && !isMortal) {
            graphics.drawString(font, Component.translatable("hud.lordofmysteries.vision.running"), startX, currentY, 0xFF55FFFF, true);
            currentY += 12;
        }

        graphics.drawString(font, identityText, startX, currentY, identityColor, true); //
        currentY += 15; // 步进安全下移

        // ==================== 🧠 1. 理智度 (Sanity) ====================
        int sanity = ClientDataCache.getSanity();
        int maxSanity = ClientDataCache.getMaxSanity();
        int sanityColor = sanity <= 30 ? 0xFFAA0000 : (sanity <= 70 ? 0xFFFFAA00 : 0xFFFFFFFF);

        graphics.drawString(font, Component.translatable("hud.lordofmysteries.sanity.text", sanity, maxSanity),
                startX, currentY, sanityColor, true);

        // 绘制理智血条
        graphics.fill(startX, currentY + 10, startX + 100, currentY + 14, 0x55555555);
        float sanityRatio = maxSanity > 0 ? Math.clamp((float) sanity / maxSanity, 0.0F, 1.0F) : 0.0F;
        int sanityBarWidth = (int) (sanityRatio * 100);
        graphics.fill(startX, currentY + 10, startX + sanityBarWidth, currentY + 14, 0xFFFF5555);
        currentY += 18;

        // ==================== 🔮 2. 灵性值 与 魔药消化度 ====================
        int spirituality = ClientDataCache.getSpirituality(); //
        int maxSpirituality = ClientDataCache.getMaxSpirituality(); //

        // 🔮 只有当拥有最大灵性上限时（即成为了非凡者），才渲染接下来的超凡专属属性
        if (maxSpirituality > 0 && !isMortal) {
            graphics.drawString(font, Component.translatable("hud.lordofmysteries.spirituality.text", spirituality, maxSpirituality), startX, currentY, 0xFFCC55FF, true); //

            // 绘制灵性条
            graphics.fill(startX, currentY + 10, startX + 100, currentY + 14, 0x55555555); //
            float spPercent = (float) spirituality / maxSpirituality; //
            int spBarWidth = (int) (Math.clamp(spPercent, 0.0F, 1.0F) * 100); //
            graphics.fill(startX, currentY + 10, startX + spBarWidth, currentY + 14, 0xFF5555FF); //
            currentY += 18; //

            // ==================== 🌟 3. 魔药消化度 (仅非凡者可见) ====================
            int digestion = ClientDataCache.getDigestion(); //
            int maxDigestion = ClientDataCache.getMaxDigestion(); //
            int digColor = digestion >= maxDigestion ? 0xFFFFFF55 : 0xFF55FFFF; // 完全消化为金色，否则青色

            // 显示为 "魔药消化度: X / Y" 格式
            graphics.drawString(font, Component.translatable("hud.lordofmysteries.digestion.text", digestion, maxDigestion), startX, currentY, digColor, true); //

            // 绘制消化条
            graphics.fill(startX, currentY + 10, startX + 100, currentY + 14, 0x55555555); //
            float digPercent = maxDigestion > 0 ? Math.clamp((float) digestion / maxDigestion, 0.0F, 1.0F) : 0.0F;
            int digBarWidth = (int) (digPercent * 100); //
            graphics.fill(startX, currentY + 10, startX + digBarWidth, currentY + 14, digColor); //
        }

        if (ClientDataCache.isAssassin() && mc.player.isAlive() && !mc.player.isSpectator()) {
            renderAssassinStatus(graphics, font, startX, currentY + 19);
        }

        // ==================== 🎯 右下角：当前选中技能（X 键轮盘选中，C 键使用） ====================
        var selectedSkill = ClientDataCache.getAvailableSelectedSkill();
        if (selectedSkill != null) {
            Component selectedText = Component.translatable(
                    "hud.lordofmysteries.selected_skill", selectedSkill.name());
            int textX = width - font.width(selectedText) - 10;
            // 小窗口中改用两行，避开屏幕中央的原版快捷栏。
            if (ClientDataCache.isAssassin() && textX - 19 < width / 2 + 96) {
                SkillIcons.render(graphics, selectedSkill, width - 26, height - 29);
                graphics.drawString(font, selectedSkill.name(), width - font.width(selectedSkill.name()) - 10,
                        height - 40, selectedSkill.color(), true);
            } else {
                SkillIcons.render(graphics, selectedSkill, textX - 19, height - 29);
                graphics.drawString(font, selectedText, textX, height - 25, selectedSkill.color(), true);
            }
        }
    }

    private static void renderAssassinStatus(GuiGraphics graphics, Font font, int x, int y) {
        var state = ClientDataCache.getAssassinState();
        boolean alerted = AssassinVision.isTargetAlerted();
        String status = alerted ? "alerted" : state.hidden() ? "hidden" : "exposed";
        int color = alerted ? 0xFFFF8078 : state.hidden() ? 0xFF98DFD3 : 0xFFE2D4B8;
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen == null && (mc.player.isShiftKeyDown() || alerted || state.blowTicks() > 0)) {
            renderEye(graphics, graphics.guiWidth() / 2 - 6, graphics.guiHeight() / 2 - 19,
                    color, alerted ? 4 : state.hidden() ? 0 : 2);
        }
        graphics.drawString(font, Component.translatable("hud.lordofmysteries.assassin." + status), x, y, color);

        // 即使切换轮盘选择，仍能看到另一项技能的生效窗口或冷却。
        y += 13;
        if (state.lightnessTicks() > 0 || state.lightnessCooldown() > 0) {
            renderTimer(graphics, font, x, y, ModSkills.LIGHTNESS, state.lightnessTicks(), state.lightnessCooldown());
            y += 12;
        }
        if (state.blowTicks() > 0 || state.blowCooldown() > 0) {
            renderTimer(graphics, font, x, y, ModSkills.MIGHTY_BLOW, state.blowTicks(), state.blowCooldown());
        }
    }

    private static void renderTimer(GuiGraphics graphics, Font font, int x, int y, ModSkills.SkillEntry skill,
                                    int active, int cooldown) {
        int seconds = Math.ceilDiv(active > 0 ? active : cooldown, 20);
        Component text = active > 0
                ? Component.translatable("hud.lordofmysteries.assassin." + skill.id(), seconds)
                : Component.translatable("hud.lordofmysteries.assassin.cooldown", skill.name(), seconds);
        graphics.drawString(font, text, x, y, active > 0 ? skill.color() : 0xFFB1ABB9);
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
