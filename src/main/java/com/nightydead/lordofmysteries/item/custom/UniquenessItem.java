package com.nightydead.lordofmysteries.item.custom;

import com.nightydead.lordofmysteries.data.ModDataComponents;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;

/** 唯一性有途径，没有序列号，不能当作普通特性吞服或替代主材。 */
public final class UniquenessItem extends Item {
    public UniquenessItem(String pathway) {
        super(new Properties().stacksTo(1).fireResistant().rarity(Rarity.EPIC)
                .component(ModDataComponents.PATHWAY.get(), pathway));
    }
}
