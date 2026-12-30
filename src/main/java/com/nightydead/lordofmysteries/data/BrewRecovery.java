package com.nightydead.lordofmysteries.data;

import com.nightydead.lordofmysteries.item.ModItems;
import com.nightydead.lordofmysteries.item.custom.CharacteristicItem;
import com.nightydead.lordofmysteries.item.custom.MainMaterialItem;
import com.nightydead.lordofmysteries.item.custom.ModPotionItem;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Supplier;

/** 失败调制、重新入锅和祭坛分离共用同一套物品身份校验。数量和先后由列表保留。 */
public final class BrewRecovery {
    private BrewRecovery() {}

    // 旧版失败物品只保留了显示名。仅识别当时发布过的原名，不依赖当前客户端语言。
    private static final Map<String, Supplier<? extends Item>> LEGACY_NAMES = Map.ofEntries(
            Map.entry("拉瓦章鱼血液", ModItems.LAVA_OCTOPUS_BLOOD),
            Map.entry("Lava Octopus Blood", ModItems.LAVA_OCTOPUS_BLOOD),
            Map.entry("星水晶", ModItems.STAR_CRYSTAL),
            Map.entry("Star Crystal", ModItems.STAR_CRYSTAL),
            Map.entry("成年霍纳奇斯灰山羊独角结晶", ModItems.ADULT_HORNACIS_GRAY_GOAT_UNICORN_CRYSTAL),
            Map.entry("Adult Hornacis Gray Goat Unicorn Crystal", ModItems.ADULT_HORNACIS_GRAY_GOAT_UNICORN_CRYSTAL),
            Map.entry("完整的人脸玫瑰", ModItems.COMPLETE_HUMAN_FACE_ROSE),
            Map.entry("Complete Human-Face Rose", ModItems.COMPLETE_HUMAN_FACE_ROSE),
            Map.entry("蛇身怪鸟的黑羽", ModItems.SERPENT_BIRD_BLACK_FEATHER),
            Map.entry("Serpent Bird's Black Feather", ModItems.SERPENT_BIRD_BLACK_FEATHER),
            Map.entry("阴影毒花的根须", ModItems.SHADOW_POISON_FLOWER_ROOT),
            Map.entry("Shadow Poison Flower Root", ModItems.SHADOW_POISON_FLOWER_ROOT)
    );

    public static boolean hasResidue(ItemStack stack) {
        return stack.has(ModDataComponents.BREW_RESIDUE.get())
                || Boolean.TRUE.equals(stack.get(ModDataComponents.FAILED_BREW_MARKER.get()));
    }

    public static Item characteristic(String key) {
        int colon = key.indexOf(':');
        if (colon <= 0 || colon != key.length() - 2) return null;
        int sequence = key.charAt(colon + 1) - '0';
        if (sequence < 1 || sequence > 9) return null;
        return ModItems.getPureCharacteristic(key.substring(0, colon), sequence);
    }

    /** 旧混合记录中的 fool:8 既可能是特性，也可能是改名的主材，不能据此生成特性。 */
    public static List<Item> unpack(ItemStack stack) {
        var ids = stack.get(ModDataComponents.BREW_RESIDUE.get());
        List<Item> result = new ArrayList<>();
        if (ids != null) {
            for (ResourceLocation id : ids) {
                Item item = BuiltInRegistries.ITEM.get(id);
                if (!(item instanceof MainMaterialItem || item instanceof CharacteristicItem)
                        || item == ModItems.AGGREGATED_CHARACTERISTIC.get()) return List.of();
                result.add(item);
            }
        } else {
            boolean legacy = hasResidue(stack);
            for (String key : stack.getOrDefault(ModDataComponents.AGGREGATED_FEATURES.get(), List.<String>of())) {
                if (legacy && !LEGACY_NAMES.containsKey(key)) return List.of();
                Item item = legacy ? LEGACY_NAMES.get(key).get() : characteristic(key);
                if (item == null) return List.of();
                result.add(item);
            }
        }
        return result;
    }

    /** 无法识别或超出同步上限时拒绝本次调制，不能截断聚合物。 */
    public static Optional<ItemStack> collect(List<ItemStack> inputs) {
        List<Item> entries = new ArrayList<>();
        for (ItemStack input : inputs) {
            if (input.is(ModItems.AGGREGATED_CHARACTERISTIC.get())) {
                var nested = unpack(input);
                if (nested.isEmpty()) return Optional.empty();
                entries.addAll(nested);
            } else if (input.getItem() instanceof ModPotionItem) {
                // 老存档允许投入成品魔药，按魔药碎裂规则回收一份对应特性。
                ItemStack original = input.getItem().getDefaultInstance();
                var pathway = original.get(ModDataComponents.PATHWAY.get());
                var sequence = original.get(ModDataComponents.SEQUENCE.get());
                if (pathway == null || sequence == null) return Optional.empty();
                Item pure = ModItems.getPureCharacteristic(pathway, sequence);
                if (pure == null) return Optional.empty();
                entries.add(pure);
            } else if (input.getItem() instanceof MainMaterialItem || input.getItem() instanceof CharacteristicItem) {
                entries.add(input.getItem());
            }
            if (entries.size() > ModDataComponents.MAX_AGGREGATED_FEATURES) return Optional.empty();
        }
        return Optional.of(pack(entries));
    }

    public static ItemStack pack(List<Item> items) {
        if (items.isEmpty()) return ItemStack.EMPTY;
        var stack = new ItemStack(ModItems.AGGREGATED_CHARACTERISTIC.get());
        if (items.stream().anyMatch(MainMaterialItem.class::isInstance)) {
            stack.set(ModDataComponents.BREW_RESIDUE.get(), items.stream().map(BuiltInRegistries.ITEM::getKey).toList());
        } else {
            stack.set(ModDataComponents.AGGREGATED_FEATURES.get(), items.stream().map(item -> {
                var pure = item.getDefaultInstance();
                return pure.get(ModDataComponents.PATHWAY.get()) + ":" + pure.get(ModDataComponents.SEQUENCE.get());
            }).toList());
        }
        return stack;
    }
}
