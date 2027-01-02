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
 * 中文语言文件数据提供者
 * 负责生成完整的 zh_cn.json 语言文件，涵盖所有模组内容的简体中文翻译
 * <p>
 * 包括：物品/方块名称、途径/序列名称、HUD 文本、UI 界面、
 * 炼药锅消息、非凡者系统消息、结构名称、按键绑定等
 */
public class ModZhCnLangProvider extends LanguageProvider {

    /** 途径 ID → 中文显示名称映射 */
    private static final Map<String, String> PATHWAY_ZH = Map.ofEntries(
            Map.entry("fool", "愚者"),
            Map.entry("error", "错误"),
            Map.entry("door", "门"),
            Map.entry("visionary", "空想家"),
            Map.entry("hanged_man", "倒吊人"),
            Map.entry("tyrant", "暴君"),
            Map.entry("sun", "太阳"),
            Map.entry("white_tower", "白塔"),
            Map.entry("hermit", "隐者"),
            Map.entry("paragon", "完美者"),
            Map.entry("darkness", "黑暗"),
            Map.entry("death", "死神"),
            Map.entry("twilight_giant", "黄昏巨人"),
            Map.entry("red_priest", "红祭司"),
            Map.entry("demoness", "魔女"),
            Map.entry("abyss", "深渊"),
            Map.entry("chained", "被缚者"),
            Map.entry("moon", "月亮"),
            Map.entry("mother", "母亲"),
            Map.entry("justiciar", "审判者"),
            Map.entry("black_emperor", "黑皇帝"),
            Map.entry("wheel_of_fortune", "命运之轮")
    );

    /**
     * 构造中文语言文件提供者
     *
     * @param output 数据包输出目录
     */
    public ModZhCnLangProvider(PackOutput output) {
        super(output, LordofMysteries.MODID, "zh_cn");
    }

    /**
     * 注册所有中文翻译条目
     */
    @Override
    protected void addTranslations() {
        add("screen.lordofmysteries.knowledge.tab.records", "调查记录");
        add("screen.lordofmysteries.knowledge.records.pins", "待采材料");
        add("screen.lordofmysteries.knowledge.records.maps", "勘测地点");
        add("screen.lordofmysteries.knowledge.records.history", "保留最近 %s 处主世界勘测地点。资源可能已被采走。");
        add("screen.lordofmysteries.knowledge.records.count", "待采材料（%1$s / %2$s）");
        add("screen.lordofmysteries.knowledge.records.empty", "研读魔药配方后，在左侧选择配方，点击材料即可标记。取得的材料勘测图收录在「勘测地点」。");
        add("screen.lordofmysteries.knowledge.records.remove", "点击材料取消标记。若有相关勘测记录，列出最近记录的一处地点。");
        add("screen.lordofmysteries.knowledge.records.toggle", "点击材料可添加或取消标记。标记的材料汇总在「待采材料」。");
        add("screen.lordofmysteries.knowledge.records.full", "标记已满，请先取消一项。");
        add("screen.lordofmysteries.knowledge.records.manage", "标记所需材料  ›");
        add("screen.lordofmysteries.knowledge.records.stock", "随身携带 %s 份");
        add("screen.lordofmysteries.knowledge.records.pinned", "[已标记] %s");
        add("screen.lordofmysteries.knowledge.records.unpinned", "[未标记] %s");
        add("merchant.lordofmysteries.supply.nearby", "附近的%1$s可提供药材。位置（%2$s，%3$s，%4$s），主手留空或持纸潜行交谈。");
        add("merchant.lordofmysteries.supply.wandering", "附近的%1$s可提供药材。位置（%2$s，%3$s，%4$s），主手留空潜行交谈。夜间商人可能隐身。");
        add("screen.lordofmysteries.knowledge.journal.outreach.title", "野外补给");
        add("screen.lordofmysteries.knowledge.journal.outreach", "若附近没有药材商，凡人在主世界地表停留几分钟后，有机会遇到流浪商人。主手留空，按住[%1$s]对其按[%2$s]。海带、圆石或原木可换绿宝石，用于购买纸张、配方和药材。");
        add("camp.lordofmysteries.merchant", "商队行商");
        add("camp.lordofmysteries.herbalist", "随队药师");
        add("screen.lordofmysteries.knowledge.journal.camp.title", "商队营地");
        add("screen.lordofmysteries.knowledge.journal.camp", "循炊烟寻找两顶帐篷。药圃优先种植附近的草药。营地备有制图台和炼药锅。持纸按住[%1$s]对行商或药师按[%2$s]，可采购、代工或取货。");
        add("screen.lordofmysteries.knowledge.journal.fieldwork.title", "材料勘测");
        add("screen.lordofmysteries.knowledge.journal.fieldwork", "主手持纸，按住[%1$s]对制图台按[%2$s]。在野外也可手持空地图，对空气使用同样的按键。选取草药、紫晶洞或黑石熔岩湖，在周围各 8 个区块内勘测已生成的地形，核实产地后才消耗一份材料。");
        add("survey.lordofmysteries.geode", "紫晶洞勘探图");
        add("survey.lordofmysteries.geothermal", "地热洞窟勘探图");
        add("survey.lordofmysteries.herb", "%s采集图");
        add("survey.lordofmysteries.mark", "红叉标记  %s");
        add("survey.lordofmysteries.target", "矿体或湖面  %s");
        add("survey.lordofmysteries.herb.note", "制图时此处有活株，采收后分布可能改变。");
        add("survey.lordofmysteries.geode.note", "红叉为地下落脚点，可能需要开凿。请保留紫水晶母岩。");
        add("survey.lordofmysteries.geothermal.note", "红叉为湖边地下通道，沿洞穴下行，切勿垂直挖掘。");
        add("survey.lordofmysteries.search", "正在勘测附近地形，请保持手中物品不变。");
        add("survey.lordofmysteries.found", "已绘制材料地图，红叉位于 %s。");
        add("survey.lordofmysteries.miss", "附近未发现可确认的产地，未消耗物品。请前往其他区域再试。");
        add("survey.lordofmysteries.menu", "勘测制图 · 选择目标");
        add("screen.lordofmysteries.knowledge.recipe.seer_ruins", "观测站藏有星水晶和拉瓦章鱼血液。药师小屋备有纯水、夜香草汁液和毒堇汁。各处药圃种植的草药不同，留意金薄荷与龙血草。两地都能调制和装瓶。");
        add("screen.lordofmysteries.knowledge.recipe.seer_ruins.title", "观测站与药圃");
        add("screen.lordofmysteries.knowledge.journal.survey", "沉船的地图箱、村庄制图师的箱子、废弃传送门和掠夺者前哨站有时藏有勘测图。两座遗迹也各留了一张。红叉标出目标，空图表示附近未找到对应遗迹。");
        add("screen.lordofmysteries.knowledge.journal.survey.title", "遗留的勘测图");
        add("screen.lordofmysteries.knowledge.journal.cottage", "砖烟囱下是破损的尖顶木屋。篱笆内仍有草药，屋内留有汁液、纯水、刺客配方和炼药锅。");
        add("screen.lordofmysteries.knowledge.journal.cottage.title", "废弃药师小屋");
        add("screen.lordofmysteries.knowledge.journal.observatory", "石塔的外墙已坍塌，塔顶铜环间仍悬着发亮的紫晶。底层书架旁的箱子里保存着占卜家的配方和主材。");
        add("screen.lordofmysteries.knowledge.journal.observatory.title", "废弃观测站");
        add("tooltip.lordofmysteries.potion.advancement", "凡人直接服用的成功率仅为 %s，失败将失控。");
        add("map.lordofmysteries.apothecary_ruin", "废弃药师小屋勘测图");
        add("map.lordofmysteries.abandoned_observatory", "废弃观测站勘测图");
        add("message.lordofmysteries.cauldron.finished_potion", "成品魔药无法作为材料投入炼药锅。");
        add("message.lordofmysteries.absorption.full", "吸收后将超过 %s 份非凡特性的上限，物品已保留。");
        add("merchant.lordofmysteries.supply.title", "药材采购");
        add("merchant.lordofmysteries.supply.borrow", "持玻璃瓶潜行与牧师或流浪商人交谈，可借用炼药锅。");
        add("merchant.lordofmysteries.supply.receipt", "采购单 · %s");
        add("merchant.lordofmysteries.supply.price", "共 %1$s 颗绿宝石，定金 %2$s 颗，尾款 %3$s 颗。");
        add("merchant.lordofmysteries.supply.delivery", "约一个游戏日后，持纸向任一牧师或流浪商人结清尾款。");
        add("merchant.lordofmysteries.supply.refund", "持纸可退还定金。每人限一单，遗失凭条不影响取货。");
        add("merchant.lordofmysteries.supply.placed", "已委托采购%1$s。约一个游戏日后可取货。");
        add("merchant.lordofmysteries.supply.waiting", "%1$s尚未到货，约需 %2$s 分钟。可用一张纸退还定金。");
        add("merchant.lordofmysteries.supply.ready", "%1$s已到货，需付尾款 %2$s 颗绿宝石。也可用一张纸退还定金。");
        add("merchant.lordofmysteries.supply.paid", "已付清尾款，领取%1$s。");
        add("merchant.lordofmysteries.supply.cancelled", "采购已取消，定金已退还。");
        add("message.lordofmysteries.cauldron.unrecoverable", "这批材料无法安全分离，或所含成分超过 256 份。锅中材料已保留。");
        add("message.lordofmysteries.cauldron.separate_first", "请先在仪式祭坛上分离成分。");
        add("message.lordofmysteries.cauldron.borrowed", "借来的炼药锅已放在附近。空锅会自动收回。");
        add("message.lordofmysteries.cauldron.nearby", "附近已有公用炼药锅，请循光查看。");
        add("message.lordofmysteries.cauldron.no_space", "附近没有合适的空地，请在平坦开阔处借锅。");
        add("screen.lordofmysteries.cauldron.scroll", "滚轮翻看  %1$s–%2$s");
        add("screen.lordofmysteries.knowledge.journal.supply.title", "行商与药材");
        add("screen.lordofmysteries.knowledge.journal.supply", "主手持纸，按住 [%1$s] 对牧师或流浪商人使用 [%2$s]，可查阅药材与配方。小麦、甜菜、橡木原木可换绿宝石。");
        add("screen.lordofmysteries.knowledge.alchemy.borrow.title", "借用炼药锅");
        add("screen.lordofmysteries.knowledge.alchemy.borrow", "主手持玻璃瓶，按住 [%1$s] 对牧师或流浪商人使用 [%2$s]。光点会标出公用炼药锅。玻璃瓶留作取药，空锅会自动收回。");
        add("screen.lordofmysteries.knowledge.recipe.supply.title", "药材与代工");
        add("screen.lordofmysteries.knowledge.recipe.supply", "主手持纸，按住 [%1$s] 对牧师或流浪商人使用 [%2$s]。可购买纯水、辅材和主材，也可带草药与水瓶换取汁液，或用毛茛与玻璃瓶换油。");
        add("screen.lordofmysteries.knowledge.recipe.procurement.title", "委托采购");
        add("screen.lordofmysteries.knowledge.recipe.procurement", "学会配方后，可用一张纸和 4 颗绿宝石预订一件主材。约一个游戏日后，持纸找任一牧师或流浪商人付尾款取货。每人限一单，可交纸退订。");
        add("screen.lordofmysteries.knowledge.recipe.supply.seer.title", "占卜家主材");
        add("screen.lordofmysteries.knowledge.recipe.supply.seer", "星水晶现货 16 颗绿宝石，预订共 12 颗。拉瓦章鱼血液现货 20 颗，预订共 16 颗。两者都可在主世界购得。");
        add("screen.lordofmysteries.knowledge.recipe.supply.assassin.title", "刺客主材");
        add("screen.lordofmysteries.knowledge.recipe.supply.assassin", "阴影毒花的根须现货 12 颗绿宝石，预订共 9 颗。蛇身怪鸟的黑羽现货 16 颗，预订共 12 颗。");
        // ==================== 聚合非凡特性 ====================
        add(ModItems.AGGREGATED_CHARACTERISTIC.get(), "聚合的非凡特性");

        // ==================== 途径名称 + 序列名称 + 非凡特性 + 魔药（通过数据驱动批量生成）====================
        for (Map.Entry<String, PathwayDef> pwEntry : ModItems.getPathwayData().entrySet()) {
            PathwayDef def = pwEntry.getValue();
            String pathwayId = def.pathwayId();
            String[] zhNames = def.zhNames();

            // 途径显示名称
            String pathwayDisplay = PATHWAY_ZH.getOrDefault(pathwayId, zhNames[0]);
            add("pathway.lordofmysteries." + pathwayId, pathwayDisplay);
            add(ModItems.getUniqueness(pathwayId), zhNames[9] + "唯一性");

            for (int seq = 9; seq >= 0; seq--) {
                int idx = 9 - seq;
                String zh = zhNames[idx];

                // 序列显示名称
                add("sequence.lordofmysteries." + pathwayId + "." + seq, zh);

                // 非凡特性
                Item characteristic = ModItems.getPureCharacteristic(pathwayId, seq);
                if (characteristic != null) {
                    add(characteristic, zh + "非凡特性");
                }
                // 魔药
                Item potion = ModItems.getPurePotion(pathwayId, seq);
                if (potion != null) {
                    add(potion, zh + "魔药");
                }
            }
        }

        // 额外途径（未在 PathwayDef 中注册的）
        add("pathway.lordofmysteries.none", "凡人");
        add("pathway.lordofmysteries.morgany", "欲望母树");

        // ==================== 魔药配方物品 ====================
        add(ModBlocks.BUTTERCUP.get(), "毛茛");
        add(ModBlocks.SHADOW_POISON_FLOWER.get(), "阴影毒花");
        add(ModBlocks.FOREST_WEB.get(), "林下蛛网");
        add(ModBlocks.SERPENT_BIRD_NEST.get(), "蛇身怪鸟巢");
        add(ModItems.SPIDER_BOX.get(), "捕虫盒");
        add(ModItems.SERPENT_BIRD_SPAWN_EGG.get(), "蛇身怪鸟刷怪蛋");
        add("entity.lordofmysteries.serpent_bird", "蛇身怪鸟");
        add("message.lordofmysteries.forage.guarded", "怪鸟正在守巢。潜行并空手取羽。");
        add("message.lordofmysteries.forage.empty", "这里已被采过，过段时间再来。");
        add("message.lordofmysteries.assassin.acting_strike", "§6背袭成功！消化 +%s（%s/%s）");
        add("message.lordofmysteries.assassin.acting_feather", "§6悄然取羽。消化 +%s（%s/%s）");
        add("screen.lordofmysteries.knowledge.hint.bird", "手记更新 · 盘旋的黑影");
        add("screen.lordofmysteries.knowledge.hint.nest", "手记更新 · 巢里的残页");
        add("screen.lordofmysteries.knowledge.journal.cliff.rumor.title", "牧羊人的怪谈");
        add("screen.lordofmysteries.knowledge.journal.cliff.rumor", "牧羊人说，草甸尽头的断崖上有条长着黑翅膀的蛇。渔夫也在石岸见过它。下回路过，记得抬头看看。");
        add("screen.lordofmysteries.knowledge.journal.cliff.bird.title", "总在同一处盘旋");
        add("screen.lordofmysteries.knowledge.journal.cliff.bird", "黑影原来是只拖着蛇尾的怪鸟。它飞不远，总回到同一块岩台歇脚。等它收起翅膀，去看看它身下那圈枯枝。");
        add("screen.lordofmysteries.knowledge.journal.cliff.nest.title", "藏在枯枝间的字迹");
        add("screen.lordofmysteries.knowledge.journal.cliff.nest", "巢底垫着一张残页，纸脆得揭不下来。拿一张纸，对着鸟巢按 [%s] 抄下字迹。再拿起抄本，朝空中使用，就能读出上面的秘密。");
        add("screen.lordofmysteries.knowledge.journal.cliff.read.title", "黑羽的用途");
        add("screen.lordofmysteries.knowledge.journal.cliff.read", "刺客配方上画的黑羽，和崖边怪鸟落下的一模一样。翻到「魔药配方」查找材料和制法。取羽时放轻脚步，留好鸟巢。");
        add("screen.lordofmysteries.knowledge.journal.cliff.assassin.title", "重返断崖");
        add("screen.lordofmysteries.knowledge.journal.cliff.assassin", "如今，连岩缝里的细枝都看得清了。翻到「非凡能力」熟悉刺客的本领。再去崖边时，能悄悄从怪鸟眼皮底下取走一根黑羽吗？");
        add("screen.lordofmysteries.knowledge.brewing.buttercup", "在酿造台给粗制的药水加入毛茛或毛茛精油，可以酿出迅捷药水。");
        add("screen.lordofmysteries.knowledge.brewing.shadow_poison_flower", "在酿造台给粗制的药水加入阴影毒花或花瓣，可以酿出剧毒药水。");
        add("tooltip.lordofmysteries.recipe.read_cliff_notes", "手持研读后，可在知识之书中查阅用量与出处。");
        add("screen.lordofmysteries.knowledge.abilities.assassin_acting.title", "刺客的扮演");
        add("screen.lordofmysteries.knowledge.abilities.assassin_acting", "用全力一击从背后打伤未警觉的怪物，消化 +2，普通动物 +1。两分钟内同一目标只计一次。潜行从有怪鸟看守的巢中取羽，消化 +3。");
        add("screen.lordofmysteries.knowledge.habitat.buttercup", "在平原、草甸、繁花森林和樱花树林的向阳处寻找黄花。");
        add("screen.lordofmysteries.knowledge.touch.buttercup", "触碰会短暂提高移动速度。");
        add("screen.lordofmysteries.knowledge.processing.buttercup", "将一株毛茛与一个玻璃瓶合成一份精油（10 滴）。");
        add("screen.lordofmysteries.knowledge.habitat.shadow_poison_flower", "常藏在森林、针叶林、沼泽和丛林的树荫下。");
        add("screen.lordofmysteries.knowledge.touch.shadow_poison_flower", "触碰盛开的花会短暂中毒。潜行靠近可避开毒素。");
        add("screen.lordofmysteries.knowledge.processing.shadow_poison_flower", "用剪刀取花瓣，留下的根会再开花。用锄头挖取根须，未剪的花瓣也会一起掉落。");
        add(ModItems.POTION_RECIPE.get(), "魔药配方");

        // ==================== 魔药主材与特殊物品 ====================
        add(ModItems.LAVA_OCTOPUS_BLOOD.get(), "拉瓦章鱼血液");
        add(ModItems.STAR_CRYSTAL.get(), "星水晶");
        add(ModItems.ADULT_HORNACIS_GRAY_GOAT_UNICORN_CRYSTAL.get(), "成年霍纳奇斯灰山羊独角结晶");
        add(ModItems.COMPLETE_HUMAN_FACE_ROSE.get(), "完整的人脸玫瑰");
        add(ModItems.PURE_WATER.get(), "纯水");
        add(ModItems.RITUAL_DAGGER.get(), "仪式匕首");
        add(ModItems.MYSTIC_DUST.get(), "神秘粉尘");
        add(ModItems.KNOWLEDGE_VESSEL.get(), "知识载体");
        add(ModItems.CITRINE_SHARD.get(), "黄水晶碎片");
        add(ModItems.CITRINE_PENDULUM.get(), "黄水晶灵摆");
        add(ModItems.LAVA_OCTOPUS_SPAWN_EGG.get(), "拉瓦章鱼生物蛋");
        add("item.lordofmysteries.pure_water.pure_water.effect.empty", "纯水");
        add("tooltip.lordofmysteries.pure_water.desc", "炼药的基础溶剂，纯净无杂质。");

        // 原版药水容器及药箭
        add("item.minecraft.lingering_potion.effect.lordofmysteries.absorption", "滞留型伤害吸收药水");
        add("item.minecraft.lingering_potion.effect.lordofmysteries.glowing", "滞留型发光药水");
        add("item.minecraft.potion.effect.lordofmysteries.absorption", "伤害吸收药水");
        add("item.minecraft.potion.effect.lordofmysteries.glowing", "发光药水");
        add("item.minecraft.splash_potion.effect.lordofmysteries.absorption", "喷溅型伤害吸收药水");
        add("item.minecraft.splash_potion.effect.lordofmysteries.glowing", "喷溅型发光药水");
        add("item.minecraft.tipped_arrow.effect.lordofmysteries.absorption", "伤害吸收之箭");
        add("item.minecraft.tipped_arrow.effect.lordofmysteries.glowing", "发光之箭");

        // ==================== 魔药辅助材料 ====================
        add(ModItems.NIGHT_PERFUME_JUICE.get(), "夜香草汁液");
        add(ModItems.GOLD_MINT_LEAF.get(), "金薄荷叶");
        add(ModItems.POISON_HEMLOCK_JUICE.get(), "毒堇汁");
        add(ModItems.DRAGON_BLOOD_POWDER.get(), "龙血草粉末");
        add(ModItems.MANDRAKE_JUICE.get(), "曼陀罗汁液");
        add(ModItems.BLACK_EDGED_SUNFLOWER_POWDER.get(), "黑边太阳花粉末");
        add(ModItems.GOLDEN_CLOAK_GRASS_POWDER.get(), "金斗篷草粉末");

        // ==================== 方块 ====================
        add(ModBlocks.EXAMPLE_BLOCK.get(), "示例方块");
        add(ModBlocks.NIGHT_PERFUME_HERB.get(), "夜香草");
        add(ModBlocks.GOLD_MINT_HERB.get(), "金薄荷");
        add(ModBlocks.POISON_HEMLOCK_HERB.get(), "毒堇");
        add(ModBlocks.DRAGON_BLOOD_HERB.get(), "龙血草");
        add(ModBlocks.MANDRAKE_HERB.get(), "曼陀罗");
        add(ModBlocks.BLACK_EDGED_SUNFLOWER.get(), "黑边太阳花");
        add(ModBlocks.GOLDEN_CLOAK_GRASS.get(), "金斗篷草");
        add(ModBlocks.ALCHEMY_CAULDRON.get(), "炼药锅");
        add(ModBlocks.RITUAL_ALTAR.get(), "仪式祭坛");
        add(ModBlocks.CITRINE_CLUSTER.get(), "黄水晶簇");

        // ==================== 创造模式标签页 ====================
        add("itemGroup.characteristic_tab", "非凡特性");
        add("itemGroup.potion_tab", "魔药");
        add("itemGroup.mod_block_tab", "模组方块");
        add("itemGroup.potion_main_material_tab", "魔药主材");
        add("itemGroup.potion_auxiliary_materials_tab", "魔药辅材");
        add("itemGroup.natural_item_tab", "自然物品");
        add("itemGroup.recipe_tab", "魔药配方");
        add("itemGroup.mod_item_tab", "模组物品");
        add("itemGroup.spawn_egg_tab", "模组生物蛋");

        // ==================== 炼药锅交互消息 ====================
        add("message.lordofmysteries.cauldron.item_added", "§a[炼药锅] §f材料已放入。");
        add("message.lordofmysteries.cauldron.item_removed", "§e[炼药锅] §f材料已取出。");
        add("message.lordofmysteries.cauldron.brew.success", "§6[炼药锅] §a炼制成功！魔药正在成形...");
        add("message.lordofmysteries.cauldron.brew.failed", "§c[炼药锅] §4炼制失败！材料已被污染扭曲...");
        add("message.lordofmysteries.cauldron.brew.failed_no_main", "§7[炼药锅] 炼制失败，但没有主材参与，材料已消散。");
        add("message.lordofmysteries.cauldron.brew.penalty", "§4[炼药锅] §c失败的炼制涌出混乱的能量，抽取了你的生命与理智！");

        // ==================== 仪式祭坛交互消息 ====================
        add("message.lordofmysteries.ritual.need_open_sky", "§c[仪式祭坛] 仪式必须在露天下进行！");
        add("message.lordofmysteries.ritual.need_aggregated", "§c[仪式祭坛] 祭坛上需要放置聚合非凡特性！");
        add("message.lordofmysteries.ritual.no_features", "§c[仪式祭坛] 聚合非凡特性中没有可分离的特性！");
        add("message.lordofmysteries.ritual.need_spirituality", "§c[仪式祭坛] 灵性不足！需要消耗 %s 点灵性。");
        add("message.lordofmysteries.ritual.need_sanity", "§c[仪式祭坛] 理智不足！需要消耗 %s 点理智。");
        add("message.lordofmysteries.ritual.success", "§6[仪式祭坛] §e闪电劈落！特性已分离！");
        add("message.lordofmysteries.ritual.separate_failed", "§e无法辨认聚合物中的成分，已保留原物。");
        add("message.lordofmysteries.cauldron.need_beyonder", "§e[炼药锅] §f序列 %s 至 0 的魔药需由非凡者注入灵性。材料仍在锅内。");
        add("message.lordofmysteries.cauldron.need_spirituality", "§e[炼药锅] §f调制这份魔药需要 %s 点灵性。材料仍在锅内。");
        add("message.lordofmysteries.cauldron.potion_taken", "§a[炼药锅] §f你从锅中取出了魔药。");
        add("message.lordofmysteries.cauldron.characteristic_taken", "§e[炼药锅] §f你取出了聚合的非凡特性。");
        add("message.lordofmysteries.cauldron.empty_hand", "§e[炼药锅] §f请双手留空，潜行使用炼药锅调制魔药。");
        add("message.lordofmysteries.cauldron.use_bottle", "§e[炼药锅] §f请使用玻璃瓶来收集魔药。");
        add("message.lordofmysteries.cauldron.brewed_block", "§e[炼药锅] §f炼药锅已完成炼制，请先取出结果。");

        // ==================== 配方学习消息 ====================
        add("message.lordofmysteries.recipe.learned", "§a[配方研读] §f已掌握%s途径序列 %d「%s」的魔药配方。");
        add("message.lordofmysteries.recipe.already_known", "§7[配方研读] 已掌握该配方。");

        // ==================== HUD 显示文本 ====================
        add("hud.lordofmysteries.identity.mortal", "凡人");
        add("hud.lordofmysteries.identity.format", "%s 途径 (序列 %s)");
        add("hud.lordofmysteries.sanity.text", "理智: %s / %s");
        add("hud.lordofmysteries.spirituality.text", "灵性: %s / %s");
        add("hud.lordofmysteries.digestion.text", "魔药消化度: %s / %s");

        // ==================== 按键绑定 ====================
        add("key.categories.lordofmysteries", "诡秘之主 - 超凡能力");
        add("key.lordofmysteries.toggle_vision", "开启/关闭 灵视");
        add("key.lordofmysteries.skill_wheel", "技能轮盘（选择技能）");
        add("key.lordofmysteries.use_skill", "使用选中技能");
        add("key.lordofmysteries.knowledge_panel", "知识之书");

        // ==================== 技能 ====================
        add("skill.lordofmysteries.spirit_vision", "灵视");
        add("skill.lordofmysteries.divination", "占卜");
        add("skill.lordofmysteries.paper_knife", "化纸为刀");
        add("skill.lordofmysteries.spirituality_wall", "灵性之墙");
        add("skill.lordofmysteries.wheel.empty_slot", "空槽");
        add("skill.lordofmysteries.wheel.quick", "松开 %s 施放   ·   回中心取消");
        add("skill.lordofmysteries.wheel.keep", "右键只选定");
        add("screen.lordofmysteries.setup.open", "轮盘与界面");
        add("screen.lordofmysteries.setup.title", "技能轮盘");
        add("screen.lordofmysteries.setup.pool", "已解锁技能   %s");
        add("screen.lordofmysteries.setup.none", "当前身份还没有主动技能。");
        add("screen.lordofmysteries.setup.slot", "方向 %s");
        add("screen.lordofmysteries.setup.empty", "空槽");
        add("screen.lordofmysteries.setup.hud", "调整状态栏");
        add("screen.lordofmysteries.setup.guide", "先选方向，再点下方技能。已装备的技能会交换位置，右键清空槽位。");
        add("screen.lordofmysteries.setup.quick", "松开施放  ✓");
        add("screen.lordofmysteries.setup.select", "松开只选定");
        add("screen.lordofmysteries.setup.drag", "拖动状态栏调整位置，滚轮或加减按钮缩放");
        add("screen.lordofmysteries.knowledge.recipe.nest.title", "崖边鸟巢");
        add("screen.lordofmysteries.knowledge.recipe.nest", "在草甸、风袭丘陵或石岸寻找蛇身怪鸟。双手留空，潜行右击巢沿取羽。保留鸟巢，约一个游戏日后可再取。流浪商人偶尔出售黑羽或根须。");
        add("screen.lordofmysteries.knowledge.recipe.web.title", "林下捕蛛");
        add("screen.lordofmysteries.knowledge.recipe.web", "在林荫下空手右击蛛网取线。一根线和两块木板能合成捕虫盒。用主手或副手持盒，右击有红眼小蜘蛛的网。采过的网约两分钟后恢复。");
        add("acquisition.lordofmysteries.potion_recipe.demoness_9", "苹果、糖和玻璃瓶合成浓醋。四份辅材先入锅，再放根须和黑羽。");
        add(ModItems.SHADOW_POISON_FLOWER_ROOT.get(), "阴影毒花的根须");
        add(ModItems.SERPENT_BIRD_BLACK_FEATHER.get(), "蛇身怪鸟的黑羽");
        add(ModItems.STRONG_VINEGAR.get(), "浓醋（100 毫升）");
        add(ModItems.SHADOW_POISON_FLOWER_PETALS.get(), "阴影毒花花瓣（3 片）");
        add(ModItems.BUTTERCUP_OIL.get(), "毛茛精油（10 滴）");
        add(ModItems.CAPTURED_SPIDER.get(), "活蜘蛛（1 只）");
        add("skill.lordofmysteries.lightness", "轻身");
        add("skill.lordofmysteries.mighty_blow", "全力一击");

        add("hud.lordofmysteries.assassin.hidden", "藏身暗处");
        add("hud.lordofmysteries.assassin.exposed", "未隐蔽");
        add("hud.lordofmysteries.assassin.alerted", "目标已发现你");
        add("hud.lordofmysteries.assassin.lightness", "轻身中 · %s 秒");
        add("hud.lordofmysteries.assassin.mighty_blow", "全力一击蓄势中 · %s 秒");
        add("hud.lordofmysteries.assassin.cooldown", "%s冷却 · %s 秒");
        add("message.lordofmysteries.assassin.not_assassin", "§c只有刺客能施放这项技能。");
        add("message.lordofmysteries.assassin.cooldown", "§7技能冷却中，还需 %s 秒。");
        add("message.lordofmysteries.assassin.no_spirituality", "§c灵性不足，施放需要 %s 点灵性。");
        add("message.lordofmysteries.assassin.fall_only", "§7只能在下落时施放轻身。");
        add("message.lordofmysteries.assassin.once_per_fall", "§7每次下落只能施放一次轻身。");
        add("message.lordofmysteries.assassin.backstab", "§6背袭成功！");
        add("message.lordofmysteries.assassin.strike", "§d全力一击命中！");
        add("screen.lordofmysteries.knowledge.abilities.lightness", "下落时施放，最多缓降 1 秒，只免计这 1 秒内的落差。过早或过晚使用仍会摔伤。每次下落限用一次，消耗 8 点基础灵性，冷却 8 秒。");
        add("screen.lordofmysteries.knowledge.abilities.mighty_blow", "4 秒内，下一次满蓄力近战命中造成 1.25 倍基础伤害。从目标背后 120° 范围内出手为 1.5 倍，已锁定你的生物只受普通加成。命中玩家或生物后即消耗，即使只打掉了吸收生命值。与暴击不叠加，无法横扫。消耗 15 点基础灵性，冷却 12 秒。");
        add("screen.lordofmysteries.knowledge.abilities.agility.title", "敏捷与暗视");
        add("screen.lordofmysteries.knowledge.abilities.agility", "移动速度提高 8%%，暗处的景物也更清晰。暗视不消耗灵性，与灵视、夜视药水不叠加。");
        add("screen.lordofmysteries.knowledge.abilities.eagle_eye.title", "鹰眼");
        add("screen.lordofmysteries.knowledge.abilities.eagle_eye", "双手留空，按 [%s] 潜行并站稳，按住 [%s] 可放大 1.5 倍观察。瞄准炼药锅、仪式祭坛或采集点时优先交互。松开或移动即可退出。");
        add("screen.lordofmysteries.knowledge.abilities.shadows.title", "阴影潜行");
        add("screen.lordofmysteries.knowledge.abilities.shadows", "在亮度不超过 7 的地面上潜行 1 秒，普通敌怪首次发现你的距离缩短 40%%。3 格内或已被追击时无效。攻击、受伤、停止潜行或离开暗处会暴露自己。");
        add("screen.lordofmysteries.knowledge.abilities.awareness.title", "察看敌情");
        add("screen.lordofmysteries.knowledge.abilities.awareness", "闭眼表示已藏身，半睁表示未隐蔽。睁眼表示准星所指的敌怪已经发现你。只检查视线内 16 格的当前目标，其他敌怪仍可能看见你。");
        add("hud.lordofmysteries.aura.living", "生命气场 · %s");
        add("hud.lordofmysteries.aura.undead", "亡灵气场 · %s");
        add("hud.lordofmysteries.aura.stable", "充盈");
        add("hud.lordofmysteries.aura.wounded", "衰弱");
        add("hud.lordofmysteries.aura.critical", "濒散");
        add("hud.lordofmysteries.danger.omen", "灵性示警");
        add("hud.lordofmysteries.danger.aim", "%s · 蓄势瞄准");
        add("hud.lordofmysteries.danger.melee", "%s · 近身威胁");
        add("hud.lordofmysteries.danger.explosion", "%s · 爆炸迫近");
        add("hud.lordofmysteries.danger.projectile", "%s · 投射物来袭");
        add("hud.lordofmysteries.direction.front", "前方");
        add("hud.lordofmysteries.direction.front_right", "右前方");
        add("hud.lordofmysteries.direction.right", "右侧");
        add("hud.lordofmysteries.direction.back_right", "右后方");
        add("hud.lordofmysteries.direction.back", "后方");
        add("hud.lordofmysteries.direction.back_left", "左后方");
        add("hud.lordofmysteries.direction.left", "左侧");
        add("hud.lordofmysteries.direction.front_left", "左前方");
        add("message.lordofmysteries.wall.dagger", "§c布设灵性之墙需手持仪式匕首。");
        add("message.lordofmysteries.wall.active", "灵性之墙仍在维持。");
        add("message.lordofmysteries.wall.cost", "§c灵性不足，布设灵性之墙需要 %s 点灵性。");
        add("message.lordofmysteries.wall.start", "§b灵性之墙已布设。范围 4 格，持续 30 秒。");
        add("message.lordofmysteries.wall.end", "灵性之墙已消散。");
        add("message.lordofmysteries.omen.peril", "§c灵摆剧烈逆转，凶险迫近。");
        add("message.lordofmysteries.omen.danger", "§6灵摆缓缓逆转，前路有险。");
        add("message.lordofmysteries.omen.quiet", "§a灵摆顺时针转动，暂未察觉凶兆。");
        add("message.lordofmysteries.omen.unclear", "§7灵摆摇摆不定，征兆模糊。");
        add("screen.lordofmysteries.knowledge.abilities.spirituality_wall", "手持仪式匕首，消耗 20 点基础灵性，在原地布设半径 4 格的灵性之墙。持续 30 秒，离开或攻击生物会使其消散。墙外的普通敌怪难以察觉施术者，已被惊动的敌怪仍会追击。");
        add("screen.lordofmysteries.knowledge.abilities.omen.title", "吉凶占卜");
        add("screen.lordofmysteries.knowledge.abilities.omen", "一手持黄水晶灵摆，另一手留空，施放占卜。消耗 10 点基础灵性，感知前方 12 格内的敌怪、熔岩、火焰、岩浆块与绊线。灵摆逆转预示危险，顺转也不能排除其他陷阱。");
        add("screen.lordofmysteries.knowledge.abilities.aura.title", "气场辨识");
        add("screen.lordofmysteries.knowledge.abilities.aura", "夜间或头顶有遮蔽时自动获得夜视。开启灵视后，将准星对准 32 格内可直视的生物，可辨识生命与亡灵气场，判断其强弱。");
        add("screen.lordofmysteries.knowledge.abilities.intuition.title", "灵性直觉");
        add("screen.lordofmysteries.knowledge.abilities.intuition", "无需开启灵视。近敌迫近、爆炸在即或投射物袭来时，准星上方会出现警示。");
        add("screen.lordofmysteries.knowledge.abilities.foresight.title", "战斗预感");
        add("screen.lordofmysteries.knowledge.abilities.foresight", "预感范围由 8 格扩大至 16 格，可辨认威胁的类型和来向，亦能察觉正在瞄准你的弓手。");
        add("screen.lordofmysteries.knowledge.abilities.balance.title", "身体控制与平衡");
        add("screen.lordofmysteries.knowledge.abilities.balance", "生命上限增加 2 点，攻击力增加 1 点，移速提高 10%。潜行时步伐更快，击退抗性提高 0.3。安全落差增加 3 格，超出部分的摔落伤害降低 40%。");
        add("screen.lordofmysteries.knowledge.abilities.composure.title", "表情控制");
        add("screen.lordofmysteries.knowledge.abilities.composure", "潜行时可直视末影人而不激怒它。主动攻击仍会招致反击。");
        add("skill.lordofmysteries.wheel.title", "技能轮盘");
        add("skill.lordofmysteries.wheel.choose", "选择技能");
        add("skill.lordofmysteries.wheel.save", "松开 %s 选定");
        add("skill.lordofmysteries.wheel.cast", "%s 施放");
        add("skill.lordofmysteries.wheel.mortal_hint", "暂无可用技能");

        // ==================== UI 界面 ====================
        add("screen.lordofmysteries.biome_divination", "群系占卜");
        add("screen.lordofmysteries.biome_divination.search", "搜索群系…");

        add("screen.lordofmysteries.cauldron.mix", "双手留空 [%1$s]+[%2$s] 调制");
        add("screen.lordofmysteries.cauldron.order", "投料顺序 · 已放入 %s 件");
        add("screen.lordofmysteries.cauldron.order_full", "投料顺序 · 已满（%s 件）");
        add("screen.lordofmysteries.cauldron.row", "%1$s. %2$s");
        add("screen.lordofmysteries.cauldron.withdraw", "主手留空 [%s] 取回末件");
        add("screen.lordofmysteries.biome_divination.hint", "↑↓ 选择  Enter 确认  Esc 取消");
        add("screen.lordofmysteries.structure_divination", "结构占卜");
        add("screen.lordofmysteries.structure_divination.search", "搜索结构…");
        add("screen.lordofmysteries.structure_divination.hint", "↑↓ 选择  Enter 确认  Esc 取消");
        add("screen.lordofmysteries.structure_divination.loading", "正在加载结构列表…");
        add("screen.lordofmysteries.knowledge", "知识之书");
        add("screen.lordofmysteries.knowledge.mortal", "尚未学会任何魔药配方");
        add("screen.lordofmysteries.knowledge.learned_recipes", "已学配方");
        add("screen.lordofmysteries.knowledge.pathway_recipes", "本途径配方");
        add("screen.lordofmysteries.knowledge.creative", "创造模式免除灵性与理智消耗。占卜成功和有效扮演照常增加消化度。");
        add("screen.lordofmysteries.knowledge.current_identity", "当前身份");
        add("screen.lordofmysteries.knowledge.skills", "已掌握技能");
        add("screen.lordofmysteries.knowledge.main_materials", "再放主材（%s 份）");
        add("screen.lordofmysteries.knowledge.aux_materials", "先放辅材（%s 份）");
        add("screen.lordofmysteries.knowledge.acquisition", "获取方式:");

        // 知识之书与探索引导
        add("gui.lordofmysteries.list_separator", "、");
        add("screen.lordofmysteries.knowledge.hint.title", "旧世界的痕迹");
        add("screen.lordofmysteries.knowledge.hint.open", "按 [%s] 打开知识之书，查看探索线索");
        add("screen.lordofmysteries.knowledge.hint.unbound", "在「选项 → 控制 → 按键绑定」中为知识之书设置按键");
        add("screen.lordofmysteries.knowledge.tab.journal", "探索手记");
        add("screen.lordofmysteries.knowledge.tab.herbs", "草药图鉴");
        add("screen.lordofmysteries.knowledge.tab.recipes", "魔药配方");
        add("screen.lordofmysteries.knowledge.tab.alchemy", "炼制方法");
        add("screen.lordofmysteries.knowledge.tab.abilities", "非凡能力");
        add("screen.lordofmysteries.knowledge.journal.title", "旧世界的痕迹");
        add("screen.lordofmysteries.knowledge.journal.intro", "平原和草甸上还留着旧时代的建筑。塔顶有时会映出微光，荒屋旁的药草仍在生长。");
        add("screen.lordofmysteries.knowledge.journal.ruins.title", "遗迹探索");
        add("screen.lordofmysteries.knowledge.journal.ruins", "遗迹宝箱中偶有完整魔药，凡人宜从序列 9 开始。若发现配方，手持配方纸按 [%s] 研读。沉船、矿井和沙漠神殿也可能留有配方。");
        add("screen.lordofmysteries.knowledge.journal.cleric.title", "牧师交易");
        add("screen.lordofmysteries.knowledge.journal.cleric", "村庄中的牧师身着紫袍。新手牧师有时出售适合凡人的序列 9 配方，可用绿宝石购买。");
        add("screen.lordofmysteries.knowledge.journal.wild.title", "野外采集");
        add("screen.lordofmysteries.knowledge.journal.wild", "平原、草甸和沼泽均有草药分布。获得草药或其加工品后，图鉴会收录该植物的产地与用途。");
        add("screen.lordofmysteries.knowledge.journal.collected.title", "草药采集记录");
        add("screen.lordofmysteries.knowledge.journal.collected", "草药图鉴已收录 %s / %s 种植物，可查阅各自的生长环境、接触效果与加工方法。");
        add("screen.lordofmysteries.knowledge.journal.learned.title", "配方研读");
        add("screen.lordofmysteries.knowledge.journal.learned", "「魔药配方」列出所需材料及其来源。「炼制方法」详述所需器具、投料顺序与服用风险。");
        add("screen.lordofmysteries.knowledge.herb.count", "采集记录   %s / %s");
        add("screen.lordofmysteries.knowledge.herb.juice", "在酿造台中将%s与普通水瓶一同酿造，可提取汁液。");
        add("screen.lordofmysteries.knowledge.herb.craft", "在合成栏中放入一株%s，可制得 %s 份。");
        add("screen.lordofmysteries.knowledge.herb.brewing.title", "药水酿造");
        add("screen.lordofmysteries.knowledge.herb.brewing", "以烈焰粉为燃料，将水瓶与下界疣酿成粗制的药水。再加入该草药或其加工品，即可酿成具有相应效果的药水。");
        add("screen.lordofmysteries.knowledge.herb.growing.title", "草药繁殖");
        add("screen.lordofmysteries.knowledge.herb.growing", "对植株使用骨粉，周围适宜生长的空地上有机会长出同种草药。");
        add("screen.lordofmysteries.knowledge.habitat.night_perfume_herb", "生长在黑森林和沼泽。");
        add("screen.lordofmysteries.knowledge.habitat.gold_mint_herb", "生长在草甸、繁花森林和向日葵平原。");
        add("screen.lordofmysteries.knowledge.habitat.poison_hemlock_herb", "生长在沼泽、红树林沼泽和黑森林。");
        add("screen.lordofmysteries.knowledge.habitat.dragon_blood_herb", "生长在热带草原、热带高原和风袭热带草原。");
        add("screen.lordofmysteries.knowledge.habitat.mandrake_herb", "生长在森林、黑森林和原始桦木森林。");
        add("screen.lordofmysteries.knowledge.habitat.black_edged_sunflower", "生长在平原、向日葵平原和繁花森林。");
        add("screen.lordofmysteries.knowledge.habitat.golden_cloak_grass", "生长在草甸、樱花树林和繁花森林。");
        add("screen.lordofmysteries.knowledge.touch.night_perfume_herb", "触碰后获得短暂的夜视。");
        add("screen.lordofmysteries.knowledge.touch.gold_mint_herb", "触碰后获得短暂的幸运。");
        add("screen.lordofmysteries.knowledge.touch.poison_hemlock_herb", "触碰会引起短暂的中毒。");
        add("screen.lordofmysteries.knowledge.touch.dragon_blood_herb", "触碰后获得短暂的抗火效果。");
        add("screen.lordofmysteries.knowledge.touch.mandrake_herb", "触碰会引起短暂的中毒。");
        add("screen.lordofmysteries.knowledge.touch.black_edged_sunflower", "触碰后会短暂发光。");
        add("screen.lordofmysteries.knowledge.touch.golden_cloak_grass", "触碰后获得短暂的伤害吸收。");
        add("screen.lordofmysteries.knowledge.recipe.empty.title", "配方获取");
        add("screen.lordofmysteries.knowledge.recipe.empty", "平原、草甸的废弃观测站和药师小屋中留有配方。手持配方纸按 [%s] 研读，查看材料线索。");
        add("screen.lordofmysteries.knowledge.recipe.entry", "%s · %s");
        add("screen.lordofmysteries.knowledge.recipe.infusion", "调制要求　由非凡者注入 %s 点灵性。");
        add("screen.lordofmysteries.knowledge.recipe.missing", "仅存魔药名称，配方与制法已失传。");
        add("screen.lordofmysteries.knowledge.recipe.sources", "材料线索");
        add("screen.lordofmysteries.knowledge.recipe.caution", "服用前理智须高于 %s 点（创造模式除外）。");
        add("screen.lordofmysteries.knowledge.alchemy.empty.title", "炼制指南");
        add("screen.lordofmysteries.knowledge.alchemy.empty", "掌握任一魔药配方或成为非凡者后，可查阅所需器具及炼制步骤。");
        add("screen.lordofmysteries.knowledge.alchemy.tools.title", "器具准备");
        add("screen.lordofmysteries.knowledge.alchemy.tools", "废弃观测站和药师小屋内有炼药锅，箱中有玻璃瓶。可在主世界地下的熔岩湖畔采集黑石。在工作台上用八块黑石围住原版炼药锅，即可合成专用炼药锅。");
        add("screen.lordofmysteries.knowledge.alchemy.order.title", "投料顺序");
        add("screen.lordofmysteries.knowledge.alchemy.order", "对准锅按[%s]，每次投入一件。先放齐辅材，再放主材，各组内顺序不限。一份同途径、同序列的纯净非凡特性可替代全部主材。");
        add("screen.lordofmysteries.knowledge.alchemy.check.title", "材料核对");
        add("screen.lordofmysteries.knowledge.alchemy.check", "炼药锅最多容纳 16 件。对准锅核对投料顺序，清单过长时用滚轮翻看。调制前，主手留空按 [%s] 可取回最后一件。");
        add("screen.lordofmysteries.knowledge.alchemy.finish.title", "调制与装瓶");
        add("screen.lordofmysteries.knowledge.alchemy.finish", "双手留空，按[%1$s]+[%2$s]调制。序列 9～7 无需灵性，凡人也可调制。序列 %3$s～0 需由非凡者注入 %4$s 点灵性。成功后用玻璃瓶取药。");
        add("screen.lordofmysteries.knowledge.alchemy.risk.title", "炼制与服用风险");
        add("screen.lordofmysteries.knowledge.alchemy.risk", "调制失败会损失辅材，还可能使附近玩家损失生命值与理智。凡人首次服用宜选择序列 9 魔药。理智不足、跨途径或越级服用均可能导致失控。");
        add("screen.lordofmysteries.knowledge.abilities.empty.title", "凡人身份");
        add("screen.lordofmysteries.knowledge.abilities.empty", "成为非凡者后，可查阅当前途径、序列、非凡能力与魔药消化进度。");
        add("screen.lordofmysteries.knowledge.abilities.advance", "本途径的下一序列为序列 %s「%s」。");
        add("screen.lordofmysteries.knowledge.abilities.vision.title", "灵视");
        add("screen.lordofmysteries.knowledge.abilities.vision", "按 [%s] 开启或关闭灵视。灵视可高亮显示附近的生物，开启期间持续消耗灵性。");
        add("screen.lordofmysteries.knowledge.abilities.wheel", "在「轮盘与界面」装备至多 4 个技能。按住 [%s] 指向技能，松开施放或选定，移回中心取消。按 [%s] 直接施放当前技能。");
        add("screen.lordofmysteries.knowledge.abilities.divination", "一手持黄水晶灵摆，另一手持矿物、植物或岩石，可分别占卜矿脉、群系或建筑的位置。成功占卜有助于消化魔药。");
        add("screen.lordofmysteries.knowledge.abilities.paper_knife", "消耗一张纸和 10 点基础灵性，沿准星直线掷出纸刀。射程 30 格，命中造成 5 点伤害，移动和跳跃不影响出手方向。");
        add("screen.lordofmysteries.knowledge.abilities.knowledge.title", "配方占卜");
        add("screen.lordofmysteries.knowledge.abilities.knowledge", "一手持知识载体，另一手持魔药主材。占卜成功后，知识载体化为对应的配方纸。越级占卜需消耗更多灵性与理智。");
        add("screen.lordofmysteries.knowledge.journal.apprentice.title", "牧师等级与配方");
        add("screen.lordofmysteries.knowledge.journal.apprentice", "牧师的藏书各有来历。新手偶尔出售序列 9 的配方，学徒和熟练牧师可能另有序列 8 和 7 的藏本。不同等级的藏本可能来自不同途径。");
        add("screen.lordofmysteries.knowledge.recipe.mortal", "凡人直接服用此魔药的成功率仅为 %s，失败将失控。初次服药宜选择序列 9。");

        // ==================== Minecraft 结构名称翻译 ====================
        add("structure.minecraft.pillager_outpost", "掠夺者前哨站");
        add("structure.minecraft.mineshaft", "废弃矿井");
        add("structure.minecraft.mineshaft_mesa", "恶地废弃矿井");
        add("structure.minecraft.woodland_mansion", "林地府邸");
        add("structure.minecraft.mansion", "林地府邸");
        add("structure.minecraft.jungle_pyramid", "丛林神庙");
        add("structure.minecraft.desert_pyramid", "沙漠神殿");
        add("structure.minecraft.igloo", "雪屋");
        add("structure.minecraft.shipwreck", "沉船");
        add("structure.minecraft.shipwreck_beached", "沙滩沉船");
        add("structure.minecraft.swamp_hut", "沼泽小屋");
        add("structure.minecraft.stronghold", "要塞");
        add("structure.minecraft.monument", "海底神殿");
        add("structure.minecraft.ocean_ruin_cold", "冷水海底废墟");
        add("structure.minecraft.ocean_ruin_warm", "暖水海底废墟");
        add("structure.minecraft.nether_fortress", "下界要塞");
        add("structure.minecraft.fortress", "下界要塞");
        add("structure.minecraft.end_city", "末地城");
        add("structure.minecraft.buried_treasure", "埋藏的宝藏");
        add("structure.minecraft.village_plains", "平原村庄");
        add("structure.minecraft.village_desert", "沙漠村庄");
        add("structure.minecraft.village_savanna", "热带草原村庄");
        add("structure.minecraft.village_snowy", "雪原村庄");
        add("structure.minecraft.village_taiga", "针叶林村庄");
        add("structure.minecraft.ruined_portal", "废弃传送门");
        add("structure.minecraft.ruined_portal_desert", "沙漠废弃传送门");
        add("structure.minecraft.ruined_portal_jungle", "丛林废弃传送门");
        add("structure.minecraft.ruined_portal_mountain", "山地废弃传送门");
        add("structure.minecraft.ruined_portal_nether", "下界废弃传送门");
        add("structure.minecraft.ruined_portal_ocean", "海洋废弃传送门");
        add("structure.minecraft.ruined_portal_swamp", "沼泽废弃传送门");
        add("structure.minecraft.bastion_remnant", "堡垒遗迹");
        add("structure.minecraft.nether_fossil", "下界化石");
        add("structure.minecraft.ancient_city", "远古城市");
        add("structure.minecraft.trail_ruins", "古迹废墟");
        add("structure.minecraft.trial_chambers", "试炼密室");

        // ==================== Tooltip ====================
        add("tooltip.lordofmysteries.main_material.title", "非凡魔药主材");
        add("tooltip.lordofmysteries.main_material.usage", "这是调配【%s】途径序列 %d 魔药的核心基质。");
        add("tooltip.lordofmysteries.recipe.title", "--- 魔药配方 ---");
        add("tooltip.lordofmysteries.recipe.pathway", "途径: %s");
        add("tooltip.lordofmysteries.recipe.sequence", "序列 %d：%s");
        add("tooltip.lordofmysteries.recipe.main_materials_title", "主材:");
        add("tooltip.lordofmysteries.recipe.aux_materials_title", "辅材:");
        add("tooltip.lordofmysteries.recipe.acquisition_title", "获取方式:");
        add("tooltip.lordofmysteries.characteristic.failed_brew_title", "--- 炼制失败：材料析出 ---");
        add("tooltip.lordofmysteries.characteristic.failed_brew_material", "主材来源: %s（序列 %d）");
        add("tooltip.lordofmysteries.characteristic.info", "途径: %s · 序列 %d");
        add("tooltip.lordofmysteries.characteristic.law", "§5\"非凡特性不灭定律\"");
        add("tooltip.lordofmysteries.characteristic.aggregated_title", "--- 聚合的非凡特性 ---");
        add("tooltip.lordofmysteries.characteristic.aggregated_warning", "§c直接吞服会立即失控！请先用仪式祭坛分离特性。");
        add("tooltip.lordofmysteries.potion.title", "--- 超凡魔药 ---");
        add("tooltip.lordofmysteries.potion.pathway", "途径: %s");
        add("tooltip.lordofmysteries.potion.sequence", "序列: %d");
        add("tooltip.lordofmysteries.potion.empty_warning", "§c空 — 无途径数据！");

        // ==================== 获取方式描述 ====================
        add("acquisition.lordofmysteries.potion_recipe.fool_9", "主世界地下（Y=-52 至 -12）的黑石熔岩湖偶有拉瓦章鱼，在下界熔岩湖中更为常见。击杀后有概率掉落血液。血液浮于熔岩表面，不会烧毁。用不带「精准采集」的工具挖掘紫水晶簇，有概率获得星水晶。在熔炉或烟熏炉中烧制水瓶可得纯水。");
        add("acquisition.lordofmysteries.potion_recipe.fool_8", "击杀成年山羊有概率获得独角结晶。满月当日，使用不带「精准采集」的工具破坏玫瑰丛，有概率获得完整的人脸玫瑰。在熔炉或烟熏炉中烧制水瓶可得纯水。");

        // ==================== 非凡者系统消息 ====================
        add("message.lordofmysteries.absorption.start", "§d[特性容纳] §f你尝试强行吸收一团聚合的生鲜非凡特性...");
        add("message.lordofmysteries.sanity.collapse.irreversible", "§4[理智崩溃] §c残存的理智未能阻挡疯狂，你的失控变得不可逆转...");
        add("message.lordofmysteries.sanity.collapse.immediate", "§4[理智崩溃] §c魔药虽然成功容纳，但你的精神防线已彻底瓦解！你因理智归零而失控了！");
        add("message.lordofmysteries.sanity.collapse.aggregated", "§4[特性污染] §c你强行吞服了聚合特性，已陷入失控！");
        add("message.lordofmysteries.sanity.insufficient", "§c[理智不足] §4你的精神状态已无法承受再一次神性冲击，理智将归零！");
        add("message.lordofmysteries.rejection.mortal", "§c[神性排异] §4凡人之躯妄图窃取高位神职，且未举行对应的 %s 晋升仪式！");
        add("message.lordofmysteries.rejection.beyonder", "§c[神性失衡] §4你没有举行晋升序列 %d 所需的完整神秘学仪式！神性当场撕裂了你的躯壳！");
        add("itemGroup.uniqueness_tab", "唯一性");
        add("message.lordofmysteries.cross_pathway.success", "§6[跨途径晋升] §f你已晋升至%s途径序列 %s。原有能力得以保留。");
        add("message.lordofmysteries.ability.restored", "§6[能力补全] §f你已掌握「%s」的完整能力。");
        add("screen.lordofmysteries.knowledge.abilities.profile", "能力来源");
        add("screen.lordofmysteries.knowledge.abilities.restore", "仅靠高序列继承的能力发挥 %1$s 的效力。补服对应的低序列魔药有 %2$s 的概率恢复完整能力。下方列出的是完整能力的基础数值。");
        add("screen.lordofmysteries.knowledge.abilities.cross_pathway", "理智充足且满足仪式条件时，服用本途径下一序列魔药的成功率等于消化进度，完全消化后必定成功。转入相邻途径时，成功率为本途径的 80%，其他途径为 50%。");
        add("screen.lordofmysteries.knowledge.herb.regrowth.title", "开花与繁殖");
        add("screen.lordofmysteries.knowledge.herb.regrowth", "剪取花瓣后，使用骨粉可让阴影毒花立即再开。对盛开的植株使用骨粉，可在附近的空地繁殖新株。");
        add("message.lordofmysteries.upgrade.success", "§6[神性的共鸣] §f你成功跨入了新序列 %d！");
        add("message.lordofmysteries.contamination.loss_of_control", "§c[不可直视的高维污染] §4你失控了！");
        add("message.lordofmysteries.madness.whisper", "§5你听到了无法理解的呢喃... 意识正在消散...");
        add("message.lordofmysteries.madness.failed", "§4你的理智彻底崩溃，你成为了失控的牺牲品。");
        add("message.lordofmysteries.potion.consumed", "§d[神性共鸣] §f%s途径 · 序列 %d 的魔药在你体内激荡，从此你将踏足非凡！");
        add("message.lordofmysteries.characteristic.dropped", "§e[特性析出] §f你的非凡特性已经析出为一团聚合体...");
        add("message.lordofmysteries.characteristic.transferred", "§e[非凡特性] §f失控者继承了你的非凡特性，击杀它后可取回。");
        add("message.lordofmysteries.characteristic.stack", "§6[同序列共鸣] §f你成功容纳了额外的序列 %d 特性，能力得到增强！");
        add("entity.lordofmysteries.lava_octopus", "拉瓦章鱼");
        add("entity.lordofmysteries.lost_control", "失控者");
        add("entity.lordofmysteries.lost_control.named", "§4失控的 %s");
        add("entity.lordofmysteries.madness_zombie", "§4失控的 %s");
        add("message.lordofmysteries.ritual.checking", "§d[仪式检查] §f你正在试图容纳 %s途径 · 序列 %d 的神性，法则正在审核周围的环境...");
        add("message.lordofmysteries.ritual.failed.bizarro_sorcerer", "§c[仪式失败] §4你周围的\"观众\"（活体生物）数量仅有 %d/15 个！无法交织出足以欺骗规律的盛大戏剧，仪式未成立！");

        // ==================== 灵视系统消息 ====================
        add("message.lordofmysteries.vision.mortal_blocked", "§c凡俗之躯无法触碰灵界，你未能开启灵视。");
        add("message.lordofmysteries.vision.no_spirituality", "§c灵性枯竭，无法开启灵视。");
        add("message.lordofmysteries.vision.activated", "§5【神秘学启示】§7 灵光在你眼底蔓延，你开启了灵视...");
        add("message.lordofmysteries.vision.deactivated", "§7 灵光隐去，你退出了灵视。");
        add("message.lordofmysteries.vision.spirituality_exhausted", "§c灵性枯竭！灵视被迫关闭，你感到一阵头晕目眩...");

        // ==================== 占卜系统消息 ====================
        add("message.lordofmysteries.divination.not_seer", "§c唯有占卜家途径的非凡者才能施展%s占卜。");
        add("message.lordofmysteries.divination.no_spirituality", "§c灵性不足，无法施展占卜（需要 %s 点灵性）。");
        add("message.lordofmysteries.divination.no_response", "§7灵摆毫无反应… %s 格内未发现目标%s。");
        add("message.lordofmysteries.divination.success", "§6【占卜启示】§7 灵摆指向 %s 格外的%s");
        add("message.lordofmysteries.divination.failed", "§c占卜失败");
        add("message.lordofmysteries.divination.need_pendulum", "§c占卜需要手持黄水晶灵摆。");
        add("message.lordofmysteries.divination.need_mineral", "§c手持黄水晶灵摆，另一手留空可占卜吉凶，持矿物、植物或岩石可寻物。");

        // ==================== 化纸为刀系统消息 ====================
        add("message.lordofmysteries.paper_knife.not_clown", "§c唯有愚者途径序列8「小丑」及以上的非凡者才能使用化纸为刀。");
        add("message.lordofmysteries.paper_knife.no_spirituality", "§c灵性不足，无法使用化纸为刀（需要 %s 点灵性）。");
        add("message.lordofmysteries.paper_knife.no_paper", "§c背包里没有纸，无法使用化纸为刀。");

        add("message.lordofmysteries.knowledge_divination.no_combination", "§c知识载体占卜需要一手持知识载体、另一手持魔药主材。");
        add("message.lordofmysteries.knowledge_divination.no_recipe", "§c无法从主材中解读出对应的魔药配方。");
        add("message.lordofmysteries.knowledge_divination.success", "§6【知识占卜】§a知识载体化作【%s·%s序列】的魔药配方！消耗了 §b%s§a 灵性、§c%s§a 理智。");

        // ==================== 同序列堆叠详情 ====================
        add("message.lordofmysteries.stack.detail", "§e📚 同序列堆叠×%s | 灵性上限 %s | 消耗 %s | 理智上限 %s");

        // ==================== HUD 动态文本 ====================
        add("hud.lordofmysteries.vision.active_title", "👁 灵视状态已激活 (Spirit Vision)");
        add("hud.lordofmysteries.vision.running", "§b⚡ 灵视运行中");
        add("hud.lordofmysteries.selected_skill", "当前技能：%s");

        // ==================== 配置界面 ====================
        add("lordofmysteries.configuration.title", "诡秘之主配置");
        add("lordofmysteries.configuration.section.lordofmysteries.common.toml", "诡秘之主配置");
        add("lordofmysteries.configuration.section.lordofmysteries.common.toml.title", "诡秘之主配置");
        add("lordofmysteries.configuration.items", "物品列表");
        add("lordofmysteries.configuration.logDirtBlock", "日志记录泥土方块");
        add("lordofmysteries.configuration.magicNumberIntroduction", "特征码文本");
        add("lordofmysteries.configuration.magicNumber", "特征码");
    }
}
