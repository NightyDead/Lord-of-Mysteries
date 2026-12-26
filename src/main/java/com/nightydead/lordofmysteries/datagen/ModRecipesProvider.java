package com.nightydead.lordofmysteries.datagen;

import com.nightydead.lordofmysteries.block.ModBlocks;
import com.nightydead.lordofmysteries.item.ModItems;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.PackOutput;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.recipes.ShapedRecipeBuilder;
import net.minecraft.data.recipes.ShapelessRecipeBuilder;
import net.minecraft.data.recipes.SimpleCookingRecipeBuilder;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.neoforged.neoforge.common.conditions.IConditionBuilder;

import java.util.concurrent.CompletableFuture;

/**
 * 配方数据提供者
 * 负责为模组物品生成合成配方 JSON 文件
 * 实现 IConditionBuilder 接口以支持条件配方的构建
 */
public class ModRecipesProvider extends RecipeProvider implements IConditionBuilder {

    /**
     * 构造配方提供者
     *
     * @param output     数据包输出目录
     * @param registries 注册表查找器的异步Future
     */
    public ModRecipesProvider(PackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
        super(output, registries);
    }

    /**
     * 注册所有合成配方
     * 当前包含：草药分解为材料的无形状配方、纯水烧制配方，
     * 以及仪式匕首 / 炼药锅 / 神秘粉尘 / 知识载体 / 黄水晶灵摆 / 仪式祭坛配方
     *
     * @param recipeOutput 配方输出接口，用于保存生成的配方
     */
    @Override
    protected void buildRecipes(RecipeOutput recipeOutput) {
        ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, ModItems.STRONG_VINEGAR.get())
                .requires(Items.APPLE).requires(Items.SUGAR).requires(Items.GLASS_BOTTLE)
                .unlockedBy("has_apple", has(Items.APPLE))
                .save(recipeOutput, "lordofmysteries:strong_vinegar");
        ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, ModItems.BUTTERCUP_OIL.get())
                .requires(ModBlocks.BUTTERCUP.get()).requires(Items.GLASS_BOTTLE)
                .unlockedBy("has_buttercup", has(ModBlocks.BUTTERCUP.get()))
                .save(recipeOutput, "lordofmysteries:buttercup_oil");
        ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, ModItems.SPIDER_BOX.get())
                .requires(ItemTags.PLANKS).requires(ItemTags.PLANKS).requires(Items.STRING)
                .unlockedBy("has_string", has(Items.STRING))
                .save(recipeOutput);

        // 金薄荷方块 → 2个金薄荷叶（无形状配方）
        ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, ModItems.GOLD_MINT_LEAF.get(), 2)
                .requires(ModBlocks.GOLD_MINT_HERB.get())
                .unlockedBy("has_gold_mint_herb", has(ModBlocks.GOLD_MINT_HERB.get()))
                .save(recipeOutput, "lordofmysteries:gold_mint_leaf_from_herb");

        // 龙血草方块 → 3个龙血草粉末（无形状配方）
        ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, ModItems.DRAGON_BLOOD_POWDER.get(), 3)
                .requires(ModBlocks.DRAGON_BLOOD_HERB.get())
                .unlockedBy("has_dragon_blood_herb", has(ModBlocks.DRAGON_BLOOD_HERB.get()))
                .save(recipeOutput, "lordofmysteries:dragon_blood_powder_from_herb");

        // 黑边太阳花 → 2个黑边太阳花粉末（无形状配方）
        ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, ModItems.BLACK_EDGED_SUNFLOWER_POWDER.get(), 2)
                .requires(ModBlocks.BLACK_EDGED_SUNFLOWER.get())
                .unlockedBy("has_black_edged_sunflower", has(ModBlocks.BLACK_EDGED_SUNFLOWER.get()))
                .save(recipeOutput, "lordofmysteries:black_edged_sunflower_powder_from_herb");

        // 金斗篷草 → 2个金斗篷草粉末（无形状配方）
        ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, ModItems.GOLDEN_CLOAK_GRASS_POWDER.get(), 2)
                .requires(ModBlocks.GOLDEN_CLOAK_GRASS.get())
                .unlockedBy("has_golden_cloak_grass", has(ModBlocks.GOLDEN_CLOAK_GRASS.get()))
                .save(recipeOutput, "lordofmysteries:golden_cloak_grass_powder_from_herb");

        // 任意药水（Items.POTION，含水瓶）→ 纯水（熔炉烧制，200 tick）
        SimpleCookingRecipeBuilder.smelting(
                        Ingredient.of(Items.POTION),
                        RecipeCategory.MISC,
                        ModItems.PURE_WATER.get(),
                        0.1f,
                        200)
                .unlockedBy("has_water_bottle", has(Items.POTION))
                .save(recipeOutput, "lordofmysteries:pure_water_from_smelting");

        // 任意药水（Items.POTION，含水瓶）→ 纯水（烟熏炉烧制，100 tick）
        SimpleCookingRecipeBuilder.smoking(
                        Ingredient.of(Items.POTION),
                        RecipeCategory.MISC,
                        ModItems.PURE_WATER.get(),
                        0.1f,
                        100)
                .unlockedBy("has_water_bottle", has(Items.POTION))
                .save(recipeOutput, "lordofmysteries:pure_water_from_smoking");

        // 仪式匕首：铁锭 + 花卉 + 木棍（竖直一列）
        ShapedRecipeBuilder.shaped(RecipeCategory.COMBAT, ModItems.RITUAL_DAGGER.get())
                .pattern("I")
                .pattern("F")
                .pattern("S")
                .define('I', Items.IRON_INGOT)
                .define('F', ItemTags.FLOWERS)
                .define('S', Items.STICK)
                .unlockedBy("has_iron_ingot", has(Items.IRON_INGOT))
                .save(recipeOutput);

        //炼药锅：原版炼药锅 +8个黑石围一圈
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ModBlocks.ALCHEMY_CAULDRON.get())
                .pattern("BBB")
                .pattern("BCB")
                .pattern("BBB")
                .define('B', Items.BLACKSTONE)
                .define('C', Items.CAULDRON)
                .unlockedBy("has_cauldron", has(Items.CAULDRON))
                .save(recipeOutput);

        // 神秘粉尘：1钻石 + 1青金石 → 4神秘粉尘
        ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, ModItems.MYSTIC_DUST.get(), 4)
                .requires(Items.DIAMOND)
                .requires(Items.LAPIS_LAZULI)
                .unlockedBy("has_diamond", has(Items.DIAMOND))
                .save(recipeOutput);

        // 知识载体：纸居中 + 8个神秘粉尘环绕（有形状配方）
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ModItems.KNOWLEDGE_VESSEL.get())
                .pattern("DDD")
                .pattern("DPD")
                .pattern("DDD")
                .define('D', ModItems.MYSTIC_DUST.get())
                .define('P', Items.PAPER)
                .unlockedBy("has_mystic_dust", has(ModItems.MYSTIC_DUST.get()))
                .save(recipeOutput);

        // 黄水晶灵摆：1黄水晶碎片 + 1线（无形状配方）
        ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, ModItems.CITRINE_PENDULUM.get())
                .requires(ModItems.CITRINE_SHARD.get())
                .requires(Items.STRING)
                .unlockedBy("has_citrine_shard", has(ModItems.CITRINE_SHARD.get()))
                .save(recipeOutput);

        // 仪式祭坛：黑曜石-黑曜石-黑曜石 / 黑石-钻石-黑石 / 黑曜石-黑曜石-黑曜石
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ModBlocks.RITUAL_ALTAR.get())
                .pattern("OOO")
                .pattern("BDB")
                .pattern("OOO")
                .define('B', Items.BLACKSTONE)
                .define('D', Items.DIAMOND)
                .define('O', Items.OBSIDIAN)
                .unlockedBy("has_obsidian", has(Items.OBSIDIAN))
                .save(recipeOutput);

        super.buildRecipes(recipeOutput);
    }
}
