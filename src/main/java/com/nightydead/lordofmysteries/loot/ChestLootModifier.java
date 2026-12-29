package com.nightydead.lordofmysteries.loot;

import com.google.common.base.Suppliers;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.nightydead.lordofmysteries.data.ModDataComponents;
import com.nightydead.lordofmysteries.data.PotionRecipeData;
import com.nightydead.lordofmysteries.data.PotionRecipeRegistry;
import com.nightydead.lordofmysteries.item.ModItems;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.neoforged.neoforge.common.loot.IGlobalLootModifier;
import net.neoforged.neoforge.common.loot.LootModifier;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.function.Supplier;

/**
 * 箱子战利品修饰器 —— 在指定结构的箱子中概率掉落魔药配方
 * <p>
 * 按设定概率从所有途径中随机选取已加载的低序列配方。
 * 每个箱子最多注入 1 个配方（由 GLM 匹配机制保证：每个箱子战利品表只匹配一次）。
 */
public class ChestLootModifier extends LootModifier {

    /** Codec 编解码器：序列化/反序列化箱子战利品修饰器配置 */
    public static final Supplier<MapCodec<ChestLootModifier>> CODEC = Suppliers.memoize(() ->
            RecordCodecBuilder.mapCodec(inst -> codecStart(inst)
                    .and(Codec.FLOAT.fieldOf("chance").forGetter(m -> m.chance))
                    .apply(inst, ChestLootModifier::new)
            )
    );

    /** 配方掉落概率（0.0~1.0） */
    private final float chance;

    /**
     * 构造箱子战利品修饰器
     *
     * @param conditionsIn 战利品条件数组（通常为 loot_table_id 匹配）
     * @param chance       配方掉落概率
     */
    public ChestLootModifier(LootItemCondition[] conditionsIn, float chance) {
        super(conditionsIn);
        this.chance = chance;
    }

    /**
     * 应用掉落逻辑：概率抽取一个已加载的魔药配方并注入箱子战利品
     *
     * @param generatedLoot 原版已生成的战利品列表
     * @param context       战利品上下文
     * @return 追加配方纸后的战利品列表
     */
    @Override
    protected @NotNull ObjectArrayList<ItemStack> doApply(ObjectArrayList<ItemStack> generatedLoot, LootContext context) {
        if (context.getRandom().nextFloat() >= chance) return generatedLoot;
        List<PotionRecipeData> candidates = PotionRecipeRegistry.getAll().stream()
                .filter(PotionRecipeData::isDiscoverable).toList();
        if (candidates.isEmpty()) return generatedLoot;

        var paper = new ItemStack(ModItems.POTION_RECIPE.get());
        paper.set(ModDataComponents.RECIPE_DATA.get(), candidates.get(context.getRandom().nextInt(candidates.size())));
        generatedLoot.add(paper);
        return generatedLoot;
    }

    /** 返回该修饰器的注册序列化器 */
    @Override
    public @NotNull MapCodec<? extends IGlobalLootModifier> codec() {
        return CODEC.get();
    }
}
