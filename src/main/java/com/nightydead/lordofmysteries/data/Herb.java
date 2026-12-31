package com.nightydead.lordofmysteries.data;

import com.google.common.base.Suppliers;
import com.nightydead.lordofmysteries.block.ModBlocks;
import com.nightydead.lordofmysteries.item.ModItems;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;
import org.jetbrains.annotations.Nullable;

import java.util.IdentityHashMap;
import java.util.Map;
import java.util.function.Supplier;

/** 知识之书和药师小屋共用的草药表，每种植株及其加工品对应一条记录。 */
public enum Herb implements StringRepresentable {
    NIGHT_PERFUME_HERB(ModBlocks.NIGHT_PERFUME_HERB, ModItems.NIGHT_PERFUME_JUICE),
    GOLD_MINT_HERB(ModBlocks.GOLD_MINT_HERB, ModItems.GOLD_MINT_LEAF),
    POISON_HEMLOCK_HERB(ModBlocks.POISON_HEMLOCK_HERB, ModItems.POISON_HEMLOCK_JUICE),
    DRAGON_BLOOD_HERB(ModBlocks.DRAGON_BLOOD_HERB, ModItems.DRAGON_BLOOD_POWDER),
    MANDRAKE_HERB(ModBlocks.MANDRAKE_HERB, ModItems.MANDRAKE_JUICE),
    BLACK_EDGED_SUNFLOWER(ModBlocks.BLACK_EDGED_SUNFLOWER, ModItems.BLACK_EDGED_SUNFLOWER_POWDER),
    GOLDEN_CLOAK_GRASS(ModBlocks.GOLDEN_CLOAK_GRASS, ModItems.GOLDEN_CLOAK_GRASS_POWDER),
    BUTTERCUP(ModBlocks.BUTTERCUP, ModItems.BUTTERCUP_OIL),
    SHADOW_POISON_FLOWER(ModBlocks.SHADOW_POISON_FLOWER, ModItems.SHADOW_POISON_FLOWER_PETALS);

    // 配方和存档编解码器会在物品注册之前初始化，首次查询时再构建索引。
    private static final Supplier<Map<Item, Herb>> BY_ITEM = Suppliers.memoize(() -> {
        var index = new IdentityHashMap<Item, Herb>();
        for (Herb herb : values()) {
            index.put(herb.plant(), herb);
            index.put(herb.product(), herb);
        }
        index.put(ModItems.SHADOW_POISON_FLOWER_ROOT.get(), SHADOW_POISON_FLOWER);
        return index;
    });

    private final DeferredBlock<?> plant;
    private final DeferredItem<Item> product;

    Herb(DeferredBlock<?> plant, DeferredItem<Item> product) {
        this.plant = plant;
        this.product = product;
    }

    public String id() {
        return plant.getId().getPath();
    }

    @Override
    public String getSerializedName() {
        return id();
    }

    public Item plant() {
        return plant.asItem();
    }

    public Block plantBlock() {
        return plant.get();
    }

    public Item product() {
        return product.get();
    }

    public boolean isProduct(String materialId) {
        return product.getId().getPath().equals("auxiliary_material/" + materialId);
    }

    @Nullable
    public static Herb from(ItemStack stack) {
        return stack.isEmpty() ? null : BY_ITEM.get().get(stack.getItem());
    }
}
