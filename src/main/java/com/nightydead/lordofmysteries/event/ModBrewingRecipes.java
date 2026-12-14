package com.nightydead.lordofmysteries.event;

import com.google.gson.Gson;
import com.google.gson.annotations.SerializedName;
import com.google.gson.reflect.TypeToken;
import com.nightydead.lordofmysteries.LordofMysteries;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraft.world.item.alchemy.PotionBrewing;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.crafting.Ingredient;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.crafting.DataComponentIngredient;
import net.neoforged.neoforge.event.brewing.RegisterBrewingRecipesEvent;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;

/**
 * 酿造台配方注册 —— 数据驱动版本
 * <p>
 * 配方定义在 {@code data/lordofmysteries/lordofmysteries/brewing_recipes.json} 中，
 * 添加新配方只需在该 JSON 文件中追加条目，无需修改此 Java 文件，无需重编译。
 */
@EventBusSubscriber(modid = LordofMysteries.MODID)
public class ModBrewingRecipes {

    /** JSON 解析器 */
    private static final Gson GSON = new Gson();
    /** 配方 JSON 在 jar 内的资源路径 */
    private static final String RECIPES_PATH = "/data/lordofmysteries/lordofmysteries/brewing_recipes.json";

    /**
     * 从 bundled JSON 读取配方并注册到酿造台
     */
    @SubscribeEvent
    public static void registerBrewingRecipes(RegisterBrewingRecipesEvent event) {
        var builder = event.getBuilder();

        List<BrewingRecipeEntry> entries;
        try (var in = ModBrewingRecipes.class.getResourceAsStream(RECIPES_PATH)) {
            if (in == null) {
                LordofMysteries.LOGGER.warn("[Brewing] Recipe file not found: {}", RECIPES_PATH);
                return;
            }
            entries = GSON.fromJson(
                    new InputStreamReader(in, StandardCharsets.UTF_8),
                    new TypeToken<List<BrewingRecipeEntry>>() {}.getType()
            );
        } catch (Exception e) {
            LordofMysteries.LOGGER.error("[Brewing] Failed to load brewing recipes: {}", e.getMessage());
            return;
        }

        if (entries == null || entries.isEmpty()) {
            LordofMysteries.LOGGER.warn("[Brewing] No brewing recipes defined.");
            return;
        }

        for (BrewingRecipeEntry entry : entries) {
            try {
                registerRecipe(builder, entry);
            } catch (RuntimeException e) {
                LordofMysteries.LOGGER.error("[Brewing] Failed to register recipe {}: {}", entry, e.getMessage());
            }
        }
    }

    private static void registerRecipe(PotionBrewing.Builder builder, BrewingRecipeEntry entry) {
        if ((entry.outputPotion() == null) == (entry.outputItem() == null)) {
            throw new IllegalArgumentException("Specify either output_potion or output_item");
        }
        Holder<Potion> base = resolve(BuiltInRegistries.POTION, entry.base());
        Item[] ingredients = entry.ingredients().stream()
                .map(id -> resolve(BuiltInRegistries.ITEM, id).value())
                .toArray(Item[]::new);
        if (ingredients.length == 0) {
            throw new IllegalArgumentException("Missing brewing ingredients");
        }

        if (entry.outputPotion() != null) {
            Holder<Potion> result = resolve(BuiltInRegistries.POTION, entry.outputPotion());
            for (Item ingredient : ingredients) {
                builder.addMix(base, ingredient, result);
            }
        } else {
            // 析取汁液只接收普通水瓶，粗制药水则参与原版药水酿造。
            Ingredient input = DataComponentIngredient.of(false, DataComponents.POTION_CONTENTS,
                    new PotionContents(base), Items.POTION);
            Item output = resolve(BuiltInRegistries.ITEM, entry.outputItem()).value();
            builder.addRecipe(input, Ingredient.of(ingredients), new ItemStack(output));
        }
    }

    private static <T> Holder<T> resolve(Registry<T> registry, String id) {
        return registry.getHolder(ResourceLocation.parse(id))
                .orElseThrow(() -> new IllegalArgumentException("Unknown " + registry.key().location() + ": " + id));
    }

    private record BrewingRecipeEntry(
            String base,
            List<String> ingredients,
            @SerializedName("output_potion") String outputPotion,
            @SerializedName("output_item") String outputItem) {}
}
