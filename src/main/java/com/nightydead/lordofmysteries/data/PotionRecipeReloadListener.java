package com.nightydead.lordofmysteries.data;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.mojang.serialization.JsonOps;
import com.nightydead.lordofmysteries.LordofMysteries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.AddReloadListenerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;

import java.util.HashMap;
import java.util.Map;

/**
 * 魔药配方数据包加载器
 * 从 data/<namespace>/lordofmysteries/potion_recipes/*.json 读取配方数据
 * 加载到静态 RecipeRegistry 中供 Tooltip 和右键事件使用
 */
@EventBusSubscriber(modid = LordofMysteries.MODID)
public class PotionRecipeReloadListener extends SimpleJsonResourceReloadListener {

    /** JSON 解析器（供父类定位与解析资源文件） */
    private static final Gson GSON = new GsonBuilder().create();
    /** 数据包内的配方目录（相对 data/<namespace>/） */
    private static final String FOLDER = "lordofmysteries/potion_recipes";

    /** 创建监听器，绑定 JSON 解析器与配方目录 */
    public PotionRecipeReloadListener() {
        super(GSON, FOLDER);
    }

    @SubscribeEvent
    public static void register(AddReloadListenerEvent event) {
        event.addListener(new PotionRecipeReloadListener());
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        // 内置服务器与客户端共用注册表，退出世界时清除该存档专属的数据包配方。
        PotionRecipeRegistry.resetToBuiltin();
    }

    /** 数据包重载回调：解析全部配方文件并写入静态注册表 */
    @Override
    protected void apply(Map<ResourceLocation, JsonElement> map, ResourceManager resourceManager, ProfilerFiller profiler) {
        LordofMysteries.LOGGER.info("[PotionRecipe] Loading {} potion recipe(s) from datapacks...", map.size());

        Map<String, PotionRecipeData> loaded = new HashMap<>();
        for (var entry : map.entrySet()) {
            ResourceLocation id = entry.getKey();
            JsonElement json = entry.getValue();
            try {
                PotionRecipeData data = PotionRecipeData.CODEC.parse(JsonOps.INSTANCE, json)
                        .resultOrPartial(err -> LordofMysteries.LOGGER.error("[PotionRecipe] Failed to parse {}: {}", id, err))
                        .orElse(null);
                if (data != null) {
                    String key = data.pathway() + ":" + data.sequence();
                    loaded.put(key, data);
                    LordofMysteries.LOGGER.debug("[PotionRecipe] Loaded recipe: {} ({}:{})",
                            id, data.pathway(), data.sequence());
                }
            } catch (Exception e) {
                LordofMysteries.LOGGER.error("[PotionRecipe] Error loading recipe from {}: {}", id, e.getMessage());
            }
        }

        PotionRecipeRegistry.setLoadedRecipes(loaded);
        LordofMysteries.LOGGER.info("[PotionRecipe] Successfully loaded {} potion recipes.", loaded.size());
    }

    /** 监听器名称（调试信息用） */
    @Override
    public String getName() {
        return "Potion Recipe Loader";
    }
}
