package com.nightydead.lordofmysteries.villager;

import com.nightydead.lordofmysteries.data.ModDataComponents;
import com.nightydead.lordofmysteries.data.PotionRecipeData;
import com.nightydead.lordofmysteries.data.PotionRecipeRegistry;
import com.nightydead.lordofmysteries.item.ModItems;
import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.entity.npc.VillagerTrades;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;
import net.neoforged.neoforge.event.village.WandererTradesEvent;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Set;

/**
 * 牧师村民交易注册类
 * 为原版牧师（Cleric）添加魔药配方纸交易
 * 配方从 PotionRecipeRegistry 动态读取，后续新增配方 JSON 会自动纳入交易池
 */
public class ModVillagerTrades {

    /** 旧区块不补生成采集点。为流浪商人的稀有货池增加一个限购的主材货位。 */
    public static void onWandererTrades(WandererTradesEvent event) {
        event.getRareTrades().add((trader, random) -> {
            boolean feather = random.nextBoolean();
            var material = feather ? ModItems.SERPENT_BIRD_BLACK_FEATHER : ModItems.SHADOW_POISON_FLOWER_ROOT;
            return new MerchantOffer(new ItemCost(Items.EMERALD, feather ? 16 : 12),
                    new ItemStack(material.get()), 1, 0, 0.05F);
        });
    }

    // 仅用于牧师的配方来源。永暗与灾祸五途径相邻，交易分组不影响玩家晋升。
    private static final List<Set<String>> RECIPE_GROUPS = List.of(
            Set.of("fool", "error", "door"),
            Set.of("visionary", "hanged_man", "tyrant", "sun", "white_tower"),
            Set.of("hermit", "paragon"),
            Set.of("darkness", "death", "twilight_giant", "red_priest", "demoness"),
            Set.of("abyss", "chained"),
            Set.of("moon", "mother"),
            Set.of("justiciar", "black_emperor"),
            Set.of("wheel_of_fortune")
    );

    private static Set<String> recipeGroup(String pathway) {
        for (var group : RECIPE_GROUPS) {
            if (group.contains(pathway)) return group;
        }
        // 未定义相邻关系的自定义途径仅与自身匹配。
        return Set.of(pathway);
    }

    /**
     * 牧师生成新交易时，按职业等级和已有配方筛选候选项。
     *
     * @param sequence 出售配方对应的序列号
     * @param price    出售价格（绿宝石数量）
     * @param maxUses  交易可用次数
     * @param xp       交易提供的经验值
     */
    private record RecipeTradeListing(int sequence, int price, int maxUses, int xp) implements VillagerTrades.ItemListing {

        @Override
        public @Nullable MerchantOffer getOffer(Entity entity, RandomSource random) {
            if (!(entity instanceof AbstractVillager villager) || villager.level().isClientSide) return null;

            // 原版会保存交易列表，售罄、补货和重进世界均保留首张配方的途径。
            Set<String> allowed = null;
            for (MerchantOffer offer : villager.getOffers()) {
                ItemStack result = offer.getResult();
                if (!result.is(ModItems.POTION_RECIPE.get())) continue;
                PotionRecipeData known = result.get(ModDataComponents.RECIPE_DATA.get());
                if (known == null || known.pathway().isBlank()) continue;
                if (allowed == null) {
                    allowed = recipeGroup(known.pathway());
                } else if (!allowed.contains(known.pathway())) {
                    // 旧存档中已有互不相邻的报价时，保留原交易并停止追加配方。
                    return null;
                }
            }

            List<PotionRecipeData> candidates = new ArrayList<>();
            for (PotionRecipeData recipe : PotionRecipeRegistry.getAll()) {
                if (recipe.sequence() != sequence || recipe.pathway().isBlank()) continue;
                if (allowed == null || allowed.contains(recipe.pathway())) candidates.add(recipe);
            }
            if (candidates.isEmpty()) return null;

            PotionRecipeData data = candidates.get(random.nextInt(candidates.size()));
            ItemStack recipeStack = new ItemStack(ModItems.POTION_RECIPE.get(), 1);
            recipeStack.set(ModDataComponents.RECIPE_DATA.get(), data);
            return new MerchantOffer(new ItemCost(Items.EMERALD, price), recipeStack, maxUses, xp, 0.05f);
        }
    }

    /**
     * 向原版牧师注册魔药配方交易（按职业等级从低到高）
     * 新手牧师出售序列 9 配方，学徒牧师出售序列 8 配方，熟练牧师出售序列 7 配方
     * 注：1.21.1 中 VillagerTrades.TRADES 按职业 → 等级（1-5）两级分组，值为 ItemListing 数组
     */
    public static void register() {
        addTrade(1, new RecipeTradeListing(9, 10, 12, 8));
        addTrade(2, new RecipeTradeListing(8, 20, 12, 10));
        addTrade(3, new RecipeTradeListing(7, 30, 12, 12));
    }

    /**
     * 将自定义交易追加到牧师指定职业等级的现有交易数组末尾
     *
     * @param level   职业等级（1-5）
     * @param listing 新增的交易条目
     */
    private static void addTrade(int level, VillagerTrades.ItemListing listing) {
        Int2ObjectMap<VillagerTrades.ItemListing[]> levelTrades = VillagerTrades.TRADES.get(VillagerProfession.CLERIC);
        if (levelTrades == null) {
            return;
        }
        VillagerTrades.ItemListing[] oldListings = levelTrades.get(level);
        if (oldListings == null) {
            return;
        }
        VillagerTrades.ItemListing[] newListings = Arrays.copyOf(oldListings, oldListings.length + 1);
        newListings[oldListings.length] = listing;
        levelTrades.put(level, newListings);
    }
}
