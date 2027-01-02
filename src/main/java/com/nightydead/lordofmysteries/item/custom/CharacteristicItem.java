package com.nightydead.lordofmysteries.item.custom;

import com.nightydead.lordofmysteries.LordofMysteries;
import com.nightydead.lordofmysteries.data.ModDataComponents;
import com.nightydead.lordofmysteries.data.BrewRecovery;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import java.util.List;

/**
 * 非凡特性物品类
 * 承载不灭定律的非凡基因载体，允许生吞，提供完整的非凡聚合Tooltip渲染
 */
public class CharacteristicItem extends Item {

    /**
     * 提供一个接收自定义 Properties 的构造函数，供 ModItems 注册时动态注入组件
     */
    public CharacteristicItem(Item.Properties customProperties) {
        super(customProperties);
    }

    /**
     * 显式保留无参构造函数，并赋予标准的非凡特性基础属性
     */
    public CharacteristicItem() {
        super(createDefaultProperties());
    }

    /**
     * 创建非凡特性的默认属性
     * 纯净特性和聚合物均按原版规则比较物品及全部组件，每组最多 64 份。
     *
     * @return 配置好的物品属性
     */
    public static Properties createDefaultProperties() {
        return new Item.Properties()
                .stacksTo(64)
                .fireResistant()
                .rarity(Rarity.UNCOMMON)
                .food(new FoodProperties.Builder()
                        .nutrition(1)
                        .alwaysEdible()
                        .saturationModifier(0.1f)
                        .effect(() -> new MobEffectInstance(MobEffects.WEAKNESS, 400, 0), 1.0F)
                        .effect(() -> new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 400, 0), 1.0F)
                        .build()
                );
    }

    /** 非凡特性始终显示附魔光芒效果 */
    @Override
    public boolean isFoil(ItemStack stack) { return true; }

    /**
     * 添加物品悬停提示文本
     * 显示特性所属途径、序列信息，以及聚合特性的历史记录列表
     * 失败酿造产物显示"魔药主材"标签而非途径/序列
     */
    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltipComponents, TooltipFlag tooltipFlag) {
        if (BrewRecovery.hasResidue(stack)) {
            tooltipComponents.add(Component.translatable("tooltip.lordofmysteries.characteristic.failed_brew_title")
                    .withStyle(ChatFormatting.RED, ChatFormatting.BOLD));
            var entries = BrewRecovery.unpack(stack);
            for (var item : entries) {
                tooltipComponents.add(Component.literal("• ").append(item.getDescription()).withStyle(ChatFormatting.GRAY));
            }
            tooltipComponents.add(Component.translatable(entries.isEmpty()
                    ? "message.lordofmysteries.ritual.separate_failed"
                    : "message.lordofmysteries.cauldron.separate_first").withStyle(ChatFormatting.YELLOW));
            super.appendHoverText(stack, context, tooltipComponents, tooltipFlag);
            return;
        }

        // 正常非凡特性的 Tooltip 逻辑
        String pathway = stack.get(ModDataComponents.PATHWAY.get());
        Integer seq = stack.get(ModDataComponents.SEQUENCE.get());

        if (pathway != null && seq != null) {
            String pathKey = "pathway." + LordofMysteries.MODID + "." + pathway.toLowerCase();
            tooltipComponents.add(Component.translatable("tooltip.lordofmysteries.characteristic.info", Component.translatable(pathKey), seq).withStyle(ChatFormatting.GOLD));
        }

        List<String> history = stack.get(ModDataComponents.AGGREGATED_FEATURES.get());
        if (history != null && !history.isEmpty()) {
            tooltipComponents.add(Component.translatable("tooltip.lordofmysteries.characteristic.aggregated_title").withStyle(ChatFormatting.DARK_PURPLE));
            for (String record : history) {
                var item = BrewRecovery.characteristic(record);
                if (item != null) tooltipComponents.add(Component.literal("• ")
                        .append(item.getDescription()).withStyle(ChatFormatting.GRAY));
            }
            // 直接吞服会失控，创造模式也保留这一风险。
            tooltipComponents.add(Component.translatable("tooltip.lordofmysteries.characteristic.aggregated_warning")
                    .withStyle(ChatFormatting.RED));
        }

        tooltipComponents.add(Component.translatable("tooltip.lordofmysteries.characteristic.law").withStyle(ChatFormatting.DARK_PURPLE, ChatFormatting.ITALIC));
        super.appendHoverText(stack, context, tooltipComponents, tooltipFlag);
    }
}
