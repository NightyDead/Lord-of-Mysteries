package com.nightydead.lordofmysteries;

import com.nightydead.lordofmysteries.block.ModBlockEntities;
import com.nightydead.lordofmysteries.block.ModBlocks;
import com.nightydead.lordofmysteries.data.ModAttachments;
import com.nightydead.lordofmysteries.data.ModDataComponents;
import com.nightydead.lordofmysteries.entity.LavaOctopusEntity;
import com.nightydead.lordofmysteries.entity.LostControlEntity;
import com.nightydead.lordofmysteries.entity.ModEntities;
import com.nightydead.lordofmysteries.entity.SerpentBird;
import com.nightydead.lordofmysteries.worldgen.ModFeatures;
import com.nightydead.lordofmysteries.worldgen.RuinStructure;
import com.nightydead.lordofmysteries.item.ModCreativeModeTabs;
import com.nightydead.lordofmysteries.item.ModItems;
import com.nightydead.lordofmysteries.item.ModPotions;
import com.nightydead.lordofmysteries.loot.ModLootModifiers;
import com.nightydead.lordofmysteries.network.ModMessages;
import com.nightydead.lordofmysteries.villager.ModVillagerTrades;
import com.nightydead.lordofmysteries.recipe.ModRecipes;
import com.nightydead.lordofmysteries.data.PotionRecipeRegistry;
import org.slf4j.Logger;

import com.mojang.logging.LogUtils;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;
import net.neoforged.neoforge.event.server.ServerStartingEvent;

/**
 * 诡秘之主（Lord of Mysteries）模组主类
 * 负责模组的初始化、注册各类内容（物品、方块、实体、网络包等）到 NeoForge 注册系统
 * 对应 META-INF/neoforge.mods.toml 中声明的模组 ID
 */
@Mod(LordofMysteries.MODID)
public class LordofMysteries {
    /** 模组的唯一标识符（MOD ID），所有注册内容均使用此命名空间 */
    public static final String MODID = "lordofmysteries";
    /** 模组全局日志记录器，使用 SLF4J 接口，用于输出调试和运行信息 */
    public static final Logger LOGGER = LogUtils.getLogger();

    /**
     * 模组构造函数 - 模组加载时最先执行的代码入口
     * NeoForge 会自动注入 IEventBus（模组事件总线）和 ModContainer（模组容器）参数
     * 在此处完成所有模组内容的注册绑定
     *
     * @param modEventBus 模组生命周期事件总线，用于注册 DeferredRegister 和监听初始化事件
     * @param modContainer 模组容器，用于注册配置等模组级别扩展
     */
    public LordofMysteries(IEventBus modEventBus, ModContainer modContainer) {
        // 注册通用初始化方法，在 FMLCommonSetupEvent 触发时执行
        modEventBus.addListener(this::commonSetup);

        // 注册模组物品（非凡特性、魔药等）
        ModItems.register(modEventBus);
        // 注册原版酿造台用的状态效果药水
        ModPotions.register(modEventBus);
        // 注册模组创造模式标签页（特性标签、魔药标签、方块标签）
        ModCreativeModeTabs.register(modEventBus);
        // 注册模组方块
        ModBlocks.register(modEventBus);
        // 注册模组方块实体类型
        ModBlockEntities.register(modEventBus);
        // 注册模组数据附加组件（Attachment，用于绑定玩家数据）
        ModAttachments.register(modEventBus);
        // 注册模组数据组件（DataComponent，用于物品 NBT 数据存储）
        ModDataComponents.register(modEventBus);
        // 注册模组自定义实体（如不可破坏的物品实体、拉瓦章鱼）
        ModEntities.register(modEventBus);
        ModFeatures.FEATURES.register(modEventBus);
        RuinStructure.register(modEventBus);
        // 注册模组网络数据包（理智、灵性、消化度、途径同步）
        ModMessages.register(modEventBus);
        // 注册模组战利品表修改器（方块额外掉落：玫瑰丛→人脸玫瑰、紫水晶簇→星水晶；结构宝箱→配方纸；实体额外掉落）
        ModLootModifiers.register(modEventBus);
        // 注册模组配方类型（魔药酿造配方）
        ModRecipes.register(modEventBus);

        // 注册生物基础属性
        modEventBus.addListener(this::registerEntityAttributes);
        // 注册实体生成规则事件（拉瓦章鱼：IN_LAVA + 岩浆湖范围检测）
        modEventBus.addListener(this::registerSpawnPlacements);

        // 将本类注册到 NeoForge 全局事件总线，以便响应服务端事件（如 onServerStarting）
        // 注意：仅当本类中包含 @SubscribeEvent 注解的方法时才需要此行
        NeoForge.EVENT_BUS.register(this);
        NeoForge.EVENT_BUS.addListener(ModVillagerTrades::onWandererTrades);
        NeoForge.EVENT_BUS.addListener(LavaOctopusEntity::addOverworldSpawns);

        // 注册物品添加到创造模式标签页的监听器
        modEventBus.addListener(this::addCreative);

        // 注册模组的通用配置（COMMON 类型），NeoForge 会自动创建并加载配置文件
        modContainer.registerConfig(ModConfig.Type.COMMON, Config.SPEC);
    }

    /**
     * 通用初始化回调 - 在 FMLCommonSetupEvent 触发时执行
     * 用于执行模组加载后的初始化逻辑（如注册配方、记录调试信息等）
     *
     * @param event 通用初始化事件
     */
    private void commonSetup(FMLCommonSetupEvent event) {
        LOGGER.info("HELLO FROM COMMON SETUP");

        // 加载内置魔药配方
        PotionRecipeRegistry.loadBuiltin();

        // 注册原版牧师的魔药配方纸交易（需在主线程串行执行）
        event.enqueueWork(ModVillagerTrades::register);

        if (Config.LOG_DIRT_BLOCK.getAsBoolean()) {
            LOGGER.info("DIRT BLOCK >> {}", BuiltInRegistries.BLOCK.getKey(Blocks.DIRT));
        }

        LOGGER.info("{}{}", Config.MAGIC_NUMBER_INTRODUCTION.get(), Config.MAGIC_NUMBER.getAsInt());

        Config.ITEM_STRINGS.get().forEach((item) -> LOGGER.info("ITEM >> {}", item));
    }

    /**
     * 将模组物品添加到对应的创造模式标签页
     * 通过 BuildCreativeModeTabContentsEvent 事件在标签页构建时注入物品
     *
     * @param event 创造模式标签页内容构建事件
     */
    private void addCreative(BuildCreativeModeTabContentsEvent event) {
        // 将拉瓦章鱼生物蛋添加到原版生物蛋标签页
        if (event.getTabKey() == CreativeModeTabs.SPAWN_EGGS) {
            event.accept(ModItems.LAVA_OCTOPUS_SPAWN_EGG.get());
            event.accept(ModItems.SERPENT_BIRD_SPAWN_EGG.get());
        }
    }

    /**
     * 注册实体属性
     * 为拉瓦章鱼设置基础属性（与原版荧光鱿鱼相同：最大生命值10）
     */
    private void registerEntityAttributes(EntityAttributeCreationEvent event) {
        event.put(ModEntities.SERPENT_BIRD.get(), SerpentBird.attributes().build());
        event.put(ModEntities.LOST_CONTROL.get(), LostControlEntity.createAttributes().build());
        event.put(ModEntities.LAVA_OCTOPUS.get(),
                net.minecraft.world.entity.Mob.createMobAttributes()
                        .add(Attributes.MAX_HEALTH, 10.0D)
                        .build());
    }

    /**
     * 注册实体生成规则
     * 拉瓦章鱼：IN_LAVA 类型 + AMBIENT 分类（避免 CREATURE 上限被炽足兽挤满）
     */
    private void registerSpawnPlacements(RegisterSpawnPlacementsEvent event) {
        event.register(
                ModEntities.LAVA_OCTOPUS.get(),
                SpawnPlacementTypes.IN_LAVA,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                LavaOctopusEntity::checkLavaOctopusSpawnRules,
                RegisterSpawnPlacementsEvent.Operation.REPLACE
        );
        LOGGER.info("[Spawn] 拉瓦章鱼生成规则已注册: IN_LAVA + AMBIENT");
    }

    /**
     * 服务端启动事件处理器
     * 使用 @SubscribeEvent 注解让事件总线自动发现并调用此方法
     *
     * @param event 服务端启动事件，可获取 MinecraftServer 实例
     */
    @SubscribeEvent
    public void onServerStarting(ServerStartingEvent event) {
        LOGGER.info("HELLO from server starting");
    }
}
