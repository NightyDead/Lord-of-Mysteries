package com.nightydead.lordofmysteries.data;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import com.nightydead.lordofmysteries.LordofMysteries;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 魔药配方注册表（运行时缓存）
 * 由类路径加载器或数据包重载填充，提供通过 pathway:sequence 键查找完整配方数据的能力
 */
public class PotionRecipeRegistry {

    /** pathway:sequence → 完整配方数据 */
    private static volatile Map<String, PotionRecipeData> recipes = Map.of();
    private static Map<String, PotionRecipeData> builtinRecipes = Map.of();

    /** 由数据包重载监听器调用，更新已加载的配方数据 */
    public static void setLoadedRecipes(Map<String, PotionRecipeData> loaded) {
        recipes = Map.copyOf(loaded);
    }

    static void resetToBuiltin() {
        recipes = builtinRecipes;
    }

    /**
     * 从类路径加载内置魔药配方 JSON 文件
     * 扫描 data/lordofmysteries/lordofmysteries/potion_recipes/ 目录
     */
    public static void loadBuiltin() {
        if (!builtinRecipes.isEmpty()) return;

        Map<String, PotionRecipeData> builtin = new HashMap<>();
        // 手动列出所有内置配方文件
        String[] builtinFiles = {"fool_9", "fool_8", "demoness_9"};
        for (String fileName : builtinFiles) {
            String path = "/data/lordofmysteries/lordofmysteries/potion_recipes/" + fileName + ".json";
            try (var in = PotionRecipeRegistry.class.getResourceAsStream(path)) {
                if (in == null) {
                    LordofMysteries.LOGGER.warn("[PotionRecipe] Builtin recipe not found: {}", path);
                    continue;
                }
                JsonElement json = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8));
                PotionRecipeData data = PotionRecipeData.CODEC.parse(JsonOps.INSTANCE, json)
                        .resultOrPartial(err -> LordofMysteries.LOGGER.error("[PotionRecipe] Parse error {}: {}", fileName, err))
                        .orElse(null);
                if (data != null) {
                    String key = data.pathway() + ":" + data.sequence();
                    builtin.put(key, data);
                    LordofMysteries.LOGGER.info("[PotionRecipe] Loaded builtin recipe: {}:{}", data.pathway(), data.sequence());
                }
            } catch (Exception e) {
                LordofMysteries.LOGGER.error("[PotionRecipe] Failed to load builtin {}: {}", fileName, e.getMessage());
            }
        }
        builtinRecipes = Map.copyOf(builtin);
        resetToBuiltin();
        LordofMysteries.LOGGER.info("[PotionRecipe] Loaded {} builtin potion recipes.", builtin.size());
    }

    /**
     * 根据途径和序列查找已加载的完整配方数据
     *
     * @param pathway  途径 ID
     * @param sequence 序列号
     * @return 完整配方数据，未加载则返回 null
     */
    public static PotionRecipeData get(String pathway, int sequence) {
        return recipes.get(pathway + ":" + sequence);
    }

    /** 按配方内容筛选交易时，无需拼接、拆分注册键。 */
    public static Collection<PotionRecipeData> getAll() {
        return Collections.unmodifiableCollection(recipes.values());
    }

    /** 获取已加载的配方总数 */
    public static int size() {
        return recipes.size();
    }

    /** 获取所有已加载配方的 key 快照（格式 "pathway:sequence"），供随机选择等场景使用 */
    public static List<String> getAllKeys() {
        return new ArrayList<>(recipes.keySet());
    }
}
