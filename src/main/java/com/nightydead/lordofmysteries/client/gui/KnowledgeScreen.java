package com.nightydead.lordofmysteries.client.gui;

import com.nightydead.lordofmysteries.LordofMysteries;
import com.nightydead.lordofmysteries.block.ModBlocks;
import com.nightydead.lordofmysteries.client.ClientDataCache;
import com.nightydead.lordofmysteries.client.KnowledgeGuide;
import com.nightydead.lordofmysteries.client.ModKeyMappings;
import com.nightydead.lordofmysteries.client.SkillIcons;
import com.nightydead.lordofmysteries.data.Herb;
import com.nightydead.lordofmysteries.data.KnowledgeProgress.CliffClue;
import com.nightydead.lordofmysteries.data.MysticalCost;
import com.nightydead.lordofmysteries.data.PotionRecipeRegistry;
import com.nightydead.lordofmysteries.data.SurveyJournal;
import com.nightydead.lordofmysteries.network.C2SJournalPacket;
import com.nightydead.lordofmysteries.survey.SurveyMap;
import com.nightydead.lordofmysteries.event.ModMysticalMechanics;
import com.nightydead.lordofmysteries.pathway.AbilityProfile;
import com.nightydead.lordofmysteries.recipe.PotionRecipe;
import com.nightydead.lordofmysteries.item.ModItems;
import com.nightydead.lordofmysteries.item.custom.ModPotionItem;
import com.nightydead.lordofmysteries.skills.ModSkills;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeSet;

/** 知识之书。章节始终可访问，内容按各自的发现条件展示。 */
public class KnowledgeScreen extends Screen {

    /** 界面标题本地化键 */
    private static final String TEXT_KEY = "screen.lordofmysteries.knowledge";
    /** 主面板背景色（深紫黑） */
    private static final int PANEL = 0xFF181421;
    /** 页眉与滚动条槽背景色 */
    static final int HEADER = 0xFF231B2E;
    /** 卡片背景色 */
    static final int CARD = 0xFF241E30;
    /** 描边色 */
    static final int BORDER = 0xFF483C51;
    /** 金色强调色（标题与高亮） */
    static final int GOLD = 0xFFD9B66B;
    /** 正文文字色 */
    static final int BODY = 0xFFE9DFD5;
    /** 次要/弱化文字色 */
    private static final int MUTED = 0xFFBDB2C9;
    private static final int GREEN = 0xFF93C9A3;
    private static final int WARNING = 0xFFE39483;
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
    private enum Chapter { JOURNAL, RECORDS, HERBS, RECIPES, ALCHEMY, ABILITIES }

    // 同一次游戏中回来查材料时，回到刚才的章节和条目。离开存档后清空。
    private static final EnumMap<Chapter, String> BOOKMARKS = new EnumMap<>(Chapter.class);
    private static Chapter lastChapter = Chapter.JOURNAL;
    private Chapter chapter = lastChapter;
    private KnowledgeIndex index;
    private Set<String> cachedLearned;
    private Set<Herb> cachedHerbs;
    private CliffClue cachedClue;
    private SurveyJournal cachedJournal;
    private final Map<Item, Integer> shownCounts = new HashMap<>();
    private String cachedPathway;
    private int cachedSequence;
    private AbilityProfile cachedAbilities;
    private int cachedDigestion;
    private int cachedMaxDigestion;
    private boolean cachedCostExempt;
    private Component identity;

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

    /** 收到手记更新后，下次开书先看新线索，其他章节的条目书签照常保留。 */
    public static void bookmarkJournal() {
        lastChapter = Chapter.JOURNAL;
    }

    public static void clearBookmarks() {
        bookmarkJournal();
        BOOKMARKS.clear();
    }

    /** 初始化界面尺寸与位置，按窗口大小自适应计算面板布局 */
    @Override
    protected void init() {
        KnowledgeGuide.bookOpened();
        int margin = Math.min(12, Math.min(width, height) / 16);
        int panelWidth = Math.min(446, width - 2 * margin);
        int panelHeight = Math.min(348, height - 2 * margin);
        left = (width - panelWidth) / 2;
        top = (height - panelHeight) / 2;
        right = left + panelWidth;
        bottom = top + panelHeight;
        contentLeft = left + PANEL_PADDING;
        contentTop = top + 59;
        contentBottom = bottom - PANEL_PADDING;
        scrollBarX = right - PANEL_PADDING - THUMB_WIDTH;
        contentRight = scrollBarX - 6;

        Chapter[] chapters = Chapter.values();
        for (int i = 0; i < chapters.length; i++) {
            int x = contentLeft + i * (panelWidth - 2 * PANEL_PADDING) / chapters.length;
            int end = contentLeft + (i + 1) * (panelWidth - 2 * PANEL_PADDING) / chapters.length;
            addRenderableWidget(new ChapterButton(chapters[i], x, top + 28, end - x));
        }
        addRenderableWidget(new CloseButton(right - PANEL_PADDING - ICON_SIZE, top + 6));
        addRenderableWidget(new PanelButton(right - PANEL_PADDING - ICON_SIZE - 89, top + 5, 82, 18,
                SkillSetupScreen.text("open"), () -> minecraft.setScreen(new SkillSetupScreen(this))));
        index = null;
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
        graphics.fill(left + PANEL_PADDING, contentTop - 6, right - PANEL_PADDING, contentTop - 5, BORDER);

        int titleX = left + PANEL_PADDING + ICON_SIZE + 6;
        int labelRight = right - PANEL_PADDING - ICON_SIZE - 97;
        graphics.renderFakeItem(bookIcon, left + PANEL_PADDING, top + 6);
        graphics.drawString(font, title, titleX, top + 10, GOLD, false);
        int labelLeft = titleX + font.width(title) + 10;
        if (labelRight > labelLeft) {
            AbstractWidget.renderScrollingString(graphics, font, identity, labelRight, labelLeft, top + 5,
                    labelRight, top + 22, MUTED);
        }

        if (contentRight > contentLeft && contentBottom > contentTop) {
            graphics.enableScissor(contentLeft, contentTop, contentRight, contentBottom);
            try {
                int originY = contentTop - (int) scrollOffset;
                for (BookRow row : rows) {
                    int y = originY + row.top();
                    if (y >= contentBottom) break;
                    if (y + row.height() > contentTop) {
                        drawRow(graphics, row, y);
                        if (row.action() != null && mouseX >= contentLeft && mouseX < contentRight
                                && mouseY >= y && mouseY < y + row.height()) {
                            graphics.renderOutline(contentLeft, y, contentRight - contentLeft, row.height(), GOLD);
                        }
                    }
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
                if (row.skill() != null) SkillIcons.render(graphics, row.skill(), x, y + CARD_PADDING);
                else graphics.renderFakeItem(row.icon(), x, y + CARD_PADDING);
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

    private static MutableComponent text(String key, Object... args) {
        return Component.translatable(TEXT_KEY + "." + key, args);
    }

    private void selectChapter(Chapter target) {
        if (chapter == target) return;
        chapter = target;
        lastChapter = target;
        cachedLearned = null;
        scrollOffset = 0;
        refreshRows();
    }

    @Override
    public void tick() {
        super.tick();
        if (chapter != Chapter.RECORDS || minecraft.player == null || minecraft.player.tickCount % 10 != 0) return;
        for (var entry : shownCounts.entrySet()) {
            if (minecraft.player.getInventory().countItem(entry.getKey()) != entry.getValue()) {
                cachedLearned = null;
                break;
            }
        }
    }

    /** 只在切换章节、发现新知识、身份或当前显示的进度变化时重排。 */
    private void refreshRows() {
        String pathway = ClientDataCache.getPathway();
        int sequence = ClientDataCache.getSequence();
        AbilityProfile abilities = ClientDataCache.getAbilities();
        Set<String> learned = ClientDataCache.getLearnedRecipes();
        Set<Herb> herbs = KnowledgeGuide.herbs();
        int digestion = chapter == Chapter.ABILITIES ? ClientDataCache.getDigestion() : 0;
        int maximum = chapter == Chapter.ABILITIES ? ClientDataCache.getMaxDigestion() : 0;
        boolean costExempt = minecraft.player != null && MysticalCost.isExempt(minecraft.player);
        if (cachedLearned != null && cachedSequence == sequence && Objects.equals(cachedPathway, pathway)
                && abilities.equals(cachedAbilities)
                && cachedCostExempt == costExempt
                && cachedLearned.equals(learned) && cachedHerbs.equals(herbs)
                && cachedClue == KnowledgeGuide.cliffClue()
                && cachedJournal.equals(KnowledgeGuide.journal())
                && cachedDigestion == digestion && cachedMaxDigestion == maximum) return;
        cachedPathway = pathway;
        cachedSequence = sequence;
        cachedAbilities = abilities;
        cachedLearned = learned;
        cachedHerbs = herbs;
        cachedClue = KnowledgeGuide.cliffClue();
        cachedJournal = KnowledgeGuide.journal();
        cachedDigestion = digestion;
        cachedMaxDigestion = maximum;
        cachedCostExempt = costExempt;

        boolean beyonder = pathway != null && !"none".equals(pathway) && sequence < 10;
        identity = beyonder ? Component.translatable("tooltip.lordofmysteries.recipe.sequence", sequence,
                sequenceName(pathway, sequence)) : Component.translatable("hud.lordofmysteries.identity.mortal");
        if (index != null) {
            if (getFocused() == index) setFocused(null);
            removeWidget(index);
            index = null;
        }
        contentLeft = left + PANEL_PADDING;
        clearPage();
        switch (chapter) {
            case JOURNAL -> addJournal();
            case RECORDS -> addRecords();
            case HERBS -> addHerbs();
            case RECIPES -> addRecipes(beyonder);
            case ALCHEMY -> addAlchemy(beyonder);
            case ABILITIES -> addAbilities(beyonder);
        }
        if (index != null) {
            contentLeft = index.getRight() + 8;
            index.open(BOOKMARKS.get(chapter));
        } else {
            finishPage();
        }
    }

    private void clearPage() {
        rows.clear();
        shownCounts.clear();
        contentHeight = 0;
        scrollGrabOffset = -1;
    }

    private void finishPage() {
        maxScroll = Math.max(0, contentHeight - CARD_GAP - Math.max(0, contentBottom - contentTop));
        scrollTo(scrollOffset);
    }

    private void addEntry(String id, ItemStack icon, Component name, Runnable showPage) {
        if (index == null) {
            int width = Math.min(128, (contentRight - contentLeft) / 3);
            index = addRenderableWidget(new KnowledgeIndex(minecraft, contentLeft, contentTop,
                    width, contentBottom - contentTop));
        }
        index.add(id, icon, name, () -> {
            clearPage();
            if (!id.equals(BOOKMARKS.put(chapter, id))) scrollOffset = 0;
            showPage.run();
            finishPage();
        });
    }

    private void note(String key, ItemLike icon, int accent, Object... args) {
        addCard(text(key + ".title"), new ItemStack(icon), accent,
                List.of(new Paragraph(text(key, args), MUTED)));
    }

    private boolean knowsAssassinRecipe() {
        return cachedLearned.contains("demoness:9") || cachedAbilities.has("demoness", 9);
    }

    private void addCliffNote() {
        if (ClientDataCache.isAssassin()) {
            note("journal.cliff.assassin", ModItems.SERPENT_BIRD_BLACK_FEATHER.get(), GOLD);
            return;
        }
        if (knowsAssassinRecipe()) {
            note("journal.cliff.read", ModItems.SERPENT_BIRD_BLACK_FEATHER.get(), GOLD);
            return;
        }
        switch (cachedClue) {
            case RUMOR -> note("journal.cliff.rumor", Items.FEATHER, GOLD);
            case BIRD -> note("journal.cliff.bird", Items.SPYGLASS, GOLD);
            case NEST -> note("journal.cliff.nest", Items.PAPER, GOLD,
                    minecraft.options.keyUse.getTranslatedKeyMessage());
        }
    }

    private void addJournal() {
        addHeading(text("journal.title"), GOLD);
        addHeading(text("journal.intro"), BODY);
        note("journal.observatory", Items.AMETHYST_SHARD, GOLD);
        note("journal.cottage", Items.FLOWER_POT, GREEN);
        note("journal.camp", Items.CAMPFIRE, GOLD, minecraft.options.keyShift.getTranslatedKeyMessage(),
                minecraft.options.keyUse.getTranslatedKeyMessage());
        if (cachedSequence >= 10) note("journal.outreach", Items.LEAD, GREEN, minecraft.options.keyShift.getTranslatedKeyMessage(),
                minecraft.options.keyUse.getTranslatedKeyMessage());
        note("journal.survey", Items.MAP, GOLD);
        note("journal.fieldwork", Items.PAPER, GREEN, minecraft.options.keyShift.getTranslatedKeyMessage(),
                minecraft.options.keyUse.getTranslatedKeyMessage());
        addCliffNote();
        if (!cachedLearned.isEmpty()) note("journal.learned", ModItems.POTION_RECIPE.get(), GOLD);
        note("journal.ruins", Items.CHEST, GOLD, minecraft.options.keyUse.getTranslatedKeyMessage());
        note("journal.supply", Items.PAPER, GOLD, minecraft.options.keyShift.getTranslatedKeyMessage(),
                minecraft.options.keyUse.getTranslatedKeyMessage());
        note(cachedSequence == 9 ? "journal.apprentice" : "journal.cleric", Items.EMERALD, GOLD);
        if (cachedHerbs.isEmpty()) {
            note("journal.wild", Items.FERN, GREEN);
        } else {
            note("journal.collected", Items.FERN, GREEN, cachedHerbs.size(), Herb.values().length);
        }
    }

    private void addHerbs() {
        if (cachedHerbs.isEmpty()) {
            note("journal.wild", Items.FERN, GREEN);
            return;
        }
        for (Herb herb : Herb.values()) {
            if (!cachedHerbs.contains(herb)) continue;
            ItemStack plant = new ItemStack(herb.plant());
            addEntry(herb.id(), plant, plant.getHoverName(), () -> {
                addHeading(text("herb.count", cachedHerbs.size(), Herb.values().length), GREEN);
                addCard(plant.getHoverName(), plant, GREEN, List.of(
                        new Paragraph(text("habitat." + herb.id()), BODY),
                        new Paragraph(text("touch." + herb.id()), MUTED)));
                boolean cliffHerb = herb == Herb.BUTTERCUP || herb == Herb.SHADOW_POISON_FLOWER;
                if (!cliffHerb || knowsAssassinRecipe()) {
                    addCard(herb.product().getDescription(), new ItemStack(herb.product()), GOLD,
                            List.of(new Paragraph(processing(herb), MUTED)));
                }
                if (cliffHerb) {
                    addCard(text("herb.brewing.title"), new ItemStack(Items.BREWING_STAND), GREEN,
                            List.of(new Paragraph(text("brewing." + herb.id()), MUTED)));
                } else note("herb.brewing", Items.BREWING_STAND, GREEN);
                note(herb == Herb.SHADOW_POISON_FLOWER ? "herb.regrowth" : "herb.growing", Items.BONE_MEAL, GREEN);
            });
        }
    }

    private Component processing(Herb herb) {
        return switch (herb) {
            case BUTTERCUP, SHADOW_POISON_FLOWER -> text("processing." + herb.id());
            case NIGHT_PERFUME_HERB, POISON_HEMLOCK_HERB, MANDRAKE_HERB ->
                    text("herb.juice", herb.plant().getDescription());
            default -> text("herb.craft", herb.plant().getDescription(), herb == Herb.DRAGON_BLOOD_HERB ? 3 : 2);
        };
    }

    /** 本途径优先，组内从序列 9 向上排列。未知配方不会因为预览下一序列而解锁。 */
    private void addRecords() {
        addEntry("pins", new ItemStack(Items.WRITABLE_BOOK), text("records.pins"), () -> {
            addHeading(text("records.count", cachedJournal.pins().size(), SurveyJournal.MAX_PINS), GOLD);
            addHeading(text(cachedJournal.pins().isEmpty() ? "records.empty" : "records.remove"), BODY);
            for (String id : cachedJournal.pins()) addMaterialRow(id, true);
        });
        addEntry("maps", new ItemStack(Items.FILLED_MAP), text("records.maps"), () -> {
            addHeading(text("records.maps"), GOLD);
            addHeading(text("records.history", SurveyJournal.MAX_MAPS), BODY);
            if (cachedJournal.maps().isEmpty()) note("journal.fieldwork", Items.PAPER, GREEN,
                    minecraft.options.keyShift.getTranslatedKeyMessage(), minecraft.options.keyUse.getTranslatedKeyMessage());
            for (SurveyMap map : cachedJournal.maps()) {
                Herb herb = SurveyMap.herb(map.kind());
                Item icon = herb != null ? herb.plant() : "geode".equals(map.kind()) ? Items.AMETHYST_SHARD : Items.BLACKSTONE;
                addCard(map.title(), new ItemStack(icon), herb == null ? GOLD : GREEN, coordinates(map));
            }
        });
        for (RecipeKey key : learnedKeys()) {
            var recipe = PotionRecipeRegistry.get(key.pathway(), key.sequence());
            if (recipe == null || recipe.mainMaterials().isEmpty() && recipe.auxiliaryMaterials().isEmpty()) continue;
            var name = text("recipe.entry", key.sequence(), sequenceName(key.pathway(), key.sequence()));
            var icon = stackOf(ModItems.getPurePotion(key.pathway(), key.sequence()));
            addEntry(key.pathway() + ":" + key.sequence(), icon, name, () -> {
                addHeading(name, GOLD);
                addHeading(text("records.toggle"), BODY);
                if (cachedJournal.pins().size() >= SurveyJournal.MAX_PINS) addHeading(text("records.full"), WARNING);
                var ids = new LinkedHashSet<>(recipe.auxiliaryMaterials());
                ids.addAll(recipe.mainMaterials());
                for (String id : ids) addMaterialRow(id, false);
            });
        }
    }

    private static List<Paragraph> coordinates(SurveyMap map) {
        var lines = new ArrayList<Paragraph>();
        lines.add(new Paragraph(Component.translatable(SurveyMap.KEY + "mark", map.entrance().toShortString()), BODY));
        if (!map.entrance().equals(map.target())) {
            lines.add(new Paragraph(Component.translatable(SurveyMap.KEY + "target", map.target().toShortString()), MUTED));
        }
        return lines;
    }

    private void addMaterialRow(String id, boolean checklist) {
        boolean pinned = cachedJournal.pins().contains(id);
        ItemStack icon = materialIcon(id);
        var details = new ArrayList<Paragraph>();
        if (!icon.isEmpty() && minecraft.player != null) {
            int count = shownCounts.computeIfAbsent(icon.getItem(), minecraft.player.getInventory()::countItem);
            details.add(new Paragraph(text("records.stock", count), count == 0 ? WARNING : GREEN));
        }
        if (checklist) {
            for (SurveyMap map : cachedJournal.maps()) {
                if (!isSource(map, id)) continue;
                details.add(new Paragraph(map.title(), GOLD));
                details.addAll(coordinates(map));
                break;
            }
        }
        boolean enabled = pinned || cachedJournal.pins().size() < SurveyJournal.MAX_PINS;
        addCard(text(pinned ? "records.pinned" : "records.unpinned", materialName(id)), icon,
                pinned ? GOLD : MUTED, details, null, enabled ? () ->
                        PacketDistributor.sendToServer(new C2SJournalPacket(id, !pinned)) : null);
    }

    private static boolean isSource(SurveyMap map, String material) {
        return switch (map.kind()) {
            case "geode" -> material.equals("star_crystal");
            case "geothermal" -> material.equals("lava_octopus_blood");
            default -> {
                Herb herb = SurveyMap.herb(map.kind());
                yield herb != null && (herb.isProduct(material)
                        || herb == Herb.SHADOW_POISON_FLOWER && material.equals("shadow_poison_flower_root"));
            }
        };
    }

    private static ItemStack materialIcon(String id) {
        if ("pure_water".equals(id)) return new ItemStack(ModItems.PURE_WATER.get());
        for (String folder : List.of("main_material/", "auxiliary_material/")) {
            var key = ResourceLocation.tryBuild(LordofMysteries.MODID, folder + id);
            if (key != null && BuiltInRegistries.ITEM.containsKey(key)) return new ItemStack(BuiltInRegistries.ITEM.get(key));
        }
        return ItemStack.EMPTY;
    }

    private Set<RecipeKey> learnedKeys() {
        var keys = new TreeSet<>(Comparator.comparing((RecipeKey key) -> !key.pathway().equals(cachedPathway))
                .thenComparing(RecipeKey::pathway)
                .thenComparing(RecipeKey::sequence, Comparator.reverseOrder()));
        for (String value : cachedLearned) {
            int separator = value.indexOf(':');
            if (separator <= 0 || separator + 2 != value.length()) continue;
            int sequence = value.charAt(separator + 1) - '0';
            if (sequence >= 0 && sequence <= 9) keys.add(new RecipeKey(value.substring(0, separator), sequence));
        }
        return keys;
    }

    private void addRecipes(boolean beyonder) {
        var keys = learnedKeys();
        // 保留原有的本途径配方，包括指令设置的身份。
        if (beyonder) {
            for (int seq = cachedSequence; seq <= Math.min(9, cachedSequence + 1); seq++) {
                if (PotionRecipeRegistry.get(cachedPathway, seq) != null) keys.add(new RecipeKey(cachedPathway, seq));
            }
        }
        if (keys.isEmpty()) {
            note("recipe.empty", ModItems.POTION_RECIPE.get(), GOLD, minecraft.options.keyUse.getTranslatedKeyMessage());
            return;
        }
        for (RecipeKey key : keys) {
            Item potion = ModItems.getPurePotion(key.pathway(), key.sequence());
            var icon = new ItemStack(potion == null ? ModItems.POTION_RECIPE.get() : potion);
            var label = text("recipe.entry", key.sequence(), sequenceName(key.pathway(), key.sequence()));
            addEntry(key.pathway() + ":" + key.sequence(), icon, label, () -> addRecipe(key, icon));
        }
    }

    private void addRecipe(RecipeKey key, ItemStack icon) {
        var data = PotionRecipeRegistry.get(key.pathway(), key.sequence());
        addHeading(Component.translatable("hud.lordofmysteries.identity.format",
                pathwayName(key.pathway()), key.sequence()), GOLD);
        Component name = sequenceName(key.pathway(), key.sequence());
        if (data == null || data.mainMaterials().isEmpty() && data.auxiliaryMaterials().isEmpty()) {
            addCard(name, icon, GOLD, List.of(new Paragraph(text("recipe.missing"), MUTED)));
            return;
        }
        var detail = new ArrayList<Paragraph>();
        addMaterials(detail, "aux_materials", data.auxiliaryMaterials());
        addMaterials(detail, "main_materials", data.mainMaterials());
        if (PotionRecipe.requiresInfusion(key.sequence())) {
            detail.add(new Paragraph(text("recipe.infusion", PotionRecipe.INFUSION_COST), GOLD));
        }
        if (cachedCostExempt) {
            detail.add(new Paragraph(text("creative"), GREEN));
        } else {
            detail.add(new Paragraph(text("recipe.caution", ModMysticalMechanics.calculateSanityPenalty(key.sequence())), WARNING));
        }
        if (cachedSequence >= 10 && key.sequence() < 9) {
            detail.add(new Paragraph(text("recipe.mortal", ModPotionItem.mortalChanceText(key.sequence())), WARNING));
        }
        addCard(name, icon, GOLD, detail);
        String recipeId = key.pathway() + ":" + key.sequence();
        if (cachedLearned.contains(recipeId)) {
            addCard(text("records.manage"), new ItemStack(Items.WRITABLE_BOOK), GREEN, List.of(), null, () -> {
                BOOKMARKS.put(Chapter.RECORDS, recipeId);
                selectChapter(Chapter.RECORDS);
            });
        }

        addHeading(text("recipe.sources"), GOLD);
        if (key.sequence() == 9 && "fool".equals(key.pathway())) {
            note("recipe.seer_ruins", Items.MAP, GOLD);
        }
        if (data.acquisition() != null && !data.acquisition().isBlank()) {
            addCard(Component.translatable(data.acquisition()), ItemStack.EMPTY, GOLD, List.of());
        }
        if (data.mainMaterials().contains("serpent_bird_black_feather")) {
            note("recipe.nest", ModBlocks.SERPENT_BIRD_NEST.get(), GOLD);
        }
        if (data.auxiliaryMaterials().contains("captured_spider")) {
            note("recipe.web", ModItems.SPIDER_BOX.get(), GREEN);
        }
        for (String id : data.auxiliaryMaterials()) {
            for (Herb herb : Herb.values()) {
                if (!herb.isProduct(id)) continue;
                addCard(herb.product().getDescription(), new ItemStack(herb.plant()), GREEN,
                        List.of(new Paragraph(text("habitat." + herb.id()), BODY), new Paragraph(processing(herb), MUTED)));
                break;
            }
        }
        if (key.sequence() == 9 && ("fool".equals(key.pathway()) || "demoness".equals(key.pathway()))) {
            note("recipe.supply", Items.EMERALD, GOLD, minecraft.options.keyShift.getTranslatedKeyMessage(),
                    minecraft.options.keyUse.getTranslatedKeyMessage());
            note("fool".equals(key.pathway()) ? "recipe.supply.seer" : "recipe.supply.assassin", Items.CHEST, GOLD);
            note("recipe.procurement", Items.PAPER, GOLD);
        }
    }

    private void addAlchemy(boolean beyonder) {
        if (!beyonder && cachedLearned.isEmpty()) {
            note("alchemy.empty", Items.WRITABLE_BOOK, GOLD);
            return;
        }
        var use = minecraft.options.keyUse.getTranslatedKeyMessage();
        if (cachedCostExempt) addHeading(text("creative"), GREEN);
        note("alchemy.tools", ModBlocks.ALCHEMY_CAULDRON.get(), GOLD);
        note("alchemy.borrow", Items.GLASS_BOTTLE, GOLD, minecraft.options.keyShift.getTranslatedKeyMessage(), use);
        note("alchemy.order", ModItems.PURE_WATER.get(), GOLD, use);
        note("alchemy.check", ModItems.POTION_RECIPE.get(), GOLD, use);
        note("alchemy.finish", Items.GLASS_BOTTLE, GOLD, minecraft.options.keyShift.getTranslatedKeyMessage(), use,
                PotionRecipe.INFUSION_FROM_SEQUENCE, PotionRecipe.INFUSION_COST);
        note("alchemy.risk", Items.SKELETON_SKULL, WARNING);
    }

    private void addAbilities(boolean beyonder) {
        if (!beyonder) {
            note("abilities.empty", Items.BOOK, GOLD);
            return;
        }
        addHeading(text("current_identity"), GOLD);
        var details = new ArrayList<Paragraph>();
        details.add(new Paragraph(Component.translatable("hud.lordofmysteries.identity.format",
                pathwayName(cachedPathway), cachedSequence), MUTED));
        if (cachedCostExempt) details.add(new Paragraph(text("creative"), GREEN));
        if (cachedMaxDigestion > 0) {
            details.add(new Paragraph(Component.translatable("hud.lordofmysteries.digestion.text",
                    cachedDigestion, cachedMaxDigestion), BODY));
        }
        if (cachedSequence > 0 && PotionRecipeRegistry.get(cachedPathway, cachedSequence - 1) != null) {
            details.add(new Paragraph(text("abilities.advance", cachedSequence - 1,
                    sequenceName(cachedPathway, cachedSequence - 1)), GOLD));
        }
        if (cachedSequence == 0) details.add(new Paragraph(ModItems.getUniqueness(cachedPathway).getDescription(), GOLD));
        else details.add(new Paragraph(text("abilities.cross_pathway"), MUTED));
        addCard(sequenceName(cachedPathway, cachedSequence), identityIcon(cachedPathway, cachedSequence), GOLD, details);

        addAbilityProfile();
        addHeading(text("skills"), GOLD);
        note("abilities.vision", Items.ENDER_EYE, GOLD, ModKeyMappings.TOGGLE_VISION_KEY.getTranslatedKeyMessage());
        var skills = ClientDataCache.getSkills();
        if (skills.isEmpty()) return;
        addHeading(text("abilities.wheel", ModKeyMappings.SKILL_WHEEL_KEY.getTranslatedKeyMessage(),
                ModKeyMappings.USE_SKILL_KEY.getTranslatedKeyMessage()), BODY);
        for (var skill : skills) {
            addCard(skill.displayName(cachedAbilities), skill.icon().get(), skill.color(),
                    List.of(new Paragraph(text("abilities." + skill.id()), MUTED)), skill);
        }
        if (skills.contains(ModSkills.DIVINATION)) {
            note("abilities.omen", ModItems.CITRINE_PENDULUM.get(), GOLD);
            note("abilities.knowledge", ModItems.KNOWLEDGE_VESSEL.get(), GOLD);
            note("abilities.aura", Items.SPYGLASS, GOLD);
            note("abilities.intuition", Items.AMETHYST_SHARD, GOLD);
        }
        if (skills.contains(ModSkills.PAPER_KNIFE)) {
            note("abilities.foresight", Items.ARROW, GOLD);
            note("abilities.balance", Items.FEATHER, GOLD);
            note("abilities.composure", Items.CARVED_PUMPKIN, GOLD);
        }
        if (skills.contains(ModSkills.LIGHTNESS)) {
            note("abilities.agility", Items.LEATHER_BOOTS, GOLD);
            note("abilities.eagle_eye", Items.SPYGLASS, GOLD, minecraft.options.keyShift.getTranslatedKeyMessage(),
                    minecraft.options.keyUse.getTranslatedKeyMessage());
            note("abilities.shadows", Items.BLACK_DYE, GOLD);
            note("abilities.awareness", Items.ENDER_PEARL, GOLD);
            note("abilities.assassin_acting", ModItems.SERPENT_BIRD_BLACK_FEATHER.get(), GOLD);
        }
    }

    /** 按途径和效力合并，未实装主动技能的序列也可查阅。 */
    private void addAbilityProfile() {
        addHeading(text("abilities.profile"), GOLD);
        var paths = new ArrayList<>(cachedAbilities.masks().keySet());
        paths.sort(Comparator.comparing((String path) -> !path.equals(cachedPathway)).thenComparing(Comparator.naturalOrder()));
        boolean hasInherited = false;
        for (String path : paths) {
            int highest = cachedAbilities.highestSequence(path);
            var owned = new ArrayList<Component>();
            var inherited = new ArrayList<Component>();
            for (int seq = 9; seq >= highest; seq--) {
                var group = cachedAbilities.owns(path, seq) ? owned : inherited;
                group.add(text("recipe.entry", seq, sequenceName(path, seq)));
            }
            var details = new ArrayList<Paragraph>(2);
            addPowerLine(details, owned, 1, GREEN);
            addPowerLine(details, inherited, AbilityProfile.INHERITED_POWER, GOLD);
            hasInherited |= !inherited.isEmpty();
            addCard(pathwayName(path), identityIcon(path, highest), BODY, details);
        }
        if (hasInherited) {
            addHeading(text("abilities.restore", percent(AbilityProfile.INHERITED_POWER),
                    percent(AbilityProfile.RESTORATION_CHANCE)), MUTED);
        }
    }

    private static ItemStack identityIcon(String path, int sequence) {
        return stackOf(sequence == 0 ? ModItems.getUniqueness(path) : ModItems.getPureCharacteristic(path, sequence));
    }

    private static void addPowerLine(List<Paragraph> details, List<Component> sequences, float power, int color) {
        if (sequences.isEmpty()) return;
        var line = Component.literal(percent(power) + "   ");
        for (int i = 0; i < sequences.size(); i++) {
            if (i > 0) line.append(Component.translatable("gui.lordofmysteries.list_separator"));
            line.append(sequences.get(i));
        }
        details.add(new Paragraph(line, color));
    }

    private static String percent(double value) {
        return Math.round(value * 100) + "%";
    }

    /** 将材料 ID 列表拼接成一行文本段落追加到详情中 */
    private void addMaterials(List<Paragraph> detail, String label, List<String> ids) {
        if (ids == null || ids.isEmpty()) return;
        MutableComponent materials = text(label, ids.size()).append(" ");
        for (int i = 0; i < ids.size(); i++) {
            if (i > 0) materials.append(Component.translatable("gui.lordofmysteries.list_separator"));
            materials.append(materialName(ids.get(i)));
        }
        detail.add(new Paragraph(materials, BODY));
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
        rows.add(new BookRow(contentHeight, height, lines, false, color, ItemStack.EMPTY, null, null));
        contentHeight += height + 2;
    }

    /** 添加卡片行：标题加若干详情段落，带图标与左侧强调条 */
    private void addCard(Component title, ItemStack icon, int accent, List<Paragraph> details) {
        addCard(title, icon, accent, details, null);
    }

    private void addCard(Component title, ItemStack icon, int accent, List<Paragraph> details, ModSkills.SkillEntry skill) {
        addCard(title, icon, accent, details, skill, null);
    }

    private void addCard(Component title, ItemStack icon, int accent, List<Paragraph> details, ModSkills.SkillEntry skill,
                         Runnable action) {
        var lines = new ArrayList<BookLine>();
        int textWidth = contentRight - contentLeft - 2 * CARD_PADDING - (icon.isEmpty() ? 0 : ICON_SIZE + 6);
        wrap(lines, title, details.isEmpty() ? BODY : accent, textWidth);
        for (Paragraph detail : details) {
            wrap(lines, detail.text(), detail.color(), textWidth);
        }
        int height = Math.max(icon.isEmpty() ? 0 : ICON_SIZE, lineHeight() * lines.size()) + 2 * CARD_PADDING;
        rows.add(new BookRow(contentHeight, height, lines, true, accent, icon, skill, action));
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
        if (keyCode == GLFW.GLFW_KEY_LEFT || keyCode == GLFW.GLFW_KEY_RIGHT) {
            Chapter[] chapters = Chapter.values();
            int step = keyCode == GLFW.GLFW_KEY_LEFT ? -1 : 1;
            selectChapter(chapters[Math.floorMod(chapter.ordinal() + step, chapters.length)]);
            for (var child : children()) {
                if (child instanceof ChapterButton tab && tab.target == chapter) setFocused(tab);
            }
            return true;
        }
        if (maxScroll > 0 && !(index != null && getFocused() == index
                && (keyCode == GLFW.GLFW_KEY_UP || keyCode == GLFW.GLFW_KEY_DOWN))) {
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
        if (maxScroll > 0 && mouseX >= contentLeft && mouseX < right && mouseY >= contentTop && mouseY < contentBottom) {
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
        if (button == GLFW.GLFW_MOUSE_BUTTON_LEFT && mouseX >= contentLeft && mouseX < contentRight
                && mouseY >= contentTop && mouseY < contentBottom) {
            double offset = mouseY - contentTop + (int) scrollOffset;
            for (var row : rows) {
                if (row.action() != null && offset >= row.top() && offset < row.top() + row.height()) {
                    row.action().run();
                    return true;
                }
            }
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
    private record BookRow(int top, int height, List<BookLine> lines, boolean card, int accent, ItemStack icon,
                           ModSkills.SkillEntry skill, Runnable action) {}

    /** 配方唯一标识：途径 + 序列（用于已展示去重） */
    private record RecipeKey(String pathway, int sequence) {}

    private final class ChapterButton extends Button {
        private final Chapter target;

        ChapterButton(Chapter target, int x, int y, int width) {
            super(x, y, width, 25, text("tab." + target.name().toLowerCase(Locale.ROOT)),
                    button -> selectChapter(target), DEFAULT_NARRATION);
            this.target = target;
        }

        @Override
        protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
            boolean selected = target == chapter;
            boolean highlight = isHoveredOrFocused();
            if (selected || highlight) {
                graphics.fill(getX(), getY(), getRight(), getBottom(), selected ? 0xFF393040 : BORDER);
            }
            if (selected) graphics.fill(getX(), getBottom() - 1, getRight(), getBottom() + 1, GOLD);
            renderScrollingString(graphics, font, 3, selected ? GOLD : highlight ? BODY : MUTED);
        }
    }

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
