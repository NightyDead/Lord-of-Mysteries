package com.nightydead.lordofmysteries.worldgen;

import com.nightydead.lordofmysteries.LordofMysteries;
import com.nightydead.lordofmysteries.block.ModBlocks;
import com.nightydead.lordofmysteries.data.Herb;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.AmethystClusterBlock;
import net.minecraft.world.level.block.AbstractFurnaceBlock;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraft.world.level.storage.loot.LootTable;

/** 以地板为 y=0、入口为 z=0。13×13 的范围完全落在起始区块内。 */
final class RuinPiece extends StructurePiece {
    private final boolean observatory;
    private boolean placed;

    RuinPiece(BlockPos center, RandomSource random, boolean observatory) {
        super(RuinStructure.PIECE.get(), 0, new BoundingBox(center.getX() - 6, center.getY(), center.getZ() - 6,
                center.getX() + 6, center.getY() + (observatory ? 12 : 9), center.getZ() + 6));
        this.observatory = observatory;
        setOrientation(getRandomHorizontalDirection(random));
    }

    RuinPiece(CompoundTag tag) {
        super(RuinStructure.PIECE.get(), tag);
        observatory = tag.getBoolean("Observatory");
        placed = tag.getBoolean("Placed");
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
        tag.putBoolean("Observatory", observatory);
        tag.putBoolean("Placed", placed);
    }

    @Override
    public void postProcess(WorldGenLevel level, StructureManager structures, ChunkGenerator generator,
                            RandomSource random, BoundingBox box, ChunkPos chunk, BlockPos origin) {
        if (placed || !box.isInside(boundingBox.getCenter())) return;
        Site site = new Site(level, box, random);
        if (observatory) site.observatory();
        else site.cottage();
        placed = true;
    }

    private final class Site {
        private final WorldGenLevel level;
        private final BoundingBox box;
        private final RandomSource random;

        Site(WorldGenLevel level, BoundingBox box, RandomSource random) {
            this.level = level;
            this.box = box;
            this.random = random;
        }

        private void put(int x, int y, int z, Block block) {
            placeBlock(level, block.defaultBlockState(), x, y, z, box);
        }

        private void stairs(int x, int y, int z, Block block, Direction facing) {
            placeBlock(level, block.defaultBlockState().setValue(StairBlock.FACING, facing), x, y, z, box);
        }

        private Block stone() {
            return switch (random.nextInt(6)) {
                case 0 -> Blocks.CRACKED_STONE_BRICKS;
                case 1 -> Blocks.MOSSY_STONE_BRICKS;
                case 2 -> Blocks.ANDESITE;
                default -> Blocks.STONE_BRICKS;
            };
        }

        private void base(int x, int z, Block floor, int clearance) {
            generateAirBox(level, box, x, 1, z, x, clearance, z);
            put(x, 0, z, floor);
            fillColumnDown(level, Blocks.COBBLESTONE.defaultBlockState(), x, -1, z, box);
        }

        private void entry(int middle, int depth) {
            for (int x = middle - 1; x <= middle + 1; x++) {
                for (int z = 0; z < depth; z++) {
                    base(x, z, stone(), 4);
                    if (z == 0 && getBlock(level, x, 0, -1, box).isAir()) {
                        stairs(x, 0, z, Blocks.STONE_BRICK_STAIRS, Direction.NORTH);
                    }
                }
            }
        }

        private void supplyChest(int x, int z, String id) {
            ResourceKey<LootTable> loot = ResourceKey.create(Registries.LOOT_TABLE,
                    ResourceLocation.fromNamespaceAndPath(LordofMysteries.MODID, "chests/" + id));
            createChest(level, box, random, x, 1, z, loot);
        }

        private void observatory() {
            // 八角塔。塌掉的西墙露出星盘，保留通往上层的梯子和落脚处。
            for (int x = 2; x <= 10; x++) {
                for (int z = 2; z <= 10; z++) {
                    int a = Math.abs(x - 6);
                    int b = Math.abs(z - 6);
                    if (a + b > 6) continue;
                    boolean outer = a == 4 || b == 4 || a + b == 6;
                    boolean ray = (a == 0 || b == 0 || a == b) && a + b <= 3;
                    base(x, z, ray ? Blocks.WEATHERED_CUT_COPPER : stone(), 12);
                    if (outer) {
                        boolean pillar = a + b == 6;
                        int top = x <= 3 ? random.nextInt(1, 4) : pillar ? random.nextInt(6, 9) : 5;
                        for (int y = 1; y <= top; y++) {
                            if (z == 2 && (a == 0 && y <= 3 || a == 1 && y <= 2)) continue;
                            if (!pillar && y >= 2 && y <= 3 && (x == 10 && b == 0 || z == 10 && a == 1)) {
                                put(x, y, z, Blocks.PURPLE_STAINED_GLASS);
                            } else {
                                put(x, y, z, pillar && y == top ? Blocks.CHISELED_STONE_BRICKS : stone());
                            }
                        }
                    } else if (x >= 4 && !(x == 6 && z == 9)) {
                        put(x, 5, z, Blocks.DARK_OAK_PLANKS);
                    }
                }
            }
            entry(6, 2);
            for (int y = 1; y <= 5; y++) {
                placeBlock(level, Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, Direction.SOUTH),
                        6, y, 9, box);
            }
            put(6, 0, 6, Blocks.CHISELED_STONE_BRICKS);
            put(4, 1, 8, ModBlocks.ALCHEMY_CAULDRON.get());
            put(9, 1, 6, Blocks.CARTOGRAPHY_TABLE);
            put(9, 2, 6, Blocks.LANTERN);
            put(8, 1, 4, Blocks.BOOKSHELF);
            put(8, 2, 4, Blocks.FLOWER_POT);
            put(3, 1, 6, Blocks.MOSSY_STONE_BRICK_SLAB);
            put(4, 1, 3, Blocks.LANTERN);
            supplyChest(8, 8, "abandoned_observatory");

            // 两根石柱托起铜环，中心悬挂发光的紫晶。
            for (int x : new int[]{4, 8}) {
                put(x, 5, 6, Blocks.CHISELED_STONE_BRICKS);
                put(x, 6, 6, Blocks.STONE_BRICK_WALL);
            }
            for (int dx = -3; dx <= 3; dx++) {
                for (int dy = -3; dy <= 3; dy++) {
                    int radius = dx * dx + dy * dy;
                    if (radius >= 7 && radius <= 10) {
                        put(6 + dx, 9 + dy, 6, dx * dy == 0 ? Blocks.CUT_COPPER : Blocks.OXIDIZED_CUT_COPPER);
                    }
                }
            }
            put(6, 11, 6, Blocks.CHAIN);
            put(6, 10, 6, Blocks.AMETHYST_BLOCK);
            put(6, 9, 6, Blocks.SEA_LANTERN);
            placeBlock(level, Blocks.AMETHYST_CLUSTER.defaultBlockState().setValue(AmethystClusterBlock.FACING,
                    Direction.DOWN), 6, 8, 6, box);
        }

        private void cottage() {
            // 木屋的前廊面向小径，残缺山墙外有带围栏的药圃。
            for (int x = 1; x <= 9; x++) {
                for (int z = 2; z <= 11; z++) {
                    boolean inside = x >= 2 && x <= 8 && z >= 3 && z <= 10;
                    if (inside || z == 2) base(x, z, Blocks.SPRUCE_PLANKS, 9);
                    if (inside && (x == 2 || x == 8 || z == 3 || z == 10)) {
                        boolean post = (x == 2 || x == 8) && (z == 3 || z == 10 || z == 7);
                        for (int y = 1; y <= 4; y++) {
                            if (x == 5 && z == 3 && y <= 2) continue;
                            put(x, y, z, post ? Blocks.STRIPPED_SPRUCE_LOG : y == 1 ? stone() : Blocks.OAK_PLANKS);
                        }
                    }
                    int roofY = 8 - Math.abs(x - 5);
                    if (z == 3 || z == 10) {
                        for (int y = 5; y < roofY; y++) put(x, y, z, Blocks.SPRUCE_PLANKS);
                    }
                    if (x < 5 && z >= 7 && z <= 9 && random.nextBoolean()) continue;
                    if (x == 5) put(x, roofY, z, Blocks.DEEPSLATE_TILE_SLAB);
                    else stairs(x, roofY, z, Blocks.DEEPSLATE_TILE_STAIRS, x < 5 ? Direction.EAST : Direction.WEST);
                }
            }
            entry(5, 2);
            for (int x : new int[]{2, 8}) {
                for (int y = 1; y < 5; y++) put(x, y, 2, Blocks.SPRUCE_FENCE);
            }
            // 门廊的横梁、吊灯和破损的阁楼窗。
            for (int x = 3; x <= 7; x++) put(x, 4, 2, Blocks.DARK_OAK_PLANKS);
            placeBlock(level, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true), 4, 3, 2, box);
            put(5, 5, 3, Blocks.SPRUCE_TRAPDOOR);
            put(5, 6, 3, Blocks.COBWEB);
            put(7, 1, 2, Blocks.MOSSY_COBBLESTONE_SLAB);
            put(3, 1, 5, Blocks.CRAFTING_TABLE);
            // 采用结构的局部朝向，炉口始终朝向 x=4 的室内过道。
            placeBlock(level, Blocks.FURNACE.defaultBlockState().setValue(AbstractFurnaceBlock.FACING, Direction.EAST),
                    3, 1, 6, box);
            put(3, 1, 7, ModBlocks.ALCHEMY_CAULDRON.get());
            put(7, 1, 5, Blocks.CARTOGRAPHY_TABLE);
            put(7, 2, 5, Blocks.BREWING_STAND);
            put(7, 1, 6, Blocks.SPRUCE_PLANKS);
            put(7, 2, 6, Blocks.LANTERN);
            put(4, 1, 9, Blocks.MOSSY_COBBLESTONE_SLAB);
            put(3, 3, 9, Blocks.COBWEB);
            supplyChest(6, 9, "apothecary_ruin");

            // 烟囱穿过残损的屋面，叶丛沿门廊和侧墙蔓延。
            for (int y = 1; y <= 8; y++) put(7, y, 9, Blocks.BRICKS);
            put(7, 9, 9, Blocks.BRICK_WALL);
            BlockState leaves = Blocks.OAK_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
            for (int y = 1; y <= 4; y++) placeBlock(level, leaves, 8, y, 1, box);
            placeBlock(level, leaves, 7, 4, 1, box);
            placeBlock(level, leaves, 8, 5, 2, box);
            placeBlock(level, leaves, 9, 4, 3, box);
            for (int z = 6; z <= 9; z++) placeBlock(level, leaves, 1, 4, z, box);
            for (int y = 1; y <= 3; y++) placeBlock(level, leaves, 1, y, 7, box);
            // 每座小屋独立打乱草药表的副本，按结构随机源无放回抽取四种。
            Herb[] herbs = Herb.values();
            int varieties = Math.min(4, herbs.length);
            for (int i = 0; i < varieties; i++) {
                int pick = i + random.nextInt(herbs.length - i);
                Herb swap = herbs[i];
                herbs[i] = herbs[pick];
                herbs[pick] = swap;
            }
            for (int z = 3; z <= 10; z++) {
                for (int x = 9; x <= 12; x++) {
                    boolean fence = x == 12 || z == 10 || z == 3 && x != 10;
                    base(x, z, fence ? Blocks.COARSE_DIRT : Blocks.GRASS_BLOCK, 3);
                    if (fence) put(x, 1, z, Blocks.SPRUCE_FENCE);
                    else if (x != 10 && z >= 4 && z <= 9) {
                        int bed = (x == 9 ? 0 : 2) + (z - 4) / 3;
                        if (bed >= varieties) continue;
                        Block herb = herbs[bed].plantBlock();
                        put(x, 1, z, herb);
                        if (herb instanceof DoublePlantBlock) {
                            placeBlock(level, herb.defaultBlockState().setValue(DoublePlantBlock.HALF, DoubleBlockHalf.UPPER),
                                    x, 2, z, box);
                        }
                    }
                }
            }
            put(12, 2, 3, Blocks.LANTERN);
            // 墙体完成后再嵌窗，门洞两边各留一根窗框。
            for (int x : new int[]{3, 7}) {
                window(x, 3);
                window(x, 10);
            }
            for (int z : new int[]{5, 9}) {
                window(2, z);
                window(8, z);
            }
        }

        private void window(int x, int z) {
            BlockPos pos = getWorldPos(x, 2, z);
            if (!box.isInside(pos)) return;
            // 原版按世界方向计算连接，不能再用 placeBlock 旋转一次。
            var pane = Block.updateFromNeighbourShapes(Blocks.GLASS_PANE.defaultBlockState(), level, pos);
            level.setBlock(pos, pane, Block.UPDATE_CLIENTS);
        }
    }
}
