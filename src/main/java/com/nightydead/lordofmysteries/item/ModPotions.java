package com.nightydead.lordofmysteries.item;

import com.nightydead.lordofmysteries.LordofMysteries;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.alchemy.Potion;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModPotions {
    private static final DeferredRegister<Potion> POTIONS =
            DeferredRegister.create(Registries.POTION, LordofMysteries.MODID);

    static {
        registerPotion("glowing", "glowing", MobEffects.GLOWING, 45);
        registerPotion("long_glowing", "glowing", MobEffects.GLOWING, 90);
        registerPotion("absorption", "absorption", MobEffects.ABSORPTION, 120);
        registerPotion("long_absorption", "absorption", MobEffects.ABSORPTION, 240);
    }

    private ModPotions() {}

    private static void registerPotion(String id, String baseName, Holder<MobEffect> effect, int seconds) {
        POTIONS.register(id, () -> new Potion(LordofMysteries.MODID + "." + baseName,
                new MobEffectInstance(effect, seconds * 20)));
    }

    public static void register(IEventBus eventBus) {
        POTIONS.register(eventBus);
    }
}
