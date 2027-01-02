package com.nightydead.lordofmysteries.datagen;

import com.nightydead.lordofmysteries.LordofMysteries;
import com.nightydead.lordofmysteries.block.ModBlocks;
import com.nightydead.lordofmysteries.item.ModItems;
import com.nightydead.lordofmysteries.item.ModItems.PathwayDef;
import net.minecraft.data.PackOutput;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.common.data.LanguageProvider;

import java.util.Map;

/**
 * 英文语言文件数据提供者
 * 负责生成完整的 en_us.json 语言文件，涵盖所有模组内容的英文翻译
 * <p>
 * 包括：物品/方块名称、途径/序列名称、HUD 文本、UI 界面、
 * 炼药锅消息、非凡者系统消息、结构名称、按键绑定等
 */
public class ModEnUsLangProvider extends LanguageProvider {

    /** 途径 ID → 英文显示名称映射 */
    private static final Map<String, String> PATHWAY_EN = Map.ofEntries(
            Map.entry("fool", "The Fool"),
            Map.entry("error", "The Error"),
            Map.entry("door", "The Door"),
            Map.entry("visionary", "Visionary"),
            Map.entry("hanged_man", "The Hanged Man"),
            Map.entry("tyrant", "Tyrant"),
            Map.entry("sun", "The Sun"),
            Map.entry("white_tower", "White Tower"),
            Map.entry("hermit", "The Hermit"),
            Map.entry("paragon", "Paragon"),
            Map.entry("darkness", "Darkness"),
            Map.entry("death", "Death"),
            Map.entry("twilight_giant", "Twilight Giant"),
            Map.entry("red_priest", "Red Priest"),
            Map.entry("demoness", "Demoness"),
            Map.entry("abyss", "Abyss"),
            Map.entry("chained", "Chained"),
            Map.entry("moon", "The Moon"),
            Map.entry("mother", "Mother"),
            Map.entry("justiciar", "Justiciar"),
            Map.entry("black_emperor", "Black Emperor"),
            Map.entry("wheel_of_fortune", "Wheel of Fortune")
    );

    /**
     * 构造英文语言文件提供者
     *
     * @param output 数据包输出目录
     */
    public ModEnUsLangProvider(PackOutput output) {
        super(output, LordofMysteries.MODID, "en_us");
    }

    /**
     * 注册所有英文翻译条目
     */
    @Override
    protected void addTranslations() {
        add("screen.lordofmysteries.knowledge.tab.records", "Field notes");
        add("screen.lordofmysteries.knowledge.records.pins", "Checklist");
        add("screen.lordofmysteries.knowledge.records.maps", "Survey sites");
        add("screen.lordofmysteries.knowledge.records.history", "The latest %s Overworld survey sites are saved here. Resources may have been collected since the survey.");
        add("screen.lordofmysteries.knowledge.records.count", "Checklist (%1$s / %2$s)");
        add("screen.lordofmysteries.knowledge.records.empty", "Select a learned formula on the left and click an ingredient to mark it. Survey maps are filed under Survey sites.");
        add("screen.lordofmysteries.knowledge.records.remove", "Click an ingredient to remove it. The latest known survey site is shown where available.");
        add("screen.lordofmysteries.knowledge.records.toggle", "Click an ingredient to add it to the checklist or remove it.");
        add("screen.lordofmysteries.knowledge.records.full", "The checklist is full. Remove an ingredient first.");
        add("screen.lordofmysteries.knowledge.records.manage", "Mark ingredients  ›");
        add("screen.lordofmysteries.knowledge.records.stock", "In inventory × %s");
        add("screen.lordofmysteries.knowledge.records.pinned", "[Marked] %s");
        add("screen.lordofmysteries.knowledge.records.unpinned", "[Unmarked] %s");
        add("merchant.lordofmysteries.supply.nearby", "%1$s offers supplies at (%2$s, %3$s, %4$s). Sneak and interact with an empty main hand or paper.");
        add("merchant.lordofmysteries.supply.wandering", "%1$s offers supplies at (%2$s, %3$s, %4$s). Sneak and interact with an empty main hand. Traders may be invisible at night.");
        add("screen.lordofmysteries.knowledge.journal.outreach.title", "Supplies in the wild");
        add("screen.lordofmysteries.knowledge.journal.outreach", "After a few minutes, mortals on the Overworld surface may meet a wandering trader if no supplier is nearby. With an empty main hand, use [%1$s] + [%2$s]. Trade kelp, cobblestone or logs for emeralds to buy paper, formulas and ingredients.");
        add("camp.lordofmysteries.merchant", "Caravan merchant");
        add("camp.lordofmysteries.herbalist", "Caravan herbalist");
        add("screen.lordofmysteries.knowledge.journal.camp.title", "Caravan camps");
        add("screen.lordofmysteries.knowledge.journal.camp", "Look for smoke between two tents. Gardens favor local herbs. Camps have a cartography table and a public cauldron. Hold paper and use [%1$s] + [%2$s] on a merchant or herbalist for supplies, processing and orders.");
        add("screen.lordofmysteries.knowledge.journal.fieldwork.title", "Material surveys");
        add("screen.lordofmysteries.knowledge.journal.fieldwork", "Hold paper in your main hand and use [%1$s] + [%2$s] on a cartography table. In the field, use the same keys with an empty map while facing air. Choose an herb, geode or blackstone lake. Surveys check generated terrain up to eight chunks in each direction, including unloaded areas. Supplies are spent only on a confirmed find.");
        add("survey.lordofmysteries.geode", "Amethyst geode survey");
        add("survey.lordofmysteries.geothermal", "Geothermal cave survey");
        add("survey.lordofmysteries.herb", "%s gathering map");
        add("survey.lordofmysteries.mark", "Red cross  %s");
        add("survey.lordofmysteries.target", "Deposit or lake  %s");
        add("survey.lordofmysteries.herb.note", "Live plants were sighted here. Harvesting may change the site.");
        add("survey.lordofmysteries.geode.note", "The underground marker may require digging. Preserve budding amethyst.");
        add("survey.lordofmysteries.geothermal.note", "The cross marks an underground approach. Follow the caves. Avoid digging straight down.");
        add("survey.lordofmysteries.search", "Surveying nearby terrain. Keep holding the same item.");
        add("survey.lordofmysteries.found", "Survey complete. Red cross at %s.");
        add("survey.lordofmysteries.miss", "No site confirmed nearby. Nothing was used. Explore another area and try again.");
        add("survey.lordofmysteries.menu", "Survey · Select a target");
        add("screen.lordofmysteries.knowledge.recipe.seer_ruins", "The observatory holds star crystals and lava octopus blood. Apothecary cottages supply pure water, night perfume juice and poison hemlock juice. Gardens vary, so look for gold mint and dragon blood herb. Both sites have equipment to mix and bottle potions.");
        add("screen.lordofmysteries.knowledge.recipe.seer_ruins.title", "Tower and herb garden");
        add("screen.lordofmysteries.knowledge.journal.survey", "Look for survey maps in shipwreck map chests, cartographer houses, ruined portals and outposts. Each ruin also holds a map to the other. A red cross marks the site. A blank map means none was found nearby.");
        add("screen.lordofmysteries.knowledge.journal.survey.title", "Survey maps");
        add("screen.lordofmysteries.knowledge.journal.cottage", "A brick chimney rises above the broken roof. Herbs grow inside the fence. Search indoors for herbal juices, pure water, the Assassin formula and an alchemy cauldron.");
        add("screen.lordofmysteries.knowledge.journal.cottage.title", "Ruined Apothecary");
        add("screen.lordofmysteries.knowledge.journal.observatory", "Look for a broken stone tower crowned by a copper ring and a glowing crystal. A chest near the ground-floor shelves holds the Seer formula and its main ingredients.");
        add("screen.lordofmysteries.knowledge.journal.observatory.title", "Abandoned Observatory");
        add("tooltip.lordofmysteries.potion.advancement", "Mortals have only a %s chance of success. Failure causes loss of control.");
        add("map.lordofmysteries.apothecary_ruin", "Ruined Apothecary Survey");
        add("map.lordofmysteries.abandoned_observatory", "Abandoned Observatory Survey");
        add("message.lordofmysteries.cauldron.finished_potion", "A finished potion cannot be used as an ingredient.");
        add("message.lordofmysteries.absorption.full", "Absorbing this would exceed the limit of %s characteristics. You keep the item.");
        add("merchant.lordofmysteries.supply.title", "Apothecary");
        add("merchant.lordofmysteries.supply.borrow", "Sneak and use a glass bottle on a cleric or wandering trader to borrow a cauldron.");
        add("merchant.lordofmysteries.supply.receipt", "Order · %s");
        add("merchant.lordofmysteries.supply.price", "%1$s emeralds total, %2$s deposit, %3$s due.");
        add("merchant.lordofmysteries.supply.delivery", "After one day of play, bring paper to any cleric or wandering trader to pay the balance.");
        add("merchant.lordofmysteries.supply.refund", "Exchange paper for a refund. One order per player. No receipt required.");
        add("merchant.lordofmysteries.supply.placed", "Ordered %1$s. Collect it after one day of play.");
        add("merchant.lordofmysteries.supply.waiting", "%1$s will be ready in about %2$s minutes. Trade one paper to cancel for a refund.");
        add("merchant.lordofmysteries.supply.ready", "%1$s is ready. Pay %2$s emeralds or trade one paper to cancel for a refund.");
        add("merchant.lordofmysteries.supply.paid", "Balance paid. Collected %1$s.");
        add("merchant.lordofmysteries.supply.cancelled", "Order cancelled. Deposit refunded.");
        add("message.lordofmysteries.cauldron.unrecoverable", "These ingredients are ambiguous or exceed 256 components. The contents are unchanged.");
        add("message.lordofmysteries.cauldron.separate_first", "Separate the contents at a ritual altar first.");
        add("message.lordofmysteries.cauldron.borrowed", "A cauldron has been placed nearby. It will be reclaimed when empty.");
        add("message.lordofmysteries.cauldron.nearby", "Follow the sparks to the shared cauldron nearby.");
        add("message.lordofmysteries.cauldron.no_space", "There is no space nearby. Try borrowing a cauldron on open, level ground.");
        add("screen.lordofmysteries.cauldron.scroll", "Scroll  %1$s–%2$s");
        add("screen.lordofmysteries.knowledge.journal.supply.title", "Apothecary services");
        add("screen.lordofmysteries.knowledge.journal.supply", "Hold paper in your main hand and press [%1$s] + [%2$s] on a cleric or wandering trader to browse ingredients and formulas. Sell wheat, beetroot or oak logs for emeralds.");
        add("screen.lordofmysteries.knowledge.alchemy.borrow.title", "Borrowing a cauldron");
        add("screen.lordofmysteries.knowledge.alchemy.borrow", "Hold a glass bottle in your main hand and press [%1$s] + [%2$s] on a cleric or wandering trader. Sparks mark the shared cauldron. Keep the bottle for the potion. Empty cauldrons are reclaimed.");
        add("screen.lordofmysteries.knowledge.recipe.supply.title", "Ingredients and processing");
        add("screen.lordofmysteries.knowledge.recipe.supply", "Use [%1$s] + [%2$s] with paper on a cleric or wandering trader to buy pure water, auxiliary or main ingredients. Trade herbs and a water bottle for juice, or a buttercup and an empty bottle for oil.");
        add("screen.lordofmysteries.knowledge.recipe.procurement.title", "Placing an order");
        add("screen.lordofmysteries.knowledge.recipe.procurement", "Once you know the formula, order one main ingredient for one paper and a deposit of 4 emeralds. After one day of play, bring paper to any supplier and pay the balance. One order at a time. Trade paper to cancel.");
        add("screen.lordofmysteries.knowledge.recipe.supply.seer.title", "Seer ingredients");
        add("screen.lordofmysteries.knowledge.recipe.supply.seer", "Star crystal costs 16 emeralds in stock or 12 by order. Lava octopus blood costs 20 or 16. Both are available in the Overworld.");
        add("screen.lordofmysteries.knowledge.recipe.supply.assassin.title", "Assassin ingredients");
        add("screen.lordofmysteries.knowledge.recipe.supply.assassin", "Shadow poison flower root costs 12 emeralds in stock or 9 by order. Serpent bird's black feather costs 16 or 12.");
        // ==================== 聚合并凡特性 ====================
        add(ModItems.AGGREGATED_CHARACTERISTIC.get(), "Aggregated Characteristic");

        // ==================== 途径名称 + 序列名称 + 非凡特性 + 魔药（通过数据驱动批量生成）====================
        for (Map.Entry<String, PathwayDef> pwEntry : ModItems.getPathwayData().entrySet()) {
            PathwayDef def = pwEntry.getValue();
            String pathwayId = def.pathwayId();
            String[] engNames = def.engNames();

            // 途径显示名称
            String pathwayDisplay = PATHWAY_EN.getOrDefault(pathwayId, toDisplayName(pathwayId));
            add("pathway.lordofmysteries." + pathwayId, pathwayDisplay);
            add(ModItems.getUniqueness(pathwayId), toDisplayName(engNames[9]) + " Uniqueness");

            for (int seq = 9; seq >= 0; seq--) {
                int idx = 9 - seq;
                String eng = engNames[idx];
                String displayName = eng.equals("illuminator_of_civilization") ? "Illuminator" : toDisplayName(eng);

                // 序列显示名称
                add("sequence.lordofmysteries." + pathwayId + "." + seq, displayName);

                // 非凡特性
                Item characteristic = ModItems.getPureCharacteristic(pathwayId, seq);
                if (characteristic != null) {
                    add(characteristic, displayName + " Characteristic");
                }
                // 魔药
                Item potion = ModItems.getPurePotion(pathwayId, seq);
                if (potion != null) {
                    add(potion, displayName + " Potion");
                }
            }
        }

        // 额外途径（未在 PathwayDef 中注册的）
        add("pathway.lordofmysteries.none", "None");
        add("pathway.lordofmysteries.morgany", "Mother Tree of Desire");

        // ==================== 魔药配方物品 ====================
        add(ModBlocks.BUTTERCUP.get(), "Buttercup");
        add(ModBlocks.SHADOW_POISON_FLOWER.get(), "Shadow Poison Flower");
        add(ModBlocks.FOREST_WEB.get(), "Forest Web");
        add(ModBlocks.SERPENT_BIRD_NEST.get(), "Serpent Bird Nest");
        add(ModItems.SPIDER_BOX.get(), "Spider Box");
        add(ModItems.SERPENT_BIRD_SPAWN_EGG.get(), "Serpent Bird Spawn Egg");
        add("entity.lordofmysteries.serpent_bird", "Serpent Bird");
        add("message.lordofmysteries.forage.guarded", "A serpent bird guards the nest. Sneak and use an empty hand.");
        add("message.lordofmysteries.forage.empty", "Already gathered. Come back later.");
        add("message.lordofmysteries.assassin.acting_strike", "§6Backstab! Digestion +%s (%s/%s)");
        add("message.lordofmysteries.assassin.acting_feather", "§6Feather stolen. Digestion +%s (%s/%s)");
        add("screen.lordofmysteries.knowledge.hint.bird", "New note · Circling wings");
        add("screen.lordofmysteries.knowledge.hint.nest", "New note · A torn page");
        add("screen.lordofmysteries.knowledge.journal.cliff.rumor.title", "A Shepherd’s Tale");
        add("screen.lordofmysteries.knowledge.journal.cliff.rumor", "A shepherd swears a black-winged snake lives above the meadow cliffs. Fishers tell a similar tale. Look up when you reach a cliff or a stony shore.");
        add("screen.lordofmysteries.knowledge.journal.cliff.bird.title", "Always the Same Ledge");
        add("screen.lordofmysteries.knowledge.journal.cliff.bird", "The shadow is a bird with a serpent’s tail. It keeps circling back to rest on the same ledge. Wait for it to fold its wings, then take a closer look at the ring of twigs beneath it.");
        add("screen.lordofmysteries.knowledge.journal.cliff.nest.title", "Writing Among the Twigs");
        add("screen.lordofmysteries.knowledge.journal.cliff.nest", "A brittle page lines the nest. Hold a sheet of paper and press [%s] on the nest to copy it. Hold the copy and use it while looking away from blocks to read it.");
        add("screen.lordofmysteries.knowledge.journal.cliff.read.title", "The Purpose of the Feather");
        add("screen.lordofmysteries.knowledge.journal.cliff.read", "The sketch in the Assassin formula matches a feather shed by the cliff bird. See Recipes for ingredients and preparation. Tread softly and leave the nest intact.");
        add("screen.lordofmysteries.knowledge.journal.cliff.assassin.title", "Back to the Cliffs");
        add("screen.lordofmysteries.knowledge.journal.cliff.assassin", "Even the twigs in the cracks stand out now. Turn to Abilities to learn your new skills. Can you slip a feather out from under the watchful bird?");
        add("screen.lordofmysteries.knowledge.brewing.buttercup", "Brew an Awkward Potion with a buttercup or buttercup oil to make a Potion of Swiftness.");
        add("screen.lordofmysteries.knowledge.brewing.shadow_poison_flower", "Brew an Awkward Potion with a shadow poison flower or its petals to make a Potion of Poison.");
        add("tooltip.lordofmysteries.recipe.read_cliff_notes", "Use this paper to study the formula. Quantities and sources appear in the Book of Knowledge.");
        add("screen.lordofmysteries.knowledge.abilities.assassin_acting.title", "Acting as an Assassin");
        add("screen.lordofmysteries.knowledge.abilities.assassin_acting", "Backstab an unaware monster with Mighty Blow for 2 digestion or an animal for 1. Each target counts once every two minutes. Sneak and take a feather from a guarded nest for 3.");
        add("screen.lordofmysteries.knowledge.habitat.buttercup", "Look for yellow flowers in sunny plains, meadows, flower forests and cherry groves.");
        add("screen.lordofmysteries.knowledge.touch.buttercup", "Touching a buttercup briefly boosts movement speed.");
        add("screen.lordofmysteries.knowledge.processing.buttercup", "Craft one buttercup with one glass bottle for 10 drops of oil.");
        add("screen.lordofmysteries.knowledge.habitat.shadow_poison_flower", "Found in the shade of trees in forests, taigas, swamps and jungles.");
        add("screen.lordofmysteries.knowledge.touch.shadow_poison_flower", "Touching the blossoms briefly poisons you. Sneak to avoid the poison.");
        add("screen.lordofmysteries.knowledge.processing.shadow_poison_flower", "Shear the flowers for petals and leave the roots to bloom again. A hoe harvests the roots and any remaining petals.");
        add(ModItems.POTION_RECIPE.get(), "Potion Recipe");

        // ==================== 魔药主材与特殊物品 ====================
        add(ModItems.LAVA_OCTOPUS_BLOOD.get(), "Lava Octopus Blood");
        add(ModItems.STAR_CRYSTAL.get(), "Star Crystal");
        add(ModItems.ADULT_HORNACIS_GRAY_GOAT_UNICORN_CRYSTAL.get(), "Adult Hornacis Gray Goat Unicorn Crystal");
        add(ModItems.COMPLETE_HUMAN_FACE_ROSE.get(), "Complete Human-Face Rose");
        add(ModItems.PURE_WATER.get(), "Pure Water");
        add(ModItems.RITUAL_DAGGER.get(), "Ritual Dagger");
        add(ModItems.MYSTIC_DUST.get(), "Mystic Dust");
        add(ModItems.KNOWLEDGE_VESSEL.get(), "Knowledge Vessel");
        add(ModItems.CITRINE_SHARD.get(), "Citrine Shard");
        add(ModItems.CITRINE_PENDULUM.get(), "Citrine Pendulum");
        add(ModItems.LAVA_OCTOPUS_SPAWN_EGG.get(), "Lava Octopus Spawn Egg");
        add("item.lordofmysteries.pure_water.pure_water.effect.empty", "Pure Water");
        add("tooltip.lordofmysteries.pure_water.desc", "The base solvent for potion brewing, pure and impurity-free.");

        // 原版药水容器及药箭
        add("item.minecraft.lingering_potion.effect.lordofmysteries.absorption", "Lingering Potion of Absorption");
        add("item.minecraft.lingering_potion.effect.lordofmysteries.glowing", "Lingering Potion of Glowing");
        add("item.minecraft.potion.effect.lordofmysteries.absorption", "Potion of Absorption");
        add("item.minecraft.potion.effect.lordofmysteries.glowing", "Potion of Glowing");
        add("item.minecraft.splash_potion.effect.lordofmysteries.absorption", "Splash Potion of Absorption");
        add("item.minecraft.splash_potion.effect.lordofmysteries.glowing", "Splash Potion of Glowing");
        add("item.minecraft.tipped_arrow.effect.lordofmysteries.absorption", "Arrow of Absorption");
        add("item.minecraft.tipped_arrow.effect.lordofmysteries.glowing", "Arrow of Glowing");

        // ==================== 魔药辅助材料 ====================
        add(ModItems.NIGHT_PERFUME_JUICE.get(), "Night Perfume Juice");
        add(ModItems.GOLD_MINT_LEAF.get(), "Gold Mint Leaf");
        add(ModItems.POISON_HEMLOCK_JUICE.get(), "Poison Hemlock Juice");
        add(ModItems.DRAGON_BLOOD_POWDER.get(), "Dragon Blood Powder");
        add(ModItems.MANDRAKE_JUICE.get(), "Mandrake Juice");
        add(ModItems.BLACK_EDGED_SUNFLOWER_POWDER.get(), "Black-Edged Sunflower Powder");
        add(ModItems.GOLDEN_CLOAK_GRASS_POWDER.get(), "Golden Cloak Grass Powder");

        // ==================== 方块 ====================
        add(ModBlocks.EXAMPLE_BLOCK.get(), "Example Block");
        add(ModBlocks.NIGHT_PERFUME_HERB.get(), "Night Perfume Herb");
        add(ModBlocks.GOLD_MINT_HERB.get(), "Gold Mint Herb");
        add(ModBlocks.POISON_HEMLOCK_HERB.get(), "Poison Hemlock");
        add(ModBlocks.DRAGON_BLOOD_HERB.get(), "Dragon Blood Herb");
        add(ModBlocks.MANDRAKE_HERB.get(), "Mandrake");
        add(ModBlocks.BLACK_EDGED_SUNFLOWER.get(), "Black-Edged Sunflower");
        add(ModBlocks.GOLDEN_CLOAK_GRASS.get(), "Golden Cloak Grass");
        add(ModBlocks.ALCHEMY_CAULDRON.get(), "Alchemy Cauldron");
        add(ModBlocks.RITUAL_ALTAR.get(), "Ritual Altar");
        add(ModBlocks.CITRINE_CLUSTER.get(), "Citrine Cluster");

        // ==================== 创造模式标签页 ====================
        add("itemGroup.characteristic_tab", "Characteristic");
        add("itemGroup.potion_tab", "Potion");
        add("itemGroup.mod_block_tab", "Block");
        add("itemGroup.potion_main_material_tab", "Potion Main Material");
        add("itemGroup.potion_auxiliary_materials_tab", "Potion Auxiliary Materials");
        add("itemGroup.natural_item_tab", "Natural Item");
        add("itemGroup.recipe_tab", "Potion Recipes");
        add("itemGroup.mod_item_tab", "Mod Items");
        add("itemGroup.spawn_egg_tab", "Spawn Eggs");

        // ==================== 炼药锅交互消息 ====================
        add("message.lordofmysteries.cauldron.item_added", "§a[Alchemy Cauldron] §fMaterial added.");
        add("message.lordofmysteries.cauldron.item_removed", "§e[Alchemy Cauldron] §fMaterial removed.");
        add("message.lordofmysteries.cauldron.brew.success", "§6[Alchemy Cauldron] §aBrewing succeeded! A potion is forming...");
        add("message.lordofmysteries.cauldron.brew.failed", "§c[Alchemy Cauldron] §4Brewing failed! The materials have been corrupted...");
        add("message.lordofmysteries.cauldron.brew.failed_no_main", "§7[Alchemy Cauldron] Brewing failed, but no main materials were involved. The materials have dissipated.");
        add("message.lordofmysteries.cauldron.brew.penalty", "§4[Alchemy Cauldron] §cThe failed brew surges with chaotic energy, draining your vitality and sanity!");
        add("message.lordofmysteries.cauldron.need_beyonder", "§e[Alchemy Cauldron] §fOnly a Beyonder can infuse Sequence %s to 0 potions. The ingredients are still in the cauldron.");
        add("message.lordofmysteries.cauldron.need_spirituality", "§e[Alchemy Cauldron] §fThis potion requires %s Spirituality. The ingredients are still in the cauldron.");
        add("message.lordofmysteries.cauldron.potion_taken", "§a[Alchemy Cauldron] §fYou collected the potion from the cauldron.");
        add("message.lordofmysteries.cauldron.characteristic_taken", "§e[Alchemy Cauldron] §fYou retrieved the aggregated characteristic.");
        add("message.lordofmysteries.cauldron.empty_hand", "§e[Alchemy Cauldron] §fEmpty both hands, then sneak and use the cauldron to mix the potion.");
        add("message.lordofmysteries.cauldron.use_bottle", "§e[Alchemy Cauldron] §fUse a glass bottle to collect the potion.");
        add("message.lordofmysteries.cauldron.brewed_block", "§e[Alchemy Cauldron] §fThe cauldron has finished brewing. Collect the result first.");

        // ==================== 仪式祭坛交互消息 ====================
        add("message.lordofmysteries.ritual.need_open_sky", "§c[Ritual Altar] The ritual must be performed under the open sky!");
        add("message.lordofmysteries.ritual.need_aggregated", "§c[Ritual Altar] An Aggregated Characteristic must be placed on the altar!");
        add("message.lordofmysteries.ritual.no_features", "§c[Ritual Altar] No separable characteristics in the aggregated mass!");
        add("message.lordofmysteries.ritual.need_spirituality", "§c[Ritual Altar] Not enough spirituality! Requires %s points.");
        add("message.lordofmysteries.ritual.need_sanity", "§c[Ritual Altar] Not enough sanity! Requires %s points.");
        add("message.lordofmysteries.ritual.success", "§6[Ritual Altar] §eLightning strikes! The characteristic has been separated!");
        add("message.lordofmysteries.ritual.separate_failed", "§eThe contents cannot be identified. The original item is unchanged.");

        // ==================== 配方学习消息 ====================
        add("message.lordofmysteries.recipe.learned", "§a[Recipe] §fLearned the %s Pathway potion recipe for Sequence %d, %s.");
        add("message.lordofmysteries.recipe.already_known", "§7[Recipe] This recipe is already known.");

        // ==================== HUD 显示文本 ====================
        add("hud.lordofmysteries.identity.mortal", "Mortal");
        add("hud.lordofmysteries.identity.format", "%s Pathway (Sequence %s)");
        add("hud.lordofmysteries.sanity.text", "Sanity: %s / %s");
        add("hud.lordofmysteries.spirituality.text", "Spirituality: %s / %s");
        add("hud.lordofmysteries.digestion.text", "Potion Digestion: %s / %s");

        // ==================== 按键绑定 ====================
        add("key.categories.lordofmysteries", "Lord of Mysteries - Powers");
        add("key.lordofmysteries.toggle_vision", "Toggle Spirit Vision");
        add("key.lordofmysteries.skill_wheel", "Skill Wheel (Select Skill)");
        add("key.lordofmysteries.use_skill", "Use Selected Skill");
        add("key.lordofmysteries.knowledge_panel", "Book of Knowledge");

        // ==================== 技能 ====================
        add("skill.lordofmysteries.spirit_vision", "Spirit Vision");
        add("skill.lordofmysteries.divination", "Divination");
        add("skill.lordofmysteries.paper_knife", "Paper Knife");
        add("skill.lordofmysteries.spirituality_wall", "Wall of Spirituality");
        add("skill.lordofmysteries.wheel.empty_slot", "Empty");
        add("skill.lordofmysteries.wheel.quick", "Release %s to cast   ·   Center to cancel");
        add("skill.lordofmysteries.wheel.keep", "Right-click to select");
        add("screen.lordofmysteries.setup.open", "Wheel & HUD");
        add("screen.lordofmysteries.setup.title", "Skill wheel");
        add("screen.lordofmysteries.setup.pool", "Skill pool   %s");
        add("screen.lordofmysteries.setup.none", "No active skills unlocked yet.");
        add("screen.lordofmysteries.setup.slot", "Direction %s");
        add("screen.lordofmysteries.setup.empty", "Empty");
        add("screen.lordofmysteries.setup.hud", "Edit HUD");
        add("screen.lordofmysteries.setup.guide", "Choose a slot, then a skill. Right-click a slot to clear it.");
        add("screen.lordofmysteries.setup.quick", "Cast on release");
        add("screen.lordofmysteries.setup.select", "Select on release");
        add("screen.lordofmysteries.setup.drag", "Drag the HUD to move. Scroll or use − / + to resize.");
        add("screen.lordofmysteries.knowledge.recipe.nest.title", "Cliffside Nests");
        add("screen.lordofmysteries.knowledge.recipe.nest", "Look for serpent birds in meadows, windswept hills or stony shores. Empty both hands, sneak and use the nest. A feather returns after one game day. Wandering traders sometimes sell feathers or roots.");
        add("screen.lordofmysteries.knowledge.recipe.web.title", "Catching Spiders");
        add("screen.lordofmysteries.knowledge.recipe.web", "Use an empty hand on a forest web for string. Craft one string with two planks, then use the box in either hand on a web with a red-eyed spider. Empty webs recover in about two minutes.");
        add("acquisition.lordofmysteries.potion_recipe.demoness_9", "Craft vinegar from an apple, sugar and a glass bottle. Add all four auxiliaries before the roots and feather.");
        add(ModItems.SHADOW_POISON_FLOWER_ROOT.get(), "Shadow Poison Flower Root");
        add(ModItems.SERPENT_BIRD_BLACK_FEATHER.get(), "Serpent Bird's Black Feather");
        add(ModItems.STRONG_VINEGAR.get(), "Strong Vinegar (100 mL)");
        add(ModItems.SHADOW_POISON_FLOWER_PETALS.get(), "Shadow Poison Flower Petals (3)");
        add(ModItems.BUTTERCUP_OIL.get(), "Buttercup Oil (10 drops)");
        add(ModItems.CAPTURED_SPIDER.get(), "Live Spider (1)");
        add("skill.lordofmysteries.lightness", "Lightness");
        add("skill.lordofmysteries.mighty_blow", "Mighty Blow");

        add("hud.lordofmysteries.assassin.hidden", "In shadow");
        add("hud.lordofmysteries.assassin.exposed", "Exposed");
        add("hud.lordofmysteries.assassin.alerted", "Target spotted you");
        add("hud.lordofmysteries.assassin.lightness", "Lightness active · %ss");
        add("hud.lordofmysteries.assassin.mighty_blow", "Mighty Blow primed · %ss");
        add("hud.lordofmysteries.assassin.cooldown", "%s cooldown · %ss");
        add("message.lordofmysteries.assassin.not_assassin", "§cOnly an Assassin can use this skill.");
        add("message.lordofmysteries.assassin.cooldown", "§7Skill on cooldown for %s more seconds.");
        add("message.lordofmysteries.assassin.no_spirituality", "§cYou need %s Spirituality to cast this skill.");
        add("message.lordofmysteries.assassin.fall_only", "§7Use Lightness while falling.");
        add("message.lordofmysteries.assassin.once_per_fall", "§7You can use Lightness only once per fall.");
        add("message.lordofmysteries.assassin.backstab", "§6Backstab!");
        add("message.lordofmysteries.assassin.strike", "§dMighty Blow landed!");
        add("screen.lordofmysteries.knowledge.abilities.lightness", "Slow your fall for 1 second. Only distance covered during that second is safe. Once per fall. Costs 8 base Spirituality. Cooldown of 8 seconds.");
        add("screen.lordofmysteries.knowledge.abilities.mighty_blow", "Your next fully charged melee hit within 4 seconds deals 1.25× base damage to any creature or player. Deal 1.5× in the rear 120° arc unless a mob is targeting you. Even a fully absorbed hit spends the charge. Replaces critical hits and prevents sweeping. Costs 15 base Spirituality. Cooldown of 12 seconds.");
        add("screen.lordofmysteries.knowledge.abilities.agility.title", "Agility and Darkvision");
        add("screen.lordofmysteries.knowledge.abilities.agility", "Move 8%% faster and see more clearly in dim light. Darkvision costs no Spirituality and does not stack with Spirit Vision or Night Vision.");
        add("screen.lordofmysteries.knowledge.abilities.eagle_eye.title", "Eagle Eye");
        add("screen.lordofmysteries.knowledge.abilities.eagle_eye", "With empty hands, sneak with [%s] and stand still. Hold [%s] for 1.5× zoom. Cauldrons, ritual altars and gathering sites take priority. Release or move to stop.");
        add("screen.lordofmysteries.knowledge.abilities.shadows.title", "Shadow Stealth");
        add("screen.lordofmysteries.knowledge.abilities.shadows", "Sneak on the ground for 1 second at light level 7 or lower. Ordinary hostile mobs detect you from 40%% closer. This has no effect within 3 blocks or on existing pursuers. Attacking, taking damage, leaving cover or ending your sneak exposes you.");
        add("screen.lordofmysteries.knowledge.abilities.awareness.title", "Reading the Eye");
        add("screen.lordofmysteries.knowledge.abilities.awareness", "A closed eye means you are in shadow. A half-open eye means you are exposed. An open eye means the hostile mob in your sights has spotted you. Only the visible target within 16 blocks is checked. Other foes may still see you.");
        add("hud.lordofmysteries.aura.living", "Living aura · %s");
        add("hud.lordofmysteries.aura.undead", "Undead aura · %s");
        add("hud.lordofmysteries.aura.stable", "Strong");
        add("hud.lordofmysteries.aura.wounded", "Weak");
        add("hud.lordofmysteries.aura.critical", "Fading");
        add("hud.lordofmysteries.danger.omen", "Danger sensed");
        add("hud.lordofmysteries.danger.aim", "%s · Taking aim");
        add("hud.lordofmysteries.danger.melee", "%s · Closing in");
        add("hud.lordofmysteries.danger.explosion", "%s · Blast imminent");
        add("hud.lordofmysteries.danger.projectile", "%s · Incoming projectile");
        add("hud.lordofmysteries.direction.front", "Ahead");
        add("hud.lordofmysteries.direction.front_right", "Front right");
        add("hud.lordofmysteries.direction.right", "Right");
        add("hud.lordofmysteries.direction.back_right", "Back right");
        add("hud.lordofmysteries.direction.back", "Behind");
        add("hud.lordofmysteries.direction.back_left", "Back left");
        add("hud.lordofmysteries.direction.left", "Left");
        add("hud.lordofmysteries.direction.front_left", "Front left");
        add("message.lordofmysteries.wall.dagger", "§cHold a Ritual Dagger to raise a Wall of Spirituality.");
        add("message.lordofmysteries.wall.active", "The wall is already in place.");
        add("message.lordofmysteries.wall.cost", "§cThe wall requires %s Spirituality.");
        add("message.lordofmysteries.wall.start", "§bWall raised for 30 seconds within 4 blocks.");
        add("message.lordofmysteries.wall.end", "The wall has faded.");
        add("message.lordofmysteries.omen.peril", "§cThe pendulum spins rapidly counterclockwise. Danger is close.");
        add("message.lordofmysteries.omen.danger", "§6The pendulum turns counterclockwise. Danger lies ahead.");
        add("message.lordofmysteries.omen.quiet", "§aThe pendulum turns clockwise. No ill omen detected.");
        add("message.lordofmysteries.omen.unclear", "§7The pendulum wavers. The signs are unclear.");
        add("screen.lordofmysteries.knowledge.abilities.spirituality_wall", "Hold a Ritual Dagger and spend 20 base Spirituality to conceal yourself from hostile mobs outside a 4-block radius. The wall lasts 30 seconds and breaks if you leave or attack. Existing pursuers keep chasing.");
        add("screen.lordofmysteries.knowledge.abilities.omen.title", "Reading Omens");
        add("screen.lordofmysteries.knowledge.abilities.omen", "Cast Divination with a Citrine Pendulum and an empty hand. For 10 base Spirituality, sense hostile mobs, lava, fire, magma blocks and tripwires up to 12 blocks ahead. A counterclockwise turn warns of danger. Other traps may go unnoticed.");
        add("screen.lordofmysteries.knowledge.abilities.aura.title", "Aura Reading");
        add("screen.lordofmysteries.knowledge.abilities.aura", "Night vision comes naturally at night or under cover. With Spirit Vision active, aim at a visible creature within 32 blocks to read its vitality and distinguish the living from the undead.");
        add("screen.lordofmysteries.knowledge.abilities.intuition.title", "Spiritual Intuition");
        add("screen.lordofmysteries.knowledge.abilities.intuition", "A warning appears above the crosshair for nearby attackers, impending blasts and incoming projectiles, even with Spirit Vision off.");
        add("screen.lordofmysteries.knowledge.abilities.foresight.title", "Combat Premonition");
        add("screen.lordofmysteries.knowledge.abilities.foresight", "Your senses extend from 8 to 16 blocks. Warnings identify the threat and its direction, including archers taking aim at you.");
        add("screen.lordofmysteries.knowledge.abilities.balance.title", "Body Control and Balance");
        add("screen.lordofmysteries.knowledge.abilities.balance", "Gain 2 maximum health, 1 attack damage, 10% movement speed, faster sneaking and 0.3 knockback resistance. Fall 3 extra blocks safely and take 40% less damage beyond that.");
        add("screen.lordofmysteries.knowledge.abilities.composure.title", "Composure");
        add("screen.lordofmysteries.knowledge.abilities.composure", "While sneaking, you can meet an Enderman’s gaze without provoking it. It will still retaliate if attacked.");
        add("skill.lordofmysteries.wheel.title", "Skill Wheel");
        add("skill.lordofmysteries.wheel.choose", "Choose a skill");
        add("skill.lordofmysteries.wheel.save", "Release %s to select");
        add("skill.lordofmysteries.wheel.cast", "Cast with %s");
        add("skill.lordofmysteries.wheel.mortal_hint", "No skills available");

        // ==================== UI 界面 ====================
        add("screen.lordofmysteries.biome_divination", "Biome Divination");
        add("screen.lordofmysteries.biome_divination.search", "Search biomes…");

        add("screen.lordofmysteries.cauldron.mix", "Empty hands [%1$s]+[%2$s] Mix");
        add("screen.lordofmysteries.cauldron.order", "Ingredient order · %s added");
        add("screen.lordofmysteries.cauldron.order_full", "Ingredient order · Full (%s)");
        add("screen.lordofmysteries.cauldron.row", "%1$s. %2$s");
        add("screen.lordofmysteries.cauldron.withdraw", "Empty main hand [%s] Undo");
        add("screen.lordofmysteries.biome_divination.hint", "↑↓ Select  Enter Confirm  Esc Cancel");
        add("screen.lordofmysteries.structure_divination", "Structure Divination");
        add("screen.lordofmysteries.structure_divination.search", "Search structures…");
        add("screen.lordofmysteries.structure_divination.hint", "↑↓ Select  Enter Confirm  Esc Cancel");
        add("screen.lordofmysteries.structure_divination.loading", "Loading structure list…");
        add("screen.lordofmysteries.knowledge", "Book of Knowledge");
        add("screen.lordofmysteries.knowledge.mortal", "No potion recipes learned yet");
        add("screen.lordofmysteries.knowledge.learned_recipes", "Learned Recipes");
        add("screen.lordofmysteries.knowledge.pathway_recipes", "Pathway Recipes");
        add("screen.lordofmysteries.knowledge.creative", "In Creative mode, actions cost no Spirituality or Sanity. Successful divinations and valid acting still grant Digestion.");
        add("screen.lordofmysteries.knowledge.current_identity", "Current Identity");
        add("screen.lordofmysteries.knowledge.skills", "Mastered Skills");
        add("screen.lordofmysteries.knowledge.main_materials", "Then · Main ingredients (%s)");
        add("screen.lordofmysteries.knowledge.aux_materials", "First · Auxiliary ingredients (%s)");
        add("screen.lordofmysteries.knowledge.acquisition", "Acquisition:");

        // 知识之书与探索引导
        add("gui.lordofmysteries.list_separator", ", ");
        add("screen.lordofmysteries.knowledge.hint.title", "Traces of the Old World");
        add("screen.lordofmysteries.knowledge.hint.open", "Press [%s] to open the Book of Knowledge");
        add("screen.lordofmysteries.knowledge.hint.unbound", "Bind the Book of Knowledge in Controls → Key Binds");
        add("screen.lordofmysteries.knowledge.tab.journal", "Journal");
        add("screen.lordofmysteries.knowledge.tab.herbs", "Herbs");
        add("screen.lordofmysteries.knowledge.tab.recipes", "Recipes");
        add("screen.lordofmysteries.knowledge.tab.alchemy", "Alchemy");
        add("screen.lordofmysteries.knowledge.tab.abilities", "Abilities");
        add("screen.lordofmysteries.knowledge.journal.title", "Traces of the Old World");
        add("screen.lordofmysteries.knowledge.journal.intro", "On plains and meadows, a glimmer above the trees or a patch of carefully planted herbs may mark a ruin.");
        add("screen.lordofmysteries.knowledge.journal.ruins.title", "Ruins and shipwrecks");
        add("screen.lordofmysteries.knowledge.journal.ruins", "Some ruins hold finished potions. Mortals should start with Sequence 9. Hold a formula and press [%s] to study it. Shipwrecks, mineshafts and desert temples can also contain formulas.");
        add("screen.lordofmysteries.knowledge.journal.cleric.title", "Cleric trades");
        add("screen.lordofmysteries.knowledge.journal.cleric", "Village clerics wear purple robes and accept emeralds. Novice clerics may sell Sequence 9 recipes suitable for mortals.");
        add("screen.lordofmysteries.knowledge.journal.wild.title", "Herb gathering");
        add("screen.lordofmysteries.knowledge.journal.wild", "Herbs grow in plains, meadows and swamps. Collecting a herb or its processed form records its habitat and uses in the herb guide.");
        add("screen.lordofmysteries.knowledge.journal.collected.title", "Herb collection");
        add("screen.lordofmysteries.knowledge.journal.collected", "The herb guide lists %s of %s plants, with their habitats, effects on contact and preparation methods.");
        add("screen.lordofmysteries.knowledge.journal.learned.title", "Recipe study");
        add("screen.lordofmysteries.knowledge.journal.learned", "The Recipes tab lists ingredients and their sources. The Alchemy tab covers equipment, ingredient order and the risks of drinking a potion.");
        add("screen.lordofmysteries.knowledge.herb.count", "Collected   %s / %s");
        add("screen.lordofmysteries.knowledge.herb.juice", "Brew %s with a plain water bottle in a brewing stand to extract the juice.");
        add("screen.lordofmysteries.knowledge.herb.craft", "One %s yields %s portions in a crafting grid.");
        add("screen.lordofmysteries.knowledge.herb.brewing.title", "Potion brewing");
        add("screen.lordofmysteries.knowledge.herb.brewing", "Fuel a brewing stand with blaze powder. Brew nether wart in a water bottle to make an awkward potion. Add the herb or its processed form for a potion with the same effect as the herb.");
        add("screen.lordofmysteries.knowledge.herb.growing.title", "Herb propagation");
        add("screen.lordofmysteries.knowledge.herb.growing", "Applying bone meal to the plant may produce more of the same herb on suitable ground nearby.");
        add("screen.lordofmysteries.knowledge.habitat.night_perfume_herb", "Found in dark forests and swamps.");
        add("screen.lordofmysteries.knowledge.habitat.gold_mint_herb", "Found in meadows, flower forests and sunflower plains.");
        add("screen.lordofmysteries.knowledge.habitat.poison_hemlock_herb", "Found in swamps, mangrove swamps and dark forests.");
        add("screen.lordofmysteries.knowledge.habitat.dragon_blood_herb", "Found in savannas, savanna plateaus and windswept savannas.");
        add("screen.lordofmysteries.knowledge.habitat.mandrake_herb", "Found in forests, dark forests and old growth birch forests.");
        add("screen.lordofmysteries.knowledge.habitat.black_edged_sunflower", "Found in plains, sunflower plains and flower forests.");
        add("screen.lordofmysteries.knowledge.habitat.golden_cloak_grass", "Found in meadows, cherry groves and flower forests.");
        add("screen.lordofmysteries.knowledge.touch.night_perfume_herb", "Touching it briefly grants Night Vision.");
        add("screen.lordofmysteries.knowledge.touch.gold_mint_herb", "Touching it briefly grants Luck.");
        add("screen.lordofmysteries.knowledge.touch.poison_hemlock_herb", "Contact briefly inflicts Poison.");
        add("screen.lordofmysteries.knowledge.touch.dragon_blood_herb", "Touching it briefly grants Fire Resistance.");
        add("screen.lordofmysteries.knowledge.touch.mandrake_herb", "Contact briefly inflicts Poison.");
        add("screen.lordofmysteries.knowledge.touch.black_edged_sunflower", "Contact briefly makes you glow.");
        add("screen.lordofmysteries.knowledge.touch.golden_cloak_grass", "Touching it briefly grants Absorption.");
        add("screen.lordofmysteries.knowledge.recipe.empty.title", "Recipe sources");
        add("screen.lordofmysteries.knowledge.recipe.empty", "Search ruined observatories and apothecaries on plains and meadows. Hold a formula and press [%s] to study its ingredients.");
        add("screen.lordofmysteries.knowledge.recipe.entry", "%s · %s");
        add("screen.lordofmysteries.knowledge.recipe.infusion", "A Beyonder must spend %s Spirituality to mix this potion.");
        add("screen.lordofmysteries.knowledge.recipe.missing", "Only the potion’s name survives. Its ingredients and preparation method are lost.");
        add("screen.lordofmysteries.knowledge.recipe.sources", "Ingredient sources");
        add("screen.lordofmysteries.knowledge.recipe.caution", "Sanity must exceed %s before consumption, except in Creative mode.");
        add("screen.lordofmysteries.knowledge.alchemy.empty.title", "Alchemy guide");
        add("screen.lordofmysteries.knowledge.alchemy.empty", "Learn a potion recipe or become a Beyonder to reveal the equipment and brewing instructions.");
        add("screen.lordofmysteries.knowledge.alchemy.tools.title", "Equipment");
        add("screen.lordofmysteries.knowledge.alchemy.tools", "The observatory and apothecary cottage each have an alchemy cauldron and a chest with a glass bottle. To craft an alchemy cauldron, surround a regular cauldron with eight blackstone blocks. Look for blackstone along underground lava lakes in the Overworld.");
        add("screen.lordofmysteries.knowledge.alchemy.order.title", "Ingredient order");
        add("screen.lordofmysteries.knowledge.alchemy.order", "Press [%s] on the cauldron to add one item. Add all auxiliary ingredients first, then the main ingredients. Order within each group is up to you. One pure characteristic of the same pathway and sequence can replace all main ingredients.");
        add("screen.lordofmysteries.knowledge.alchemy.check.title", "Checking ingredients");
        add("screen.lordofmysteries.knowledge.alchemy.check", "The cauldron holds 16 items. Aim at it to check the order and scroll through long lists. Before mixing, press [%s] with your main hand empty to take back the last item.");
        add("screen.lordofmysteries.knowledge.alchemy.finish.title", "Mixing and bottling");
        add("screen.lordofmysteries.knowledge.alchemy.finish", "Empty both hands and press [%1$s] + [%2$s] to mix. Anyone can mix Sequences 9–7 without Spirituality. Sequences %3$s–0 require a Beyonder to spend %4$s Spirituality. Use a glass bottle in your main hand to collect the potion.");
        add("screen.lordofmysteries.knowledge.alchemy.risk.title", "Brewing and consumption risks");
        add("screen.lordofmysteries.knowledge.alchemy.risk", "A failed brew consumes the auxiliary ingredients and can drain nearby players’ health and Sanity. Mortals should begin with a Sequence 9 potion. Low Sanity, switching pathways or skipping a sequence can lead to loss of control.");
        add("screen.lordofmysteries.knowledge.abilities.empty.title", "Mortal");
        add("screen.lordofmysteries.knowledge.abilities.empty", "Becoming a Beyonder reveals the current pathway, sequence, abilities and potion digestion progress.");
        add("screen.lordofmysteries.knowledge.abilities.advance", "Next in your pathway is Sequence %s, %s.");
        add("screen.lordofmysteries.knowledge.abilities.vision.title", "Spirit Vision");
        add("screen.lordofmysteries.knowledge.abilities.vision", "Press [%s] to toggle Spirit Vision. It highlights nearby creatures and drains Spirituality while active.");
        add("screen.lordofmysteries.knowledge.abilities.wheel", "Equip up to 4 skills in Wheel & HUD. Hold [%s] and point, then release to cast or select. Return to center to cancel. Press [%s] to cast the current skill.");
        add("screen.lordofmysteries.knowledge.abilities.divination", "Pair a Citrine Pendulum with a mineral to locate ore, a plant to locate a biome or a stone to locate a structure. Hold one item in each hand. Successful divinations aid potion digestion.");
        add("screen.lordofmysteries.knowledge.abilities.paper_knife", "Spend one sheet of paper and 10 base Spirituality to throw a blade up to 30 blocks for 5 damage. Movement and jumps do not affect aim.");
        add("screen.lordofmysteries.knowledge.abilities.knowledge.title", "Recipe divination");
        add("screen.lordofmysteries.knowledge.abilities.knowledge", "Hold a Knowledge Vessel in one hand and a main ingredient in the other. A successful divination turns the vessel into the corresponding recipe. Divining a higher sequence costs more Spirituality and Sanity.");
        add("screen.lordofmysteries.knowledge.journal.apprentice.title", "Cleric ranks and recipes");
        add("screen.lordofmysteries.knowledge.journal.apprentice", "Clerics collect manuscripts from many pathways. Novices may offer Sequence 9, apprentices Sequence 8 and journeymen Sequence 7. A new offer may belong to a different pathway.");
        add("screen.lordofmysteries.knowledge.recipe.mortal", "Mortals have only a %s chance of success with this potion. Failure causes loss of control. Begin with Sequence 9.");

        // ==================== Minecraft 结构名称翻译 ====================
        add("structure.minecraft.pillager_outpost", "Pillager Outpost");
        add("structure.minecraft.mineshaft", "Mineshaft");
        add("structure.minecraft.mineshaft_mesa", "Mesa Mineshaft");
        add("structure.minecraft.woodland_mansion", "Woodland Mansion");
        add("structure.minecraft.mansion", "Woodland Mansion");
        add("structure.minecraft.jungle_pyramid", "Jungle Pyramid");
        add("structure.minecraft.desert_pyramid", "Desert Pyramid");
        add("structure.minecraft.igloo", "Igloo");
        add("structure.minecraft.shipwreck", "Shipwreck");
        add("structure.minecraft.shipwreck_beached", "Beached Shipwreck");
        add("structure.minecraft.swamp_hut", "Swamp Hut");
        add("structure.minecraft.stronghold", "Stronghold");
        add("structure.minecraft.monument", "Ocean Monument");
        add("structure.minecraft.ocean_ruin_cold", "Cold Ocean Ruin");
        add("structure.minecraft.ocean_ruin_warm", "Warm Ocean Ruin");
        add("structure.minecraft.nether_fortress", "Nether Fortress");
        add("structure.minecraft.fortress", "Nether Fortress");
        add("structure.minecraft.end_city", "End City");
        add("structure.minecraft.buried_treasure", "Buried Treasure");
        add("structure.minecraft.village_plains", "Plains Village");
        add("structure.minecraft.village_desert", "Desert Village");
        add("structure.minecraft.village_savanna", "Savanna Village");
        add("structure.minecraft.village_snowy", "Snowy Village");
        add("structure.minecraft.village_taiga", "Taiga Village");
        add("structure.minecraft.ruined_portal", "Ruined Portal");
        add("structure.minecraft.ruined_portal_desert", "Desert Ruined Portal");
        add("structure.minecraft.ruined_portal_jungle", "Jungle Ruined Portal");
        add("structure.minecraft.ruined_portal_mountain", "Mountain Ruined Portal");
        add("structure.minecraft.ruined_portal_nether", "Nether Ruined Portal");
        add("structure.minecraft.ruined_portal_ocean", "Ocean Ruined Portal");
        add("structure.minecraft.ruined_portal_swamp", "Swamp Ruined Portal");
        add("structure.minecraft.bastion_remnant", "Bastion Remnant");
        add("structure.minecraft.nether_fossil", "Nether Fossil");
        add("structure.minecraft.ancient_city", "Ancient City");
        add("structure.minecraft.trail_ruins", "Trail Ruins");
        add("structure.minecraft.trial_chambers", "Trial Chambers");

        // ==================== Tooltip ====================
        add("tooltip.lordofmysteries.main_material.title", "Fantastic Magic Main Material");
        add("tooltip.lordofmysteries.main_material.usage", "This is the core material used to formulate the potion of the %s pathway, sequence %d.");
        add("tooltip.lordofmysteries.recipe.title", "--- Potion Recipe ---");
        add("tooltip.lordofmysteries.recipe.pathway", "Pathway: %s");
        add("tooltip.lordofmysteries.recipe.sequence", "Sequence %d: %s");
        add("tooltip.lordofmysteries.recipe.main_materials_title", "Main Materials:");
        add("tooltip.lordofmysteries.recipe.aux_materials_title", "Auxiliary Materials:");
        add("tooltip.lordofmysteries.recipe.acquisition_title", "Acquisition:");
        add("tooltip.lordofmysteries.characteristic.failed_brew_title", "--- Failed Brew: Material Precipitation ---");
        add("tooltip.lordofmysteries.characteristic.failed_brew_material", "Main Material: %s (Seq %d)");
        add("tooltip.lordofmysteries.characteristic.info", "Pathway: %s · Sequence %d");
        add("tooltip.lordofmysteries.characteristic.law", "§5\"The Law of Beyonder Characteristics Indestructibility\"");
        add("tooltip.lordofmysteries.characteristic.aggregated_title", "--- Aggregated Characteristics ---");
        add("tooltip.lordofmysteries.characteristic.aggregated_warning", "§cSwallowing this directly causes immediate loss of control! Separate the characteristics at a Ritual Altar first.");
        add("tooltip.lordofmysteries.potion.title", "--- Beyonder Potion ---");
        add("tooltip.lordofmysteries.potion.pathway", "Pathway: %s");
        add("tooltip.lordofmysteries.potion.sequence", "Sequence: %d");
        add("tooltip.lordofmysteries.potion.empty_warning", "§cEmpty — no pathway data!");

        // ==================== 获取方式描述 ====================
        add("acquisition.lordofmysteries.potion_recipe.fool_9", "Look for Lava Octopuses in Blackstone Lava Lakes in the Overworld (Y=-52 to -12). They are more common in Nether lava lakes. They may drop blood that floats on lava without burning. Mine amethyst clusters without Silk Touch for a chance at Star Crystals. Heat a water bottle in a furnace or smoker for Pure Water.");
        add("acquisition.lordofmysteries.potion_recipe.fool_8", "Adult goats may drop a horn crystal. On the day of a full moon, breaking a rose bush without Silk Touch may yield a Complete Human-Face Rose. Heating a water bottle in a furnace or smoker produces Pure Water.");

        // ==================== 非凡者系统消息 ====================
        add("message.lordofmysteries.absorption.start", "§d[Characteristics] §fYou try to forcefully absorb a mass of freshly raw characteristics...");
        add("message.lordofmysteries.sanity.collapse.irreversible", "§4[Sanity Collapse] §cThe remnant sanity failed to stand against the madness. Your loss of control has become irreversible...");
        add("message.lordofmysteries.sanity.collapse.immediate", "§4[Sanity Collapse] §cAlthough the potion was successfully integrated, your mental defense line completely shattered! You lost control due to zero sanity!");
        add("message.lordofmysteries.sanity.collapse.aggregated", "§4[Contamination] §cYou lost control after swallowing an aggregated characteristic!");
        add("message.lordofmysteries.sanity.insufficient", "§c[Sanity Exhausted] §4Your mind can no longer endure another divine impact — sanity would reach zero!");
        add("message.lordofmysteries.rejection.mortal", "§c[Divine Rejection] §4A mortal flesh attempts to steal a high-order position without a proper ritual for %s!");
        add("message.lordofmysteries.rejection.beyonder", "§c[Divine Imbalance] §4You did not perform the proper ritual for Sequence %d! The divinity tore your flesh apart instantly!");
        add("itemGroup.uniqueness_tab", "Uniqueness");
        add("message.lordofmysteries.cross_pathway.success", "§6[Pathway Change] §fYou advanced to the %s pathway, Sequence %s. You retain your earlier abilities.");
        add("message.lordofmysteries.ability.restored", "§6[Ability Restored] §fYou have fully mastered the abilities of the %s.");
        add("screen.lordofmysteries.knowledge.abilities.profile", "Ability Sources");
        add("screen.lordofmysteries.knowledge.abilities.restore", "Inherited abilities operate at %1$s strength until you take their own potion. The chance of restoring full strength is %2$s. Skill descriptions show base values at full strength.");
        add("screen.lordofmysteries.knowledge.abilities.cross_pathway", "With sufficient Sanity and the required ritual, your chance of advancing one Sequence by potion equals your digestion percentage. Full digestion guarantees success in your pathway. Neighboring pathways retain 80% of that chance and other pathways retain 50%.");
        add("screen.lordofmysteries.knowledge.herb.regrowth.title", "Flowering and Propagation");
        add("screen.lordofmysteries.knowledge.herb.regrowth", "Bone meal makes a sheared shadow poison flower bloom again. Apply it to a flowering plant to grow new plants on suitable ground nearby.");
        add("message.lordofmysteries.upgrade.success", "§6[Divine Resonance] §fYou successfully advanced to Sequence %d!");
        add("message.lordofmysteries.contamination.loss_of_control", "§c[Incomprehensible Contamination] §4You have lost control!");
        add("message.lordofmysteries.madness.whisper", "§5You hear incomprehensible murmurs... Consciousness fading away...");
        add("message.lordofmysteries.madness.failed", "§4Your sanity completely collapsed. You became a victim of loss of control.");
        add("message.lordofmysteries.potion.consumed", "§d[Divine Resonance] §fThe %s Pathway · Sequence %d potion surges within you. From now on, you walk the path of the Beyonder!");
        add("message.lordofmysteries.characteristic.dropped", "§e[Characteristic Precipitated] §fYour Beyonder characteristics have precipitated into an aggregated mass...");
        add("message.lordofmysteries.characteristic.transferred", "§e[Beyonder Characteristics] §fThe Aberration now carries your characteristics. Defeat it to recover them.");
        add("message.lordofmysteries.characteristic.stack", "§6[Resonance] §fYou successfully integrated an additional Sequence %d characteristic. Your abilities are enhanced!");
        add("entity.lordofmysteries.lava_octopus", "Lava Octopus");
        add("entity.lordofmysteries.lost_control", "Aberration");
        add("entity.lordofmysteries.lost_control.named", "§4Aberrant %s");
        add("entity.lordofmysteries.madness_zombie", "§4Lost Control: %s");
        add("message.lordofmysteries.ritual.checking", "§d[Ritual Checking] §fYou are attempting to contain the divinity of %s Pathway · Sequence %d. The law is verifying the surrounding environment...");
        add("message.lordofmysteries.ritual.failed.bizarro_sorcerer", "§c[Ritual Failed] §4The number of 'spectators' (living entities) around you is only %d/15! Failed to weave a grand drama capable of deceiving the laws, ritual unestablished!");

        // ==================== 灵视系统消息 ====================
        add("message.lordofmysteries.vision.mortal_blocked", "§cA mortal body cannot touch the spirit world. You failed to activate Spirit Vision.");
        add("message.lordofmysteries.vision.no_spirituality", "§cSpirituality depleted, unable to activate Spirit Vision.");
        add("message.lordofmysteries.vision.activated", "§5[Mystical Revelation] §7The spirit light spreads in your eyes. You have activated Spirit Vision...");
        add("message.lordofmysteries.vision.deactivated", "§7The spirit light fades away. You have deactivated Spirit Vision.");
        add("message.lordofmysteries.vision.spirituality_exhausted", "§cSpirituality exhausted! Spirit Vision forcibly closed, you feel dizzy and disoriented...");

        // ==================== 占卜系统消息 ====================
        add("message.lordofmysteries.divination.not_seer", "§cOnly a Beyonder of the Fool pathway can perform %s divination.");
        add("message.lordofmysteries.divination.no_spirituality", "§cNot enough spirituality to perform divination (requires %s points).");
        add("message.lordofmysteries.divination.no_response", "§7The pendulum is unresponsive... No target %s found within %s blocks.");
        add("message.lordofmysteries.divination.success", "§6[Divination Revelation] §7The pendulum points towards %s, %s blocks away.");
        add("message.lordofmysteries.divination.failed", "§cDivination failed");
        add("message.lordofmysteries.divination.need_pendulum", "§cDivination requires holding a Citrine Pendulum.");
        add("message.lordofmysteries.divination.need_mineral", "§cHold a Citrine Pendulum. Leave the other hand empty to read omens or hold a mineral, plant or stone to search.");

        // ==================== 化纸为刀系统消息 ====================
        add("message.lordofmysteries.paper_knife.not_clown", "§cOnly a Clown (Fool pathway, Sequence 8 or higher) can use Paper Knife.");
        add("message.lordofmysteries.paper_knife.no_spirituality", "§cNot enough spirituality to use Paper Knife (requires %s points).");
        add("message.lordofmysteries.paper_knife.no_paper", "§cYou need paper in your inventory to use Paper Knife.");

        add("message.lordofmysteries.knowledge_divination.no_combination", "§cKnowledge divination requires a Knowledge Vessel in one hand and a potion main material in the other.");
        add("message.lordofmysteries.knowledge_divination.no_recipe", "§cUnable to decipher a potion recipe from this main material.");
        add("message.lordofmysteries.knowledge_divination.success", "§6[Knowledge Divination] §aThe Knowledge Vessel transformed into the %s Sequence %s potion recipe! Cost: §b%s§a spirituality, §c%s§a sanity.");

        // ==================== 同序列堆叠详情 ====================
        add("message.lordofmysteries.stack.detail", "§e📚 Same-Sequence Stack ×%s | Spirituality Cap %s | Cost %s | Sanity Cap %s");

        // ==================== HUD 动态文本 ====================
        add("hud.lordofmysteries.vision.active_title", "👁 Spirit Vision Active");
        add("hud.lordofmysteries.vision.running", "§b⚡ Spirit Vision Running");
        add("hud.lordofmysteries.selected_skill", "Selected: %s");

        // ==================== 配置界面 ====================
        add("lordofmysteries.configuration.title", "Lord of Mysteries Configs");
        add("lordofmysteries.configuration.section.lordofmysteries.common.toml", "Lord of Mysteries Configs");
        add("lordofmysteries.configuration.section.lordofmysteries.common.toml.title", "Lord of Mysteries Configs");
        add("lordofmysteries.configuration.items", "Item List");
        add("lordofmysteries.configuration.logDirtBlock", "Log Dirt Block");
        add("lordofmysteries.configuration.magicNumberIntroduction", "Magic Number Text");
        add("lordofmysteries.configuration.magicNumber", "Magic Number");
    }

    /**
     * 将 snake_case 英文名转换为首字母大写的显示名称
     * 如 "bizarro_sorcerer" → "Bizarro Sorcerer"
     */
    private static String toDisplayName(String snakeCase) {
        StringBuilder sb = new StringBuilder();
        for (String word : snakeCase.split("_")) {
            if (!word.isEmpty()) {
                if (sb.length() > 0) sb.append(' ');
                sb.append(Character.toUpperCase(word.charAt(0)));
                if (word.length() > 1) sb.append(word.substring(1));
            }
        }
        return sb.toString();
    }
}
