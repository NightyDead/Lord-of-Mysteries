package com.nightydead.lordofmysteries.datagen;

import com.nightydead.lordofmysteries.LordofMysteries;
import com.nightydead.lordofmysteries.item.ModItems;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.client.model.generators.ItemModelProvider;
import net.neoforged.neoforge.common.data.ExistingFileHelper;

import java.util.Map;
import java.util.function.Supplier;

/**
 * 物品模型数据提供者
 * 负责为模组中所有物品生成物品模型 JSON 文件
 * 使用 generated 模型（2D扁平图标）作为默认物品模型类型
 */
public class ModItemModelsProvider extends ItemModelProvider {

    /**
     * 构造物品模型提供者
     *
     * @param output             数据包输出目录
     * @param existingFileHelper 已有文件检查器，用于验证纹理资源是否存在
     */
    public ModItemModelsProvider(PackOutput output, ExistingFileHelper existingFileHelper) {
        super(output, LordofMysteries.MODID, existingFileHelper);
    }

    /**
     * 注册所有物品的模型
     */
    @Override
    protected void registerModels() {
        // 通用纹理路径（尚未为每个物品制作独立纹理，统一使用通用纹理）
        ResourceLocation charTexture = modLoc("item/characteristic/aggregated_characteristic");
        ResourceLocation sharedPotionTexture = modLoc("item/potion/shared_potion");

        // 批量生成全途径非凡特性物品模型（必须加 item/ 前缀，否则模型会生成到错误的 models/ 目录下）
        for (Map.Entry<String, Map<Integer, Supplier<Item>>> pwEntry : ModItems.CHARACTERISTIC_MAP.entrySet()) {
            for (Map.Entry<Integer, Supplier<Item>> seqEntry : pwEntry.getValue().entrySet()) {
                ResourceLocation key = BuiltInRegistries.ITEM.getKey(seqEntry.getValue().get());
                String modelPath = "item/" + key.getPath();
                ResourceLocation texture = switch (key.getPath()) {
                    case "characteristic/seer_characteristic", "characteristic/clown_characteristic",
                            "characteristic/assassin_characteristic" -> modLoc(modelPath);
                    default -> charTexture;
                };
                withExistingParent(modelPath, mcLoc("item/generated"))
                        .texture("layer0", texture);
            }
        }
        // 已有专属贴图的魔药，其余使用通用贴图。
        for (Map.Entry<String, Map<Integer, Supplier<Item>>> pwEntry : ModItems.POTION_MAP.entrySet()) {
            for (Map.Entry<Integer, Supplier<Item>> seqEntry : pwEntry.getValue().entrySet()) {
                ResourceLocation key = BuiltInRegistries.ITEM.getKey(seqEntry.getValue().get());
                String modelPath = "item/" + key.getPath();
                ResourceLocation texture = switch (key.getPath()) {
                    case "potion/seer_potion", "potion/clown_potion", "potion/assassin_potion" -> modLoc(modelPath);
                    default -> sharedPotionTexture;
                };
                withExistingParent(modelPath, mcLoc("item/generated"))
                        .texture("layer0", texture);
            }
        }

        // 聚合非凡特性（独立注册，不在 CHARACTERISTIC_MAP 中，需单独生成模型）
        withExistingParent("item/characteristic/aggregated_characteristic", mcLoc("item/generated"))
                .texture("layer0", charTexture);

        basicItem(ModItems.LAVA_OCTOPUS_BLOOD.get());
        basicItem(ModItems.SPIDER_BOX.get());
        withExistingParent("serpent_bird_spawn_egg", mcLoc("item/template_spawn_egg"));
        makeBlockItemModel("buttercup");
        makeBlockItemModel("shadow_poison_flower");
        makeBlockItemModel("forest_web");
        makeBlockItemModel("serpent_bird_nest");
        basicItem(ModItems.STAR_CRYSTAL.get());
        // 名字本身包含目录时 basicItem 不会补 item/，需显式匹配模型加载路径。
        for (var material : java.util.List.of(ModItems.SHADOW_POISON_FLOWER_ROOT, ModItems.SERPENT_BIRD_BLACK_FEATHER,
                ModItems.STRONG_VINEGAR, ModItems.SHADOW_POISON_FLOWER_PETALS, ModItems.BUTTERCUP_OIL, ModItems.CAPTURED_SPIDER)) {
            String path = "item/" + material.getId().getPath();
            withExistingParent(path, mcLoc("item/generated")).texture("layer0", modLoc(path));
        }
        // 成年霍纳奇斯灰山羊独角结晶与人脸玫瑰：序列 8 小丑魔药主材
        basicItem(ModItems.ADULT_HORNACIS_GRAY_GOAT_UNICORN_CRYSTAL.get());
        basicItem(ModItems.COMPLETE_HUMAN_FACE_ROSE.get());
        basicItem(ModItems.PURE_WATER.get());
        // 仪式匕首：使用手持模型（handheld），获得与剑/工具一致的手持握姿（含 thirdperson/firstperson display 变换）
        handheldItem(ModItems.RITUAL_DAGGER.get());
        basicItem(ModItems.MYSTIC_DUST.get());
        basicItem(ModItems.KNOWLEDGE_VESSEL.get());
        basicItem(ModItems.CITRINE_SHARD.get());
        basicItem(ModItems.CITRINE_PENDULUM.get());
        withExistingParent("lava_octopus_spawn_egg", mcLoc("item/template_spawn_egg"));
        for (String path : ModItems.getPathwayData().keySet()) {
            withExistingParent("item/uniqueness/" + path, mcLoc("item/nether_star"));
        }

        // 为植物的 BlockItem 生成 2D 物品模型，指向 textures/block/ 目录下的贴图
        makeBlockItemModel("night_perfume_herb");
        makeBlockItemModel("gold_mint_herb");
        makeBlockItemModel("poison_hemlock_herb");
        makeBlockItemModel("dragon_blood_herb");
        makeBlockItemModel("mandrake_herb");
        // 黑边太阳花：物品图标与原版向日葵一致（花头），但使用带黑色描边的花头贴图
        withExistingParent("black_edged_sunflower", mcLoc("item/generated"))
                .texture("layer0", modLoc("block/black_edged_sunflower_head"));
        makeBlockItemModel("golden_cloak_grass");
    }

    /**
     * 辅助方法：生成 BlockItem 使用的扁平生成的物品模型
     *
     * @param name 方块注册名（同时作为纹理路径）
     */
    private void makeBlockItemModel(String name) {
        withExistingParent(name, mcLoc("item/generated"))
                .texture("layer0", modLoc("block/" + name));
    }
}
