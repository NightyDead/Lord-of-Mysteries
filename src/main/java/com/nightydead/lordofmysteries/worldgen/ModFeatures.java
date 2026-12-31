package com.nightydead.lordofmysteries.worldgen;

import com.nightydead.lordofmysteries.LordofMysteries;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModFeatures {
    public static final DeferredRegister<Feature<?>> FEATURES =
            DeferredRegister.create(Registries.FEATURE, LordofMysteries.MODID);

    static {
        FEATURES.register("assassin_habitat", AssassinHabitatFeature::new);
        FEATURES.register("blackstone_lake", BlackstoneLakeFeature::new);
    }

    private ModFeatures() {}
}
