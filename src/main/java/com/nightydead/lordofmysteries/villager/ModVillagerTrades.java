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

    /**
     * 每次新报价仅按牧师等级筛选序列，途径独立抽取。已有交易由原版保留。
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

            List<PotionRecipeData> candidates = new ArrayList<>();
            for (PotionRecipeData recipe : PotionRecipeRegistry.getAll()) {
                if (recipe.isDiscoverable() && recipe.sequence() == sequence) candidates.add(recipe);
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
