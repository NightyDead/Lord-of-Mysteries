package com.nightydead.lordofmysteries.worldgen;

import com.nightydead.lordofmysteries.LordofMysteries;
import com.nightydead.lordofmysteries.data.Herb;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.biome.Biomes;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.EnumSet;
import java.util.Set;

@GameTestHolder(LordofMysteries.MODID)
@PrefixGameTestTemplate(false)
public final class CampGardenTests {
    @GameTest(template = "survival_empty")
    public static void campHerbContact(GameTestHelper test) {
        var level = test.getLevel();
        var pos = new BlockPos(2, 1, 2);
        var worldPos = test.absolutePos(pos);
        CampResidents.place(level, worldPos, worldPos.east());
        var residents = test.getEntities(EntityType.VILLAGER, pos, 3);
        test.assertTrue(residents.size() == 2, "营地应有行商与随队药师");
        var visitor = test.spawn(EntityType.VILLAGER, pos.south());
        for (Herb herb : Set.of(Herb.MANDRAKE_HERB, Herb.POISON_HEMLOCK_HERB)) {
            var plant = herb.plantBlock().defaultBlockState();
            for (var resident : residents) {
                plant.entityInside(level, worldPos, resident);
                test.assertTrue(!resident.hasEffect(MobEffects.POISON), "营地人员不应被药圃毒伤");
            }
            plant.entityInside(level, worldPos, visitor);
            test.assertTrue(visitor.hasEffect(MobEffects.POISON), "普通村民应保留草药触碰效果");
            visitor.removeEffect(MobEffects.POISON);
        }
        test.succeed();
    }

    @GameTest(template = "survival_empty")
    public static void campGarden(GameTestHelper test) {
        var access = test.getLevel().registryAccess();
        var features = access.registryOrThrow(Registries.PLACED_FEATURE);
        var biomes = access.registryOrThrow(Registries.BIOME);
        var plains = biomes.getOrThrow(Biomes.PLAINS);
        var forest = biomes.getOrThrow(Biomes.FOREST);
        var savanna = biomes.getOrThrow(Biomes.SAVANNA);
        var desert = biomes.getOrThrow(Biomes.DESERT);
        var seen = EnumSet.noneOf(Herb.class);
        for (int seed = 0; seed < 64; seed++) {
            var random = RandomSource.create(seed);
            var mixed = CaravanCampPiece.gardenHerbs(features, Set.of(plains, forest), random);
            test.assertTrue(mixed.size() == 2 && mixed.getFirst() != mixed.getLast(), "混合群系的两行草药应不同");
            test.assertTrue(mixed.equals(CaravanCampPiece.gardenHerbs(features, Set.of(forest, plains),
                    RandomSource.create(seed))), "相同种子不应受群系取样顺序影响");
            seen.addAll(mixed);
            var local = CaravanCampPiece.gardenHerbs(features, Set.of(plains), random);
            test.assertTrue(Set.copyOf(local).equals(Set.of(Herb.BUTTERCUP, Herb.BLACK_EDGED_SUNFLOWER)),
                    "平原应种毛茛和黑边太阳花");
            var single = CaravanCampPiece.gardenHerbs(features, Set.of(savanna), random);
            test.assertTrue(Set.copyOf(single).size() == 2 && single.contains(Herb.DRAGON_BLOOD_HERB),
                    "热带草原应保留龙血草，并补足另一种草药");
            var fallback = CaravanCampPiece.gardenHerbs(features, Set.of(desert), random);
            test.assertTrue(Set.copyOf(fallback).size() == 2, "沙漠也应种植两种草药");
        }
        test.assertTrue(seen.equals(EnumSet.of(Herb.BUTTERCUP, Herb.BLACK_EDGED_SUNFLOWER,
                Herb.MANDRAKE_HERB, Herb.SHADOW_POISON_FLOWER)), "交界处应从两种群系的草药中随机选取");
        test.succeed();
    }
}
