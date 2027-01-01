package com.nightydead.lordofmysteries.survey;

import com.nightydead.lordofmysteries.LordofMysteries;
import com.nightydead.lordofmysteries.block.ForageBlock;
import com.nightydead.lordofmysteries.data.Herb;
import com.nightydead.lordofmysteries.event.KnowledgeEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import javax.annotation.Nullable;
import java.util.ArrayDeque;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;

@EventBusSubscriber(modid = LordofMysteries.MODID)
public final class SurveyService {
    // 以出图请求发生时的区块为中心，最多覆盖 17×17 个区块。
    private static final int RANGE = 8;
    private static final List<ChunkPos> OFFSETS = ChunkPos.rangeClosed(new ChunkPos(0, 0), RANGE)
            .sorted(Comparator.comparingInt(p -> p.x * p.x + p.z * p.z)).toList();
    private static final ArrayDeque<Search> QUEUE = new ArrayDeque<>();

    private SurveyService() {}

    public static void request(ServerPlayer player, String kind, @Nullable BlockPos desk) {
        if (!SurveyMap.validKind(kind) || QUEUE.stream().anyMatch(s -> s.player == player)) return;
        var search = new Search(player, kind, desk);
        if (!search.valid()) return;
        QUEUE.addLast(search);
        player.displayClientMessage(Component.translatable(SurveyMap.KEY + "search"), true);
    }

    @SubscribeEvent
    public static void tick(ServerTickEvent.Post event) {
        // 多人共享预算，每次轮转一个区块。磁盘读取交给原版区块存储的异步队列。
        long until = System.nanoTime() + 2_000_000;
        for (int i = 0; i < 16 && !QUEUE.isEmpty(); i++) {
            Search job = QUEUE.removeFirst();
            if (job.step()) QUEUE.addLast(job);
            if (System.nanoTime() >= until) break;
        }
    }

    @SubscribeEvent
    public static void stop(ServerStoppedEvent event) {
        QUEUE.clear();
    }

    private record Pending(ChunkPos pos, CompletableFuture<Optional<CompoundTag>> data) {}

    private static final class Search {
        private final ServerPlayer player;
        private final String kind;
        private final Herb herb;
        private final BlockPos desk;
        private final ChunkPos start;
        private final ArrayDeque<Pending> pending = new ArrayDeque<>();
        private int next;

        Search(ServerPlayer player, String kind, @Nullable BlockPos desk) {
            this.player = player;
            this.kind = kind;
            this.herb = SurveyMap.herb(kind);
            this.desk = desk;
            this.start = player.chunkPosition();
        }

        boolean valid() {
            return !player.isRemoved() && SurveyDesk.canSurvey(player, desk);
        }

        boolean step() {
            if (!valid()) return false;
            var level = player.serverLevel();
            var source = level.getChunkSource();
            if (next < OFFSETS.size() && pending.size() < 8) {
                var offset = OFFSETS.get(next++);
                var pos = new ChunkPos(start.x + offset.x, start.z + offset.z);
                var future = source.getChunkNow(pos.x, pos.z) != null
                        ? CompletableFuture.completedFuture(Optional.<CompoundTag>empty())
                        : source.chunkMap.read(pos).exceptionally(error -> Optional.empty());
                pending.addLast(new Pending(pos, future));
            }
            var first = pending.getFirst();
            if (!first.data.isDone()) return true;
            pending.removeFirst();
            // 读盘期间区块可能重新载入，优先使用当前方块状态。
            var live = source.getChunkNow(first.pos.x, first.pos.z);
            var marker = herb != null ? herb.plantBlock() : kind.equals("geothermal") ? Blocks.BLACKSTONE : Blocks.BUDDING_AMETHYST;
            SurveyChunk chunk = live != null ? SurveyChunk.loaded(live) : SurveyChunk.saved(first.pos, level,
                    first.data.getNow(Optional.empty()).orElse(null), marker);
            if (chunk != null) {
                var site = herb == null ? CaveSurvey.locate(chunk, kind.equals("geothermal")) : harvest(chunk, herb);
                if (site != null && level.getWorldBorder().isWithinBounds(site.entrance())
                        && level.getWorldBorder().isWithinBounds(site.target())) {
                    var survey = new SurveyMap(kind, site.entrance(), site.target());
                    var map = survey.create(level);
                    if (!player.isCreative()) player.getMainHandItem().shrink(1);
                    KnowledgeEvents.recordSurvey(player, survey);
                    if (!player.getInventory().add(map)) player.drop(map, false);
                    player.displayClientMessage(Component.translatable(SurveyMap.KEY + "found", site.entrance().toShortString()), false);
                    return false;
                }
            }
            if (next < OFFSETS.size() || !pending.isEmpty()) return true;
            player.displayClientMessage(Component.translatable(SurveyMap.KEY + "miss"), false);
            return false;
        }
    }

    @Nullable
    private static CaveSurvey.Site harvest(SurveyChunk chunk, Herb herb) {
        var plant = herb.plantBlock();
        for (int i = chunk.getSectionCount() - 1; i >= 0; i--) {
            if (!chunk.maybeHas(i, s -> s.is(plant))) continue;
            for (int y = 15; y >= 0; y--) for (int z = 0; z < 16; z++) for (int x = 0; x < 16; x++) {
                var pos = chunk.getPos().getBlockAt(x, (chunk.getSectionYFromSectionIndex(i) << 4) + y, z);
                var state = chunk.getBlockState(pos);
                if (!state.is(plant) || state.hasProperty(ForageBlock.AVAILABLE) && !state.getValue(ForageBlock.AVAILABLE)) continue;
                if (plant instanceof DoublePlantBlock && (state.getValue(DoublePlantBlock.HALF) == DoubleBlockHalf.UPPER
                        || !chunk.getBlockState(pos.above()).is(plant))) continue;
                return new CaveSurvey.Site(pos, pos);
            }
        }
        return null;
    }
}
