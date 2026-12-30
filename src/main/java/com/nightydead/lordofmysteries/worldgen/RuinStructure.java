package com.nightydead.lordofmysteries.worldgen;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.nightydead.lordofmysteries.LordofMysteries;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.Optional;
import java.util.function.Supplier;

/** 单区块的地表遗迹。定位、结构地图与新区块生成共用同一套选址规则。 */
public final class RuinStructure extends Structure {
    private static final DeferredRegister<StructureType<?>> TYPES =
            DeferredRegister.create(Registries.STRUCTURE_TYPE, LordofMysteries.MODID);
    private static final DeferredRegister<StructurePieceType> PIECES =
            DeferredRegister.create(Registries.STRUCTURE_PIECE, LordofMysteries.MODID);
    private static final MapCodec<RuinStructure> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            settingsCodec(instance), Codec.BOOL.fieldOf("observatory").forGetter(s -> s.observatory)
    ).apply(instance, RuinStructure::new));
    private static final Supplier<StructureType<RuinStructure>> TYPE = TYPES.register("surface_ruin", () -> () -> CODEC);
    static final Supplier<StructurePieceType> PIECE = PIECES.register("surface_ruin",
            () -> (StructurePieceType.ContextlessType) RuinPiece::new);

    private final boolean observatory;

    private RuinStructure(StructureSettings settings, boolean observatory) {
        super(settings);
        this.observatory = observatory;
    }

    public static void register(IEventBus bus) {
        TYPES.register(bus);
        PIECES.register(bus);
    }

    @Override
    public StructureType<?> type() {
        return TYPE.get();
    }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
        int x = context.chunkPos().getMiddleBlockX();
        int z = context.chunkPos().getMiddleBlockZ();
        int low = surface(context, x, z);
        int high = low;
        for (int dx = -5; dx <= 5; dx += 10) {
            for (int dz = -5; dz <= 5; dz += 10) {
                int y = surface(context, x + dx, z + dz);
                low = Math.min(low, y);
                high = Math.max(high, y);
            }
        }
        if (low < context.chunkGenerator().getSeaLevel() - 1 || high - low > 3
                || high + 13 >= context.heightAccessor().getMaxBuildHeight()) return Optional.empty();

        BlockPos floor = new BlockPos(x, (low + high + 1) >> 1, z);
        return Optional.of(new GenerationStub(floor, builder ->
                builder.addPiece(new RuinPiece(floor, context.random(), observatory))));
    }

    private static int surface(GenerationContext context, int x, int z) {
        return context.chunkGenerator().getFirstOccupiedHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG,
                context.heightAccessor(), context.randomState());
    }
}
