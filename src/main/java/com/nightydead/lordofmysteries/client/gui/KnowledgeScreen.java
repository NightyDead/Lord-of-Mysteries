package com.nightydead.lordofmysteries.client.gui;

import com.nightydead.lordofmysteries.LordofMysteries;
import com.nightydead.lordofmysteries.client.ClientDataCache;
import com.nightydead.lordofmysteries.client.ModKeyMappings;
import com.nightydead.lordofmysteries.data.PotionRecipeData;
import com.nightydead.lordofmysteries.data.PotionRecipeRegistry;
import com.nightydead.lordofmysteries.item.ModItems;
import com.nightydead.lordofmysteries.skills.ModSkills;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;

/** 知识之书。标题固定在顶部，身份、技能与配方在同一视口内滚动。 */
public class KnowledgeScreen extends Screen {

    /** 界面标题本地化键 */
    private static final String TEXT_KEY = "screen.lordofmysteries.knowledge";
    /** 主面板背景色（深紫黑） */
    private static final int PANEL = 0xFF181421;
    /** 页眉与滚动条槽背景色 */
    private static final int HEADER = 0xFF231B2E;
    /** 卡片背景色 */
    private static final int CARD = 0xFF241E30;
    /** 描边色 */
    private static final int BORDER = 0xFF483C51;
    /** 金色强调色（标题与高亮） */
    private static final int GOLD = 0xFFD9B66B;
    /** 正文文字色 */
    private static final int BODY = 0xFFE9DFD5;
    /** 次要/弱化文字色 */
    private static final int MUTED = 0xFFAA9FB8;
    /** 面板内边距 */
    private static final int PANEL_PADDING = 10;
    /** 卡片内边距 */
    private static final int CARD_PADDING = 7;
    /** 卡片之间的垂直间距 */
    private static final int CARD_GAP = 5;
    /** 滚动条滑块宽度 */
    private static final int THUMB_WIDTH = 5;
    /** 图标标准尺寸 */
    private static final int ICON_SIZE = 16;

    /** 页眉展示的知识之书图标 */
    private final ItemStack bookIcon = new ItemStack(ModItems.KNOWLEDGE_VESSEL.get());
    /** 当前布局解析出的全部行（标题、卡片等），用于滚动渲染 */
    private final List<BookRow> rows = new ArrayList<>();
    /** 页眉标题的换行结果 */
    private List<FormattedCharSequence> headerLines = List.of();
    /** 缓存的已学习配方集合，用于判断内容是否需要重建 */
    private Set<String> cachedLearned;
    /** 缓存的上次构建时的途径 */
    private String cachedPathway;
    /** 缓存的上次构建时的序列号 */
    private int cachedSequence;

    /** 面板左边缘 X 坐标 */
    private int left;
    /** 面板上边缘 Y 坐标 */
    private int top;
    /** 面板右边缘 X 坐标 */
    private int right;
    /** 面板下边缘 Y 坐标 */
    private int bottom;
    /** 滚动内容区左边界 */
    private int contentLeft;
    /** 滚动内容区上边界 */
    private int contentTop;
    /** 滚动内容区右边界（不含滚动条） */
    private int contentRight;
    /** 滚动内容区下边界 */
    private int contentBottom;
    /** 滚动条 X 坐标 */
    private int scrollBarX;
    /** 全部内容的总高度 */
    private int contentHeight;
    /** 最大可滚动距离（0 表示无需滚动） */
    private int maxScroll;
    /** 当前滚动偏移（像素） */
    private double scrollOffset;
    /** 拖动滚动条时鼠标相对滑块顶部的偏移，-1 表示未拖动 */
    private double scrollGrabOffset = -1;

    /** 构造知识之书界面，使用本地化标题 */
    public KnowledgeScreen() {
        super(Component.translatable(TEXT_KEY));
    }

    /** 初始化界面尺寸与位置，按窗口大小自适应计算面板布局 */
    @Override
    protected void init() {
        int margin = Math.min(12, Math.min(width, height) / 16);
        int panelWidth = Math.min(446, width - 2 * margin);
        int panelHeight = Math.min(348, height - 2 * margin);
        left = (width - panelWidth) / 2;
        top = (height - panelHeight) / 2;
        right = left + panelWidth;
        bottom = top + panelHeight;
        contentLeft = left + PANEL_PADDING;
        contentTop = top + 33;
        contentBottom = bottom - PANEL_PADDING;
        scrollBarX = right - PANEL_PADDING - THUMB_WIDTH;
        contentRight = scrollBarX - 6;

        int closeX = right - PANEL_PADDING - ICON_SIZE;
        int titleX = contentLeft + ICON_SIZE + 7;
        headerLines = font.split(title, Math.max(1, closeX - titleX - 6));
        addRenderableWidget(new CloseButton(closeX, top + 7));
        cachedLearned = null;
        scrollGrabOffset = -1;
        refreshRows();
    }

    /** 打开界面时不暂停游戏 */
    @Override
    public boolean isPauseScreen() {
        return false;
    }

    /** 绘制面板背景、页眉、内容行与滚动条 */
    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(graphics, mouseX, mouseY, partialTick);
        refreshRows();
        graphics.fill(left + 2, top + 3, right + 2, bottom + 3, 0x8009080E);
        graphics.fill(left, top, right, bottom, PANEL);
        graphics.fill(left + 1, top + 1, right - 1, Math.min(contentTop - 4, bottom - 1), HEADER);
        graphics.renderOutline(left, top, right - left, bottom - top, BORDER);
        graphics.fill(left + 1, top, right - 1, top + 1, GOLD);
        graphics.fill(contentLeft, contentTop - 4, right - PANEL_PADDING, contentTop - 3, BORDER);

        graphics.renderFakeItem(bookIcon, contentLeft, top + 7);
        int titleY = top + (headerLines.size() == 1 ? 11 : 7);
        for (int i = 0; i < Math.min(2, headerLines.size()); i++) {
            graphics.drawString(font, headerLines.get(i), contentLeft + ICON_SIZE + 7,
                    titleY + i * font.lineHeight, GOLD, false);
        }

        if (contentRight > contentLeft && contentBottom > contentTop) {
            graphics.enableScissor(contentLeft, contentTop, contentRight, contentBottom);
            try {
                int originY = contentTop - (int) scrollOffset;
                for (BookRow row : rows) {
                    int y = originY + row.top();
                    if (y >= contentBottom) break;
                    if (y + row.height() > contentTop) drawRow(graphics, row, y);
                }
            } finally {
                graphics.disableScissor();
            }
            if (maxScroll > 0) {
                int thumbTop = thumbTop();
                boolean hover = overScrollBar(mouseX, mouseY) || scrollGrabOffset >= 0;
                graphics.fill(scrollBarX, contentTop, scrollBarX + THUMB_WIDTH, contentBottom, HEADER);
                graphics.fill(scrollBarX, thumbTop, scrollBarX + THUMB_WIDTH, thumbTop + thumbHeight(),
                        hover ? GOLD : 0xFF806D87);
            }
        }
    }

    /** 绘制单行内容：卡片行绘制背景/强调条/图标，随后逐行输出文本 */
    private void drawRow(GuiGraphics graphics, BookRow row, int y) {
        int x = contentLeft;
        int textY = y;
        if (row.card()) {
            graphics.fill(contentLeft, y, contentRight, y + row.height(), CARD);
            graphics.fill(contentLeft, y, contentLeft + 2, y + row.height(), row.accent());
            x += CARD_PADDING;
            textY += CARD_PADDING;
            if (!row.icon().isEmpty()) {
                graphics.renderFakeItem(row.icon(), x, y + CARD_PADDING);
                x += ICON_SIZE + 6;
            }
            if (row.lines().size() == 1 && !row.icon().isEmpty()) {
                textY += (ICON_SIZE - font.lineHeight) / 2;
            }
        }
        for (BookLine line : row.lines()) {
            graphics.drawString(font, line.text(), x, textY, line.color(), false);
            textY += lineHeight();
        }
    }

    /** 重建行布局；数据未变化时直接复用缓存，避免每帧重复构建 */
    private void refreshRows() {
        String pathway = ClientDataCache.getPathway();
        int sequence = ClientDataCache.getSequence();
        Set<String> learned = ClientDataCache.getLearnedRecipes();
        if (cachedLearned != null && cachedSequence == sequence && Objects.equals(cachedPathway, pathway)
                && cachedLearned.equals(learned)) {
            return;
        }
        cachedPathway = pathway;
        cachedSequence = sequence;
        cachedLearned = Set.copyOf(learned);
        rows.clear();
        contentHeight = 0;

        Set<RecipeKey> shown = new HashSet<>();
        if (pathway != null && !pathway.equalsIgnoreCase("none") && sequence < 10) {
            addIdentity(pathway, sequence);
            addSkills(pathway, sequence);
            addPathwayRecipes(pathway, sequence, shown);
        }
        addLearnedRecipes(learned, shown);
        if (rows.isEmpty()) {
            addCard(Component.translatable(TEXT_KEY + ".mortal"), ItemStack.EMPTY, MUTED, List.of());
        }

        maxScroll = Math.max(0, contentHeight - CARD_GAP - Math.max(0, contentBottom - contentTop));
        scrollTo(scrollOffset);
        if (maxScroll == 0) scrollGrabOffset = -1;
    }

    /** 添加"当前身份"区块：序列名称卡片 + 身份描述 */
    private void addIdentity(String pathway, int sequence) {
        String normalizedPathway = pathway.toLowerCase(Locale.ROOT);
        addHeading(Component.translatable(TEXT_KEY + ".current_identity"), GOLD);
        Item characteristic = ModItems.getPureCharacteristic(normalizedPathway, sequence);
        Component identity = Component.translatable("hud.lordofmysteries.identity.format",
                pathwayName(normalizedPathway), sequence);
        addCard(sequenceName(normalizedPathway, sequence), stackOf(characteristic), GOLD,
                List.of(new Paragraph(identity, MUTED)));
    }

    /** 添加"已掌握技能"区块，按可用技能逐个生成卡片 */
    private void addSkills(String pathway, int sequence) {
        var skills = ModSkills.getAvailableSkills(pathway, sequence);
        if (skills.isEmpty()) return;

        addHeading(Component.translatable(TEXT_KEY + ".skills"), GOLD);
        for (var skill : skills) {
            addCard(skill.name(), skill.icon().get(), skill.color(), List.of());
        }
    }

    /** 添加当前途径相关的魔药配方（当前序列与上一序列），并登记到去重集合 */
    private void addPathwayRecipes(String pathway, int sequence, Set<RecipeKey> shown) {
        var current = PotionRecipeRegistry.get(pathway, sequence);
        var previous = sequence < 9 ? PotionRecipeRegistry.get(pathway, sequence + 1) : null;
        if (current == null && previous == null) return;

        addHeading(Component.translatable(TEXT_KEY + ".pathway_recipes"), GOLD);
        if (current != null) {
            var key = new RecipeKey(pathway, sequence);
            shown.add(key);
            addRecipe(key, current);
        }
        if (previous != null) {
            var key = new RecipeKey(pathway, sequence + 1);
            shown.add(key);
            addRecipe(key, previous);
        }
    }

    /** 添加已学习但未在上方展示的配方，按途径分组、序列升序排列 */
    private void addLearnedRecipes(Set<String> learned, Set<RecipeKey> shown) {
        var grouped = new TreeMap<String, TreeSet<Integer>>();
        for (String value : learned) {
            int separator = value.indexOf(':');
            if (separator <= 0) continue;
            String pathway = value.substring(0, separator);
            try {
                int sequence = Integer.parseInt(value.substring(separator + 1));
                if (sequence >= 0 && sequence <= 9 && !shown.contains(new RecipeKey(pathway, sequence))) {
                    grouped.computeIfAbsent(pathway, ignored -> new TreeSet<>()).add(sequence);
                }
            } catch (NumberFormatException ignored) {
                // 跳过无法识别的配方记录。
            }
        }
        if (grouped.isEmpty()) return;

        addHeading(Component.translatable(TEXT_KEY + ".learned_recipes"), GOLD);
        for (var entry : grouped.entrySet()) {
            var pathway = entry.getKey();
            addHeading(pathwayName(pathway), MUTED);
            for (int sequence : entry.getValue()) {
                addRecipe(new RecipeKey(pathway, sequence), PotionRecipeRegistry.get(pathway, sequence));
            }
        }
    }

    /** 添加单条配方卡片：显示序列名、魔药图标、主/辅材料与获取方式 */
    private void addRecipe(RecipeKey key, PotionRecipeData data) {
        Component name = Component.translatable("tooltip.lordofmysteries.recipe.sequence",
                key.sequence(), sequenceName(key.pathway(), key.sequence()));
        Item potion = ModItems.getPurePotion(key.pathway(), key.sequence());
        var detail = new ArrayList<Paragraph>(3);
        if (data != null) {
            addMaterials(detail, "main_materials", data.mainMaterials());
            addMaterials(detail, "aux_materials", data.auxiliaryMaterials());
            if (data.acquisition() != null && !data.acquisition().isEmpty()) {
                detail.add(new Paragraph(Component.translatable(TEXT_KEY + ".acquisition")
                        .append(" ").append(Component.translatable(data.acquisition())), MUTED));
            }
        }
        addCard(name, stackOf(potion != null ? potion : ModItems.POTION_RECIPE.get()), GOLD, detail);
    }

    /** 将材料 ID 列表拼接成一行文本段落追加到详情中 */
    private void addMaterials(List<Paragraph> detail, String label, List<String> ids) {
        if (ids == null || ids.isEmpty()) return;
        MutableComponent text = Component.translatable(TEXT_KEY + "." + label).append(" ");
        for (int i = 0; i < ids.size(); i++) {
            if (i > 0) text.append(", ");
            text.append(materialName(ids.get(i)));
        }
        detail.add(new Paragraph(text, BODY));
    }

    /** 解析材料 ID 的本地化名称，依次尝试主材料键、辅材料键、纯水专用键，均不存在时回退为原始 ID */
    private static Component materialName(String id) {
        String prefix = "item." + LordofMysteries.MODID + ".";
        String mainKey = prefix + "main_material." + id;
        String auxKey = prefix + "auxiliary_material." + id;
        if (Language.getInstance().has(mainKey)) return Component.translatable(mainKey);
        if (Language.getInstance().has(auxKey)) return Component.translatable(auxKey);
        if (id.equals("pure_water")) return Component.translatable(prefix + "pure_water.pure_water.effect.empty");
        return Component.literal(id);
    }

    /** 构造途径名的本地化文本 */
    private static Component pathwayName(String pathway) {
        return Component.translatable("pathway." + LordofMysteries.MODID + "." + pathway);
    }

    /** 构造"途径 + 序列"名称的本地化文本 */
    private static Component sequenceName(String pathway, int sequence) {
        return Component.translatable("sequence." + LordofMysteries.MODID + "." + pathway + "." + sequence);
    }

    /** 将物品包装为物品栈；null 时返回空栈 */
    private static ItemStack stackOf(Item item) {
        return item == null ? ItemStack.EMPTY : new ItemStack(item);
    }

    /** 添加标题行（无卡片背景），自动换行并按行高累计内容高度 */
    private void addHeading(Component text, int color) {
        var lines = new ArrayList<BookLine>();
        wrap(lines, text, color, contentRight - contentLeft);
        if (!rows.isEmpty()) contentHeight += 3;
        int height = lineHeight() * lines.size();
        rows.add(new BookRow(contentHeight, height, lines, false, color, ItemStack.EMPTY));
        contentHeight += height + 2;
    }

    /** 添加卡片行：标题加若干详情段落，带图标与左侧强调条 */
    private void addCard(Component title, ItemStack icon, int accent, List<Paragraph> details) {
        var lines = new ArrayList<BookLine>();
        int textWidth = contentRight - contentLeft - 2 * CARD_PADDING - (icon.isEmpty() ? 0 : ICON_SIZE + 6);
        wrap(lines, title, BODY, textWidth);
        for (Paragraph detail : details) {
            wrap(lines, detail.text(), detail.color(), textWidth);
        }
        int height = Math.max(icon.isEmpty() ? 0 : ICON_SIZE, lineHeight() * lines.size()) + 2 * CARD_PADDING;
        rows.add(new BookRow(contentHeight, height, lines, true, accent, icon));
        contentHeight += height + CARD_GAP;
    }

    /** 按给定宽度将文本拆分为多行并追加到行列表 */
    private void wrap(List<BookLine> lines, Component text, int color, int width) {
        for (var line : font.split(text, Math.max(1, width))) {
            lines.add(new BookLine(line, color));
        }
    }

    /** 单行文字的行高（字体行高 + 行间距） */
    private int lineHeight() {
        return font.lineHeight + 3;
    }

    /** 键盘处理：再次按下快捷键关闭界面，方向键/翻页键/Home/End 滚动内容 */
    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (ModKeyMappings.KNOWLEDGE_PANEL_KEY.matches(keyCode, scanCode)) {
            onClose();
            return true;
        }
        if (maxScroll > 0) {
            int pageStep = Math.max(lineHeight(), contentBottom - contentTop - lineHeight());
            double target = switch (keyCode) {
                case GLFW.GLFW_KEY_UP -> scrollOffset - lineHeight();
                case GLFW.GLFW_KEY_DOWN -> scrollOffset + lineHeight();
                case GLFW.GLFW_KEY_PAGE_UP -> scrollOffset - pageStep;
                case GLFW.GLFW_KEY_PAGE_DOWN -> scrollOffset + pageStep;
                case GLFW.GLFW_KEY_HOME -> 0;
                case GLFW.GLFW_KEY_END -> maxScroll;
                default -> Double.NaN;
            };
            if (!Double.isNaN(target)) {
                scrollTo(target);
                return true;
            }
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    /** 鼠标滚轮滚动内容区 */
    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (maxScroll > 0 && mouseX >= left && mouseX < right && mouseY >= contentTop && mouseY < contentBottom) {
            scrollTo(scrollOffset - scrollY * 2 * lineHeight());
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    /** 鼠标点击：快捷键关闭界面；左键点击滚动条开始拖动或跳转到对应位置 */
    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (ModKeyMappings.KNOWLEDGE_PANEL_KEY.matchesMouse(button)) {
            onClose();
            return true;
        }
        if (button == GLFW.GLFW_MOUSE_BUTTON_LEFT && maxScroll > 0 && overScrollBar(mouseX, mouseY)) {
            int top = thumbTop();
            int height = thumbHeight();
            if (mouseY >= top && mouseY < top + height) {
                scrollGrabOffset = mouseY - top;
            } else {
                scrollGrabOffset = height / 2.0;
                dragThumbTo(mouseY);
            }
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    /** 鼠标松开时结束滚动条拖动 */
    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (button == GLFW.GLFW_MOUSE_BUTTON_LEFT && scrollGrabOffset >= 0) {
            scrollGrabOffset = -1;
            return true;
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }

    /** 拖动滚动条时按鼠标位置更新滚动偏移 */
    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (button == GLFW.GLFW_MOUSE_BUTTON_LEFT && scrollGrabOffset >= 0) {
            dragThumbTo(mouseY);
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    /** 判断鼠标是否位于滚动条区域内（含少量容差） */
    private boolean overScrollBar(double x, double y) {
        return x >= scrollBarX - 2 && x < scrollBarX + THUMB_WIDTH + 2 && y >= contentTop && y < contentBottom;
    }

    /** 将滚动偏移限制在 [0, maxScroll] 范围内 */
    private void scrollTo(double offset) {
        scrollOffset = Math.clamp(offset, 0.0, maxScroll);
    }

    /** 计算滚动条滑块高度，内容越多滑块越短 */
    private int thumbHeight() {
        int view = contentBottom - contentTop;
        int maxThumb = Math.max(1, view - 1);
        return Math.clamp((int) ((double) view * view / (contentHeight - CARD_GAP)),
                Math.min(13, maxThumb), maxThumb);
    }

    /** 计算滚动条滑块的顶部 Y 坐标 */
    private int thumbTop() {
        return contentTop + (int) Math.round(scrollOffset / maxScroll * (contentBottom - contentTop - thumbHeight()));
    }

    /** 根据鼠标 Y 坐标拖动滑块并换算为滚动偏移 */
    private void dragThumbTo(double mouseY) {
        int travel = contentBottom - contentTop - thumbHeight();
        if (travel > 0) {
            scrollTo((mouseY - contentTop - scrollGrabOffset) / travel * maxScroll);
        }
    }

    /** 卡片内的一个文本段落（文本 + 颜色） */
    private record Paragraph(Component text, int color) {}

    /** 已换行的一段绘制文本（字符序列 + 颜色） */
    private record BookLine(FormattedCharSequence text, int color) {}

    /**
     * 布局中的一行
     *
     * @param top    相对内容顶部的偏移
     * @param height 行高
     * @param lines  该行包含的绘制文本行
     * @param card   是否为卡片样式
     * @param accent 强调色（卡片左侧竖条 / 标题色）
     * @param icon   行图标（无图标为空栈）
     */
    private record BookRow(int top, int height, List<BookLine> lines, boolean card, int accent, ItemStack icon) {}

    /** 配方唯一标识：途径 + 序列（用于已展示去重） */
    private record RecipeKey(String pathway, int sequence) {}

    /** 右上角关闭按钮，悬停时高亮显示 × 符号 */
    private final class CloseButton extends Button {
        /** 在指定坐标创建关闭按钮 */
        private CloseButton(int x, int y) {
            super(x, y, ICON_SIZE, ICON_SIZE, Component.translatable("gui.back"),
                    ignored -> KnowledgeScreen.this.onClose(), DEFAULT_NARRATION);
            setTooltip(Tooltip.create(getMessage()));
        }

        /** 绘制按钮：背景 + 描边 + 居中 × 符号，悬停时使用金色高亮 */
        @Override
        protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
            boolean highlighted = isHoveredOrFocused();
            graphics.fill(getX(), getY(), getX() + getWidth(), getY() + getHeight(), highlighted ? BORDER : PANEL);
            graphics.renderOutline(getX(), getY(), getWidth(), getHeight(), highlighted ? GOLD : BORDER);
            graphics.drawCenteredString(font, "×", getX() + getWidth() / 2,
                    getY() + (getHeight() - font.lineHeight) / 2, highlighted ? GOLD : BODY);
        }
    }
}
