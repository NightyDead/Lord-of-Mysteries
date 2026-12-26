package com.nightydead.lordofmysteries.client.gui;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.nightydead.lordofmysteries.client.ClientDataCache;
import com.nightydead.lordofmysteries.client.ModKeyMappings;
import com.nightydead.lordofmysteries.client.SkillIcons;
import com.nightydead.lordofmysteries.item.ModItems;
import com.nightydead.lordofmysteries.item.custom.MainMaterialItem;
import com.nightydead.lordofmysteries.network.C2SAssassinSkillPacket;
import com.nightydead.lordofmysteries.network.C2SDivinationPacket;
import com.nightydead.lordofmysteries.network.C2SKnowledgeDivinationPacket;
import com.nightydead.lordofmysteries.network.C2SPaperKnifePacket;
import com.nightydead.lordofmysteries.network.C2SSpiritualityWallPacket;
import com.nightydead.lordofmysteries.skills.DivinationHandler;
import com.nightydead.lordofmysteries.skills.ModSkills;
import com.nightydead.lordofmysteries.skills.ModSkills.SkillEntry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.network.PacketDistributor;
import org.joml.Matrix4f;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

/** 按住轮盘键选择技能。松开保存选择，使用键或左键施放，Esc 取消。 */
public class DivinationSkillWheelScreen extends Screen {

    /** 一整圈对应的弧度（2π） */
    private static final double FULL_TURN = 2 * Math.PI;
    /** 轮盘外半径上限 */
    private static final int MAX_RADIUS = 68;
    /** 轮盘主背景色 */
    private static final int PANEL = 0xF5181421;
    /** 金色强调色（选中高亮与标题） */
    private static final int GOLD = 0xFFD9B66B;
    /** 次要/弱化文字色 */
    private static final int MUTED = 0xFFAA9FB8;
    /** 正文文字色 */
    private static final int TEXT = 0xFFE9DFD5;

    /** 可选技能列表 */
    private final List<SkillEntry> skills;
    /** 当前选中的扇区索引，-1 表示无选中 */
    private int selectedSector = -1;
    /** 轮盘中心 X 坐标 */
    private int centerX;
    /** 轮盘中心 Y 坐标 */
    private int centerY;
    /** 轮盘外半径 */
    private int outerRadius;
    /** 轮盘内半径（中心空白区） */
    private int innerRadius;
    /** 底部操作提示的换行文本 */
    private List<FormattedCharSequence> controls = List.of();

    /**
     * 构造技能轮盘界面
     *
     * @param skills 可选技能列表；只有一个技能时自动选中，否则恢复上次选择的技能
     */
    public DivinationSkillWheelScreen(List<SkillEntry> skills) {
        super(Component.translatable("skill.lordofmysteries.wheel.title"));
        this.skills = List.copyOf(skills);
        if (skills.size() == 1) {
            selectedSector = 0;
        }
        String last = ClientDataCache.getSelectedSkillId();
        for (int i = 0; i < skills.size(); i++) {
            if (skills.get(i).id().equals(last)) {
                selectedSector = i;
                break;
            }
        }
    }

    /** 初始化轮盘尺寸与位置，按窗口大小自适应计算半径 */
    @Override
    protected void init() {
        controls = skills.isEmpty() ? List.of() : controlLines();
        int bottomSpace = controls.isEmpty() ? 12 : controls.size() * font.lineHeight + 24;
        int topSpace = 26;
        int wheelHeight = Math.max(2, height - topSpace - bottomSpace);
        centerX = width / 2;
        centerY = topSpace + wheelHeight / 2;
        outerRadius = Math.max(1, Math.min(skills.isEmpty() ? 46 : MAX_RADIUS,
                Math.min((width - 16) / 2, wheelHeight / 2)));
        innerRadius = Math.max(1, Math.round(outerRadius * 0.43F));
    }

    /** 打开轮盘时不暂停游戏 */
    @Override
    public boolean isPauseScreen() {
        return false;
    }

    /** 键盘处理：Esc 由父类关闭，轮盘键拦截，施放键执行选中技能 */
    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
            return super.keyPressed(keyCode, scanCode, modifiers);
        }
        InputConstants.Key input = InputConstants.getKey(keyCode, scanCode);
        if (ModKeyMappings.SKILL_WHEEL_KEY.isActiveAndMatches(input)) {
            return true;
        }
        if (ModKeyMappings.USE_SKILL_KEY.isActiveAndMatches(input)) {
            executeAndClose();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    /** 松开轮盘键时保存选择并关闭界面 */
    @Override
    public boolean keyReleased(int keyCode, int scanCode, int modifiers) {
        if (ModKeyMappings.SKILL_WHEEL_KEY.matches(keyCode, scanCode)) {
            saveSelection();
            onClose();
            return true;
        }
        return super.keyReleased(keyCode, scanCode, modifiers);
    }

    /** 鼠标移动时根据指针位置更新选中扇区 */
    @Override
    public void mouseMoved(double mouseX, double mouseY) {
        selectSector(mouseX, mouseY);
    }

    /**
     * 鼠标松开处理：松开轮盘键则保存并关闭；
     * 左键或施放键则在选中位置直接施放技能
     */
    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (ModKeyMappings.SKILL_WHEEL_KEY.matchesMouse(button)) {
            selectSector(mouseX, mouseY);
            saveSelection();
            onClose();
            return true;
        }
        if (button == GLFW.GLFW_MOUSE_BUTTON_LEFT
                || ModKeyMappings.USE_SKILL_KEY.isActiveAndMatches(InputConstants.Type.MOUSE.getOrCreate(button))) {
            selectSector(mouseX, mouseY);
            executeAndClose();
            return true;
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }

    /** 主渲染：选中扇区跟随鼠标，依次绘制遮罩、标题、轮盘、图标、中心文字与提示 */
    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        selectSector(mouseX, mouseY);
        graphics.fill(0, 0, width, height, 0x770D0A13);
        graphics.drawCenteredString(font, title, centerX, centerY - outerRadius - 17, GOLD);
        renderDial(graphics);
        renderSkillIcons(graphics);
        renderCenter(graphics);
        renderControls(graphics);
    }

    /** 根据鼠标相对轮盘中心的角度计算选中扇区；指针在内圈空白区内时不改变选择 */
    private void selectSector(double mouseX, double mouseY) {
        double dx = mouseX - centerX;
        double dy = mouseY - centerY;
        if (skills.isEmpty() || dx * dx + dy * dy < innerRadius * innerRadius) {
            return;
        }
        // 从右侧顺时针编号。两个技能时，第一个在下半环，第二个在上半环。
        double angle = (Math.atan2(dy, dx) + FULL_TURN) % FULL_TURN;
        selectedSector = Math.min(skills.size() - 1, (int) (angle * skills.size() / FULL_TURN));
    }

    /** 绘制轮盘底盘：外圈阴影、主盘、边框、内圈与各扇区（选中扇区高亮） */
    private void renderDial(GuiGraphics graphics) {
        graphics.flush();
        Matrix4f pose = graphics.pose().last().pose();
        BufferBuilder mesh = Tesselator.getInstance().begin(VertexFormat.Mode.TRIANGLES, DefaultVertexFormat.POSITION_COLOR);
        addArc(mesh, pose, 0, outerRadius + 3, 0, FULL_TURN, 0xD00D0913);
        addArc(mesh, pose, 0, outerRadius, 0, FULL_TURN, PANEL);
        addArc(mesh, pose, outerRadius - 1, outerRadius, 0, FULL_TURN, 0xFF69533E);
        if (!skills.isEmpty()) {
            double sectorAngle = FULL_TURN / skills.size();
            double gap = skills.size() > 1 ? 0.026 : 0;
            addArc(mesh, pose, innerRadius, innerRadius + 1, 0, FULL_TURN, 0xFF544655);
            for (int index = 0; index < skills.size(); index++) {
                double start = index * sectorAngle + gap;
                double end = (index + 1) * sectorAngle - gap;
                boolean selected = index == selectedSector;
                addArc(mesh, pose, innerRadius + 2, outerRadius - 3, start, end,
                        selected ? 0xFF48364A : 0xFF272031);
                if (selected) {
                    addArc(mesh, pose, outerRadius - 4, outerRadius - 2, start, end, GOLD);
                }
            }
        }
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        RenderSystem.disableDepthTest();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        BufferUploader.drawWithShader(mesh.buildOrThrow());
        RenderSystem.disableBlend();
        RenderSystem.enableDepthTest();
    }

    /** 在各扇区中心绘制技能图标，选中扇区的框体为金色 */
    private void renderSkillIcons(GuiGraphics graphics) {
        double radius = (outerRadius + innerRadius) / 2.0;
        int halfSlot = Math.clamp((outerRadius - innerRadius - 3) / 2, 3, 11);
        float iconScale = Math.min(1, (halfSlot * 2 - 4) / 16.0F);
        for (int index = 0; index < skills.size(); index++) {
            double angle = skills.size() == 1 ? -Math.PI / 2 : (index + 0.5) * FULL_TURN / skills.size();
            int x = centerX + (int) Math.round(Math.cos(angle) * radius);
            int y = centerY + (int) Math.round(Math.sin(angle) * radius);
            int color = index == selectedSector ? GOLD : 0xFF5A4C60;
            graphics.fill(x - halfSlot, y - halfSlot, x + halfSlot, y + halfSlot, color);
            graphics.fill(x - halfSlot + 1, y - halfSlot + 1, x + halfSlot - 1, y + halfSlot - 1, PANEL);
            var pose = graphics.pose();
            pose.pushPose();
            pose.translate(x, y, 0);
            pose.scale(iconScale, iconScale, 1);
            SkillIcons.render(graphics, skills.get(index), -8, -8);
            pose.popPose();
        }
    }

    /** 在轮盘中心绘制选中技能名称；无选中或无技能时绘制提示文本 */
    private void renderCenter(GuiGraphics graphics) {
        Component label = hasSelection() ? skills.get(selectedSector).name() : Component.translatable(skills.isEmpty()
                ? "skill.lordofmysteries.wheel.mortal_hint" : "skill.lordofmysteries.wheel.choose");
        int labelWidth = skills.isEmpty() ? outerRadius * 2 - 12 : innerRadius * 2 - 8;
        var lines = font.split(label, Math.max(18, labelWidth));
        int y = centerY - lines.size() * font.lineHeight / 2;
        for (FormattedCharSequence line : lines) {
            graphics.drawCenteredString(font, line, centerX, y, hasSelection() ? TEXT : MUTED);
            y += font.lineHeight;
        }
    }

    /** 生成底部操作提示文本（保存/施放键位），过长时自动换行 */
    private List<FormattedCharSequence> controlLines() {
        int maxWidth = Math.max(20, width - 30);
        Component save = Component.translatable("skill.lordofmysteries.wheel.save",
                ModKeyMappings.SKILL_WHEEL_KEY.getTranslatedKeyMessage());
        var wheelBinding = ModKeyMappings.SKILL_WHEEL_KEY;
        var useBinding = ModKeyMappings.USE_SKILL_KEY;
        boolean sameBinding = wheelBinding.getKey().equals(useBinding.getKey())
                && wheelBinding.getKeyModifier() == useBinding.getKeyModifier();
        Component castKey = !useBinding.isUnbound() && !sameBinding ? useBinding.getTranslatedKeyMessage() : null;
        boolean acceptsLeftClick = !wheelBinding.matchesMouse(GLFW.GLFW_MOUSE_BUTTON_LEFT);
        if (acceptsLeftClick && (castKey == null || !useBinding.matchesMouse(GLFW.GLFW_MOUSE_BUTTON_LEFT))) {
            Component leftClick = Component.translatable("key.mouse.left");
            castKey = castKey == null ? leftClick : castKey.copy().append(" / ").append(leftClick);
        }
        if (castKey == null) {
            return font.split(save, maxWidth);
        }
        Component cast = Component.translatable("skill.lordofmysteries.wheel.cast", castKey);
        Component both = save.copy().append("   ·   ").append(cast);
        if (font.width(both) <= maxWidth) {
            return font.split(both, maxWidth);
        }
        var lines = new ArrayList<>(font.split(save, maxWidth));
        lines.addAll(font.split(cast, maxWidth));
        return lines;
    }

    /** 绘制底部操作提示面板 */
    private void renderControls(GuiGraphics graphics) {
        if (controls.isEmpty()) {
            return;
        }
        int halfWidth = 0;
        for (FormattedCharSequence line : controls) {
            halfWidth = Math.max(halfWidth, (font.width(line) + 1) / 2);
        }
        int top = centerY + outerRadius + 10;
        int bottom = top + controls.size() * font.lineHeight + 8;
        graphics.fill(centerX - halfWidth - 9, top, centerX + halfWidth + 9, bottom, PANEL);
        graphics.fill(centerX - halfWidth - 9, top, centerX + halfWidth + 9, top + 1, 0xFF69533E);
        int y = top + 5;
        for (FormattedCharSequence line : controls) {
            graphics.drawCenteredString(font, line, centerX, y, TEXT);
            y += font.lineHeight;
        }
    }

    /** 是否已选中有效扇区 */
    private boolean hasSelection() {
        return selectedSector >= 0 && selectedSector < skills.size();
    }

    /** 将当前选中技能 ID 写入客户端缓存（跨界面保持） */
    private void saveSelection() {
        if (hasSelection()) {
            ClientDataCache.setSelectedSkillId(skills.get(selectedSector).id());
        }
    }

    /** 保存选择、关闭轮盘并执行当前选中的可用技能 */
    private void executeAndClose() {
        saveSelection();
        SkillEntry skill = hasSelection() ? ClientDataCache.getAvailableSelectedSkill() : null;
        onClose();
        if (skill != null) {
            executeSkill(skill);
        }
    }

    /**
     * 执行指定技能（供轮盘与 C 键共用；C 键在轮盘关闭时直接调用本方法）
     *
     * @param skill 要执行的技能条目
     * @return 是否识别并处理了该技能
     */
    public static boolean executeSkill(SkillEntry skill) {
        if (skill == null) return false;
        if (skill.id().equals(ModSkills.ID_LIGHTNESS) || skill.id().equals(ModSkills.ID_MIGHTY_BLOW)) {
            PacketDistributor.sendToServer(new C2SAssassinSkillPacket(skill.id()));
            return true;
        }
        if (skill.id().equals(ModSkills.ID_DIVINATION)) {
            // 知识载体占卜：知识载体 + 魔药主材 → 发送网络包
            if (isHoldingKnowledgeVesselAndMainMaterial()) {
                PacketDistributor.sendToServer(new C2SKnowledgeDivinationPacket());
                return true;
            }
            // 群系占卜：黄水晶灵摆 + 植物类物品，切换到选择界面
            if (isHoldingPendulumAndPlant()) {
                Minecraft.getInstance().setScreen(new BiomeDivinationScreen());
                return true;
            }
            // 结构占卜：黄水晶灵摆 + 岩石类方块，切换到选择界面
            if (isHoldingPendulumAndStone()) {
                Minecraft.getInstance().setScreen(new StructureDivinationScreen());
                return true;
            }
            // 吉凶与矿物占卜共用灵摆，服务端复核另一只手。
            if (isHoldingPendulumForReading()) {
                PacketDistributor.sendToServer(new C2SDivinationPacket());
            } else {
                // 未同时手持灵摆与矿物 → 提示
                var player = Minecraft.getInstance().player;
                if (player != null) {
                    player.displayClientMessage(
                            Component.translatable("message.lordofmysteries.divination.need_mineral"), true);
                }
            }
            return true;
        }
        if (skill.id().equals(ModSkills.ID_WALL)) {
            PacketDistributor.sendToServer(new C2SSpiritualityWallPacket());
            return true;
        }
        if (skill.id().equals(ModSkills.ID_PAPER_KNIFE)) {
            // 化纸为刀：发送网络包，由服务端校验灵性与背包中的纸并发射纸刀
            PacketDistributor.sendToServer(new C2SPaperKnifePacket());
            return true;
        }
        return false;
    }

    /**
     * 检查玩家是否一手持知识载体、另一手持魔药主材（组合顺序不限）
     */
    private static boolean isHoldingKnowledgeVesselAndMainMaterial() {
        var player = Minecraft.getInstance().player;
        if (player == null) return false;

        ItemStack main = player.getMainHandItem();
        ItemStack off = player.getOffhandItem();

        boolean mainVessel = main.is(ModItems.KNOWLEDGE_VESSEL.get());
        boolean offVessel = off.is(ModItems.KNOWLEDGE_VESSEL.get());
        boolean mainMaterial = main.getItem() instanceof MainMaterialItem;
        boolean offMaterial = off.getItem() instanceof MainMaterialItem;

        return (mainVessel && offMaterial) || (offVessel && mainMaterial);
    }

    /**
     * 检查玩家是否一手持黄水晶灵摆、另一手持植物类物品
     */
    private static boolean isHoldingPendulumAndPlant() {
        var player = Minecraft.getInstance().player;
        if (player == null) return false;

        ItemStack main = player.getMainHandItem();
        ItemStack off = player.getOffhandItem();

        boolean mainPendulum = main.is(ModItems.CITRINE_PENDULUM.get());
        boolean offPendulum = off.is(ModItems.CITRINE_PENDULUM.get());
        boolean mainPlant = isPlantItem(main);
        boolean offPlant = isPlantItem(off);

        return (mainPendulum && offPlant) || (offPendulum && mainPlant);
    }

    /**
     * 检查玩家是否一手持黄水晶灵摆、另一手为空或持矿物
     */
    private static boolean isHoldingPendulumForReading() {
        var player = Minecraft.getInstance().player;
        if (player == null) return false;

        ItemStack main = player.getMainHandItem();
        ItemStack off = player.getOffhandItem();

        boolean mainPendulum = main.is(ModItems.CITRINE_PENDULUM.get());
        boolean offPendulum = off.is(ModItems.CITRINE_PENDULUM.get());
        return mainPendulum && (off.isEmpty() || DivinationHandler.isMineralItem(off.getItem()))
                || offPendulum && (main.isEmpty() || DivinationHandler.isMineralItem(main.getItem()));
    }

    /**
     * 判断物品是否为植物类（花、树叶、树苗、种子、草等）
     */
    private static boolean isPlantItem(ItemStack stack) {
        if (stack.isEmpty()) return false;
        // 标签匹配：花、树叶、树苗
        if (stack.is(ItemTags.FLOWERS)) return true;
        if (stack.is(ItemTags.LEAVES)) return true;
        if (stack.is(ItemTags.SAPLINGS)) return true;
        // 常见植物物品
        return stack.is(Items.SHORT_GRASS) || stack.is(Items.TALL_GRASS)
                || stack.is(Items.FERN) || stack.is(Items.LARGE_FERN)
                || stack.is(Items.VINE) || stack.is(Items.WHEAT_SEEDS)
                || stack.is(Items.MELON_SEEDS) || stack.is(Items.PUMPKIN_SEEDS)
                || stack.is(Items.BEETROOT_SEEDS) || stack.is(Items.SUGAR_CANE)
                || stack.is(Items.BAMBOO) || stack.is(Items.CACTUS)
                || stack.is(Items.SEA_PICKLE) || stack.is(Items.LILY_PAD)
                || stack.is(Items.DEAD_BUSH) || stack.is(Items.WEEPING_VINES)
                || stack.is(Items.TWISTING_VINES) || stack.is(Items.CRIMSON_FUNGUS)
                || stack.is(Items.WARPED_FUNGUS) || stack.is(Items.BROWN_MUSHROOM)
                || stack.is(Items.RED_MUSHROOM) || stack.is(Items.NETHER_SPROUTS)
                || stack.is(Items.NETHER_WART) || stack.is(Items.CHORUS_FLOWER)
                || stack.is(Items.COCOA_BEANS) || stack.is(Items.KELP)
                || stack.is(Items.SEAGRASS)
                || stack.is(Items.GLOW_LICHEN) || stack.is(Items.MOSS_BLOCK)
                || stack.is(Items.MOSS_CARPET) || stack.is(Items.HANGING_ROOTS)
                || stack.is(Items.SPORE_BLOSSOM) || stack.is(Items.AZALEA)
                || stack.is(Items.FLOWERING_AZALEA) || stack.is(Items.BIG_DRIPLEAF)
                || stack.is(Items.SMALL_DRIPLEAF) || stack.is(Items.GLOW_BERRIES)
                || stack.is(Items.SWEET_BERRIES) || stack.is(Items.PITCHER_PLANT)
                || stack.is(Items.TORCHFLOWER);
    }

    /**
     * 检查玩家是否一手持黄水晶灵摆、另一手持岩石类方块
     */
    private static boolean isHoldingPendulumAndStone() {
        var player = Minecraft.getInstance().player;
        if (player == null) return false;

        ItemStack main = player.getMainHandItem();
        ItemStack off = player.getOffhandItem();

        boolean mainPendulum = main.is(ModItems.CITRINE_PENDULUM.get());
        boolean offPendulum = off.is(ModItems.CITRINE_PENDULUM.get());
        boolean mainStone = isStoneItem(main);
        boolean offStone = isStoneItem(off);

        return (mainPendulum && offStone) || (offPendulum && mainStone);
    }

    /**
     * 判断物品是否为岩石类（圆石、花岗岩、石砖、黑石、下界岩等）
     */
    private static boolean isStoneItem(ItemStack stack) {
        if (stack.isEmpty()) return false;
        // 标签匹配
        if (stack.is(ItemTags.STONE_CRAFTING_MATERIALS)) return true;
        if (stack.is(ItemTags.STONE_BRICKS)) return true;
        // 圆石、石头及其变种
        if (stack.is(Items.COBBLESTONE) || stack.is(Items.STONE)
                || stack.is(Items.COBBLESTONE_SLAB) || stack.is(Items.STONE_SLAB)
                || stack.is(Items.COBBLESTONE_STAIRS) || stack.is(Items.STONE_STAIRS)
                || stack.is(Items.COBBLESTONE_WALL) || stack.is(Items.MOSSY_COBBLESTONE)
                || stack.is(Items.MOSSY_COBBLESTONE_SLAB) || stack.is(Items.MOSSY_COBBLESTONE_STAIRS)
                || stack.is(Items.MOSSY_COBBLESTONE_WALL)
                || stack.is(Items.SMOOTH_STONE) || stack.is(Items.SMOOTH_STONE_SLAB)) return true;
        // 花岗岩、闪长岩、安山岩
        if (stack.is(Items.GRANITE) || stack.is(Items.DIORITE) || stack.is(Items.ANDESITE)
                || stack.is(Items.GRANITE_SLAB) || stack.is(Items.DIORITE_SLAB) || stack.is(Items.ANDESITE_SLAB)
                || stack.is(Items.GRANITE_STAIRS) || stack.is(Items.DIORITE_STAIRS) || stack.is(Items.ANDESITE_STAIRS)
                || stack.is(Items.GRANITE_WALL) || stack.is(Items.DIORITE_WALL) || stack.is(Items.ANDESITE_WALL)
                || stack.is(Items.POLISHED_GRANITE) || stack.is(Items.POLISHED_DIORITE) || stack.is(Items.POLISHED_ANDESITE)
                || stack.is(Items.POLISHED_GRANITE_SLAB) || stack.is(Items.POLISHED_DIORITE_SLAB) || stack.is(Items.POLISHED_ANDESITE_SLAB)
                || stack.is(Items.POLISHED_GRANITE_STAIRS) || stack.is(Items.POLISHED_DIORITE_STAIRS) || stack.is(Items.POLISHED_ANDESITE_STAIRS)) return true;
        // 黑石及变种
        if (stack.is(Items.BLACKSTONE) || stack.is(Items.BLACKSTONE_SLAB)
                || stack.is(Items.BLACKSTONE_STAIRS) || stack.is(Items.BLACKSTONE_WALL)
                || stack.is(Items.POLISHED_BLACKSTONE) || stack.is(Items.POLISHED_BLACKSTONE_SLAB)
                || stack.is(Items.POLISHED_BLACKSTONE_STAIRS) || stack.is(Items.POLISHED_BLACKSTONE_WALL)
                || stack.is(Items.POLISHED_BLACKSTONE_BRICKS) || stack.is(Items.POLISHED_BLACKSTONE_BRICK_SLAB)
                || stack.is(Items.POLISHED_BLACKSTONE_BRICK_STAIRS) || stack.is(Items.POLISHED_BLACKSTONE_BRICK_WALL)
                || stack.is(Items.CHISELED_POLISHED_BLACKSTONE) || stack.is(Items.CRACKED_POLISHED_BLACKSTONE_BRICKS)
                || stack.is(Items.GILDED_BLACKSTONE)) return true;
        // 下界岩、下界砖
        if (stack.is(Items.NETHERRACK) || stack.is(Items.NETHER_BRICKS)
                || stack.is(Items.NETHER_BRICK_SLAB) || stack.is(Items.NETHER_BRICK_STAIRS)
                || stack.is(Items.NETHER_BRICK_WALL) || stack.is(Items.NETHER_BRICK_FENCE)
                || stack.is(Items.RED_NETHER_BRICKS) || stack.is(Items.RED_NETHER_BRICK_SLAB)
                || stack.is(Items.RED_NETHER_BRICK_STAIRS) || stack.is(Items.RED_NETHER_BRICK_WALL)
                || stack.is(Items.CHISELED_NETHER_BRICKS) || stack.is(Items.CRACKED_NETHER_BRICKS)
                || stack.is(Items.CRIMSON_NYLIUM) || stack.is(Items.WARPED_NYLIUM)) return true;
        // 砂岩
        if (stack.is(Items.SANDSTONE) || stack.is(Items.SANDSTONE_SLAB)
                || stack.is(Items.SANDSTONE_STAIRS) || stack.is(Items.SANDSTONE_WALL)
                || stack.is(Items.SMOOTH_SANDSTONE) || stack.is(Items.SMOOTH_SANDSTONE_SLAB)
                || stack.is(Items.SMOOTH_SANDSTONE_STAIRS) || stack.is(Items.CHISELED_SANDSTONE)
                || stack.is(Items.CUT_SANDSTONE)
                || stack.is(Items.RED_SANDSTONE) || stack.is(Items.RED_SANDSTONE_SLAB)
                || stack.is(Items.RED_SANDSTONE_STAIRS) || stack.is(Items.RED_SANDSTONE_WALL)
                || stack.is(Items.SMOOTH_RED_SANDSTONE) || stack.is(Items.SMOOTH_RED_SANDSTONE_SLAB)
                || stack.is(Items.SMOOTH_RED_SANDSTONE_STAIRS) || stack.is(Items.CHISELED_RED_SANDSTONE)) return true;
        // 深板岩
        if (stack.is(Items.DEEPSLATE) || stack.is(Items.COBBLED_DEEPSLATE)
                || stack.is(Items.COBBLED_DEEPSLATE_SLAB) || stack.is(Items.COBBLED_DEEPSLATE_STAIRS)
                || stack.is(Items.COBBLED_DEEPSLATE_WALL) || stack.is(Items.POLISHED_DEEPSLATE)
                || stack.is(Items.POLISHED_DEEPSLATE_SLAB) || stack.is(Items.POLISHED_DEEPSLATE_STAIRS)
                || stack.is(Items.POLISHED_DEEPSLATE_WALL) || stack.is(Items.DEEPSLATE_BRICKS)
                || stack.is(Items.DEEPSLATE_BRICK_SLAB) || stack.is(Items.DEEPSLATE_BRICK_STAIRS)
                || stack.is(Items.DEEPSLATE_BRICK_WALL) || stack.is(Items.DEEPSLATE_TILES)
                || stack.is(Items.DEEPSLATE_TILE_SLAB) || stack.is(Items.DEEPSLATE_TILE_STAIRS)
                || stack.is(Items.DEEPSLATE_TILE_WALL) || stack.is(Items.CHISELED_DEEPSLATE)
                || stack.is(Items.CRACKED_DEEPSLATE_BRICKS) || stack.is(Items.CRACKED_DEEPSLATE_TILES)
                || stack.is(Items.REINFORCED_DEEPSLATE)) return true;
        // 凝灰岩
        if (stack.is(Items.TUFF) || stack.is(Items.TUFF_SLAB)
                || stack.is(Items.TUFF_STAIRS) || stack.is(Items.TUFF_WALL)
                || stack.is(Items.POLISHED_TUFF) || stack.is(Items.POLISHED_TUFF_SLAB)
                || stack.is(Items.POLISHED_TUFF_STAIRS) || stack.is(Items.POLISHED_TUFF_WALL)
                || stack.is(Items.TUFF_BRICKS) || stack.is(Items.TUFF_BRICK_SLAB)
                || stack.is(Items.TUFF_BRICK_STAIRS) || stack.is(Items.TUFF_BRICK_WALL)
                || stack.is(Items.CHISELED_TUFF) || stack.is(Items.CHISELED_TUFF_BRICKS)) return true;
        // 滴水石
        if (stack.is(Items.DRIPSTONE_BLOCK) || stack.is(Items.POINTED_DRIPSTONE)) return true;
        // 方解石、玄武岩
        if (stack.is(Items.CALCITE) || stack.is(Items.BASALT)
                || stack.is(Items.SMOOTH_BASALT) || stack.is(Items.POLISHED_BASALT)) return true;
        // 末地石
        if (stack.is(Items.END_STONE) || stack.is(Items.END_STONE_BRICKS)
                || stack.is(Items.END_STONE_BRICK_SLAB) || stack.is(Items.END_STONE_BRICK_STAIRS)
                || stack.is(Items.END_STONE_BRICK_WALL)) return true;
        // 紫珀
        if (stack.is(Items.PURPUR_BLOCK) || stack.is(Items.PURPUR_SLAB)
                || stack.is(Items.PURPUR_STAIRS) || stack.is(Items.PURPUR_PILLAR)) return true;
        // 海晶石
        if (stack.is(Items.PRISMARINE) || stack.is(Items.PRISMARINE_SLAB)
                || stack.is(Items.PRISMARINE_STAIRS) || stack.is(Items.PRISMARINE_WALL)
                || stack.is(Items.PRISMARINE_BRICKS) || stack.is(Items.PRISMARINE_BRICK_SLAB)
                || stack.is(Items.PRISMARINE_BRICK_STAIRS) || stack.is(Items.DARK_PRISMARINE)
                || stack.is(Items.DARK_PRISMARINE_SLAB) || stack.is(Items.DARK_PRISMARINE_STAIRS)) return true;
        return false;
    }

    /**
     * 向顶点缓冲区添加一段圆环扇区（三角网格）
     *
     * @param mesh  目标顶点缓冲
     * @param pose  当前变换矩阵
     * @param inner 内半径
     * @param outer 外半径
     * @param start 起始弧度
     * @param end   结束弧度
     * @param color 颜色（ARGB）
     */
    private void addArc(BufferBuilder mesh, Matrix4f pose, double inner, double outer,
                        double start, double end, int color) {
        if (inner >= outer || start >= end) {
            return;
        }
        int steps = Math.max(2, (int) Math.ceil((end - start) / FULL_TURN * 64));
        for (int i = 0; i < steps; i++) {
            double a = start + (end - start) * i / steps;
            double b = start + (end - start) * (i + 1) / steps;
            double ax = Math.cos(a);
            double ay = Math.sin(a);
            double bx = Math.cos(b);
            double by = Math.sin(b);
            vertex(mesh, pose, ax, ay, inner, color);
            vertex(mesh, pose, bx, by, outer, color);
            vertex(mesh, pose, ax, ay, outer, color);
            if (inner > 0) {
                vertex(mesh, pose, ax, ay, inner, color);
                vertex(mesh, pose, bx, by, inner, color);
                vertex(mesh, pose, bx, by, outer, color);
            }
        }
    }

    /** 将极坐标顶点转换为屏幕坐标后写入缓冲区 */
    private void vertex(BufferBuilder mesh, Matrix4f pose, double x, double y, double radius, int color) {
        mesh.addVertex(pose, (float) (centerX + x * radius), (float) (centerY + y * radius), 0).setColor(color);
    }
}
