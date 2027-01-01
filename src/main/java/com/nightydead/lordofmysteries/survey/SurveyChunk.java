package com.nightydead.lordofmysteries.survey;

import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.PalettedContainer;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Predicate;

/** 只读视图。磁盘路径不创建区块、不加载实体，也不向区块管理器申请加载票。 */
final class SurveyChunk {
    private static final Codec<PalettedContainer<BlockState>> STATES = PalettedContainer.codecRW(
            Block.BLOCK_STATE_REGISTRY, BlockState.CODEC, PalettedContainer.Strategy.SECTION_STATES, Blocks.AIR.defaultBlockState());

    private final ChunkPos pos;
    private final LevelHeightAccessor height;
    private final LevelChunk loaded;
    private final Map<Integer, PalettedContainer<BlockState>> sections = new HashMap<>();

    private SurveyChunk(ChunkPos pos, LevelHeightAccessor height, @Nullable LevelChunk loaded) {
        this.pos = pos;
        this.height = height;
        this.loaded = loaded;
    }

    static SurveyChunk loaded(LevelChunk chunk) {
        return new SurveyChunk(chunk.getPos(), chunk, chunk);
    }

    @Nullable
    static SurveyChunk saved(ChunkPos pos, LevelHeightAccessor height, @Nullable CompoundTag tag, Block target) {
        if (tag == null || !"minecraft:full".equals(tag.getString("Status"))
                || tag.getInt("xPos") != pos.x || tag.getInt("zPos") != pos.z) return null;
        var list = tag.getList("sections", Tag.TAG_COMPOUND);
        String name = BuiltInRegistries.BLOCK.getKey(target).toString();
        // 先看调色板，只有可能命中的区段及其上下相邻区段需要解码。
        var needed = new java.util.HashSet<Integer>();
        for (int i = 0; i < list.size(); i++) {
            var section = list.getCompound(i);
            var palette = section.getCompound("block_states").getList("palette", Tag.TAG_COMPOUND);
            for (int j = 0; j < palette.size(); j++) {
                if (!name.equals(palette.getCompound(j).getString("Name"))) continue;
                int y = section.getByte("Y");
                for (int dy = -1; dy <= 1; dy++) needed.add(y + dy);
                break;
            }
        }
        if (needed.isEmpty()) return null;
        var view = new SurveyChunk(pos, height, null);
        for (int i = 0; i < list.size(); i++) {
            var section = list.getCompound(i);
            int y = section.getByte("Y");
            if (!needed.contains(y) || !section.contains("block_states")) continue;
            var states = STATES.parse(NbtOps.INSTANCE, section.getCompound("block_states")).result();
            if (states.isEmpty()) return null;
            view.sections.put(y, states.get());
        }
        return view;
    }

    ChunkPos getPos() { return pos; }
    int getSectionCount() { return height.getSectionsCount(); }
    int getSectionYFromSectionIndex(int i) { return height.getSectionYFromSectionIndex(i); }
    boolean isOutsideBuildHeight(BlockPos p) { return height.isOutsideBuildHeight(p); }

    boolean maybeHas(int i, Predicate<BlockState> filter) {
        if (loaded != null) return loaded.getSection(i).maybeHas(filter);
        var state = sections.get(getSectionYFromSectionIndex(i));
        return state != null && state.maybeHas(filter);
    }

    BlockState getBlockState(BlockPos p) {
        if (loaded != null) return loaded.getBlockState(p);
        var section = sections.get(p.getY() >> 4);
        return section == null ? Blocks.AIR.defaultBlockState()
                : section.get(p.getX() & 15, p.getY() & 15, p.getZ() & 15);
    }
}
