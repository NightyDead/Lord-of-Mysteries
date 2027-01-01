package com.nightydead.lordofmysteries.worldgen;

import com.nightydead.lordofmysteries.LordofMysteries;
import com.nightydead.lordofmysteries.block.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.RandomizableContainer;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.BarrelBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraft.world.level.storage.loot.LootTable;

/** 两顶帐篷背靠营地后沿，门前的两条小径绕过信号篝火。 */
final class CaravanCampPiece extends StructurePiece {
    private static final ResourceKey<LootTable> SUPPLIES = ResourceKey.create(Registries.LOOT_TABLE,
            ResourceLocation.fromNamespaceAndPath(LordofMysteries.MODID, "chests/caravan_camp"));
    private final long seed;
    private boolean placed;

    CaravanCampPiece(BlockPos center, RandomSource random) {
        super(RuinStructure.CAMP_PIECE.get(), 0, new BoundingBox(center.getX() - 6, center.getY(), center.getZ() - 6,
                center.getX() + 6, center.getY() + 6, center.getZ() + 6));
        setOrientation(getRandomHorizontalDirection(random));
        seed = random.nextLong();
    }

    CaravanCampPiece(CompoundTag tag) {
        super(RuinStructure.CAMP_PIECE.get(), tag);
        seed = tag.getLong("CampSeed");
        placed = tag.getBoolean("Placed");
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
        tag.putLong("CampSeed", seed);
        tag.putBoolean("Placed", placed);
    }

    @Override
    public void postProcess(WorldGenLevel level, StructureManager structures, ChunkGenerator generator,
                            RandomSource random, BoundingBox box, ChunkPos chunk, BlockPos origin) {
        if (placed || !box.isInside(boundingBox.getCenter())) return;
        Site site = new Site(level, box);
        site.ground();
        site.tent(2, Blocks.RED_WOOL, Blocks.RED_CARPET);
        site.tent(10, Blocks.CYAN_WOOL, Blocks.CYAN_CARPET);
        site.courtyard();
        site.stalls();
        CampResidents.place(level, getWorldPos(2, 1, 7), getWorldPos(10, 1, 7));
        placed = true;
    }

    private final class Site {
        private final WorldGenLevel level;
        private final BoundingBox box;
        private final RandomSource random = RandomSource.create(seed);

        Site(WorldGenLevel level, BoundingBox box) {
            this.level = level;
            this.box = box;
        }

        private void put(int x, int y, int z, Block block) {
            placeBlock(level, block.defaultBlockState(), x, y, z, box);
        }

        private void ground() {
            for (int x = 0; x <= 12; x++) {
                for (int z = 0; z <= 12; z++) {
                    int side = Math.abs(x - 6);
                    boolean tent = z >= 5 && z <= 11 && side >= 2;
                    if (!tent && (z == 0 && side > 1 || side > 5 || z >= 10 && side < 2 || z == 12)) continue;
                    generateAirBox(level, box, x, 1, z, x, tent || x == 6 && z == 4 ? 6 : 4, z);
                    Block floor = tent ? Blocks.SPRUCE_PLANKS
                            : random.nextInt(4) == 0 ? Blocks.GRAVEL : Blocks.COARSE_DIRT;
                    // 只处理营地脚下的缓坡，不向深处的洞穴无限延伸。
                    for (int y = -1; y >= -4 && isReplaceableByStructures(getBlock(level, x, y, z, box)); y--) {
                        put(x, y, z, Blocks.DIRT);
                    }
                    put(x, 0, z, floor);
                }
            }
        }

        private void tent(int middle, Block canvas, Block rug) {
            // 帐篷的横截面向上逐级收窄，门口留出三格宽、两格高的净空。
            for (int z = 5; z <= 11; z++) {
                Block stripe = z == 6 || z == 10 ? Blocks.WHITE_WOOL : canvas;
                for (int sign : new int[]{-1, 1}) {
                    int side = middle + sign * 2;
                    Block wall = z == 5 || z == 11 ? Blocks.STRIPPED_SPRUCE_LOG : stripe;
                    put(side, 1, z, wall);
                    put(side, 2, z, wall);
                    put(middle + sign, 3, z, stripe);
                }
                put(middle, 4, z, stripe);
            }
            for (int x = middle - 1; x <= middle + 1; x++) {
                put(x, 1, 11, canvas);
                put(x, 2, 11, Blocks.WHITE_WOOL);
                put(x, 3, 11, canvas);
                put(x, 1, 9, rug);
            }
            placeBlock(level, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true),
                    middle, 3, 5, box);
            put(middle, 1, 10, Blocks.WHITE_CARPET);
            put(middle + 1, 1, 10, Blocks.BARREL);
        }

        private void courtyard() {
            for (int side : new int[]{1, 8}) {
                for (int x : new int[]{side, side + 3}) {
                    put(x, 1, 1, Blocks.STRIPPED_SPRUCE_LOG);
                    put(x, 2, 1, Blocks.SPRUCE_FENCE);
                    put(x, 3, 1, Blocks.LANTERN);
                }
                for (int x = side + 1; x < side + 3; x++) {
                    placeBlock(level, Blocks.CHAIN.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.X),
                            x, 2, 1, box);
                }
            }
            put(6, 0, 4, Blocks.HAY_BLOCK);
            placeBlock(level, Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.SIGNAL_FIRE, true), 6, 1, 4, box);
            // 闭合的铁格覆盖火堆，避免行人踏入燃烧方块。四周留出通道。
            put(6, 2, 4, Blocks.IRON_TRAPDOOR);
            for (Direction direction : Direction.Plane.HORIZONTAL) {
                put(6 + direction.getStepX(), 1, 4 + direction.getStepZ(), Blocks.COBBLESTONE_SLAB);
            }
            put(1, 1, 2, Blocks.HAY_BLOCK);
            put(1, 1, 3, Blocks.BARREL);
            for (int x = 10; x <= 11; x++) {
                put(x, 0, 2, Blocks.GRASS_BLOCK);
                put(x, 0, 3, Blocks.GRASS_BLOCK);
                put(x, 1, 2, ModBlocks.GOLD_MINT_HERB.get());
                put(x, 1, 3, ModBlocks.DRAGON_BLOOD_HERB.get());
            }
        }

        private void stalls() {
            put(1, 1, 6, Blocks.CARTOGRAPHY_TABLE);
            placeBlock(level, Blocks.BARREL.defaultBlockState().setValue(BarrelBlock.FACING, Direction.WEST), 3, 1, 6, box);
            RandomizableContainer.setBlockEntityLootTable(level, random, getWorldPos(3, 1, 6), SUPPLIES);
            put(1, 1, 10, Blocks.BOOKSHELF);
            put(9, 1, 6, ModBlocks.ALCHEMY_CAULDRON.get());
            put(11, 1, 6, Blocks.CRAFTING_TABLE);
            put(9, 1, 10, Blocks.SPRUCE_PLANKS);
            put(9, 2, 10, Blocks.POTTED_FERN);
        }
    }
}
