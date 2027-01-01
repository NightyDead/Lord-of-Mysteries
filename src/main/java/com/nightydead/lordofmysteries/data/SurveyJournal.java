package com.nightydead.lordofmysteries.data;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.nightydead.lordofmysteries.survey.SurveyMap;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

import java.util.ArrayList;
import java.util.List;

/** 只保存地点快照和材料编号。手记不持有物品，也不会跟踪生物。 */
public record SurveyJournal(List<SurveyMap> maps, List<String> pins) {
    public static final int MAX_MAPS = 24;
    public static final int MAX_PINS = 32;
    public static final int MAX_ID_LENGTH = 128;
    public static final SurveyJournal EMPTY = new SurveyJournal(List.of(), List.of());
    public static final Codec<SurveyJournal> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            SurveyMap.CODEC.listOf().fieldOf("maps").forGetter(SurveyJournal::maps),
            Codec.STRING.listOf().fieldOf("pins").forGetter(SurveyJournal::pins)
    ).apply(instance, SurveyJournal::new));
    public static final StreamCodec<ByteBuf, SurveyJournal> STREAM_CODEC = StreamCodec.composite(
            SurveyMap.STREAM_CODEC.apply(ByteBufCodecs.list(MAX_MAPS)), SurveyJournal::maps,
            ByteBufCodecs.stringUtf8(MAX_ID_LENGTH).apply(ByteBufCodecs.list(MAX_PINS)), SurveyJournal::pins,
            SurveyJournal::new);

    public SurveyJournal {
        maps = maps.stream().filter(map -> SurveyMap.validKind(map.kind())).distinct().limit(MAX_MAPS).toList();
        pins = pins.stream().filter(id -> !id.isBlank() && id.length() <= MAX_ID_LENGTH).distinct().limit(MAX_PINS).toList();
    }

    /** 再次实地勘测时置顶。整理背包或重登时不会改变已有记录的次序。 */
    public SurveyJournal record(SurveyMap map, boolean surveyed) {
        if (!maps.isEmpty() && maps.getFirst().equals(map) || !surveyed && maps.contains(map)) return this;
        var next = new ArrayList<>(maps);
        next.addFirst(map);
        return new SurveyJournal(next, pins);
    }

    /** 满额时保留玩家主动标记过的材料。 */
    public SurveyJournal withPin(String materialId, boolean pinned) {
        if (pins.contains(materialId) == pinned || pinned && pins.size() >= MAX_PINS) return this;
        var next = new ArrayList<>(pins);
        if (pinned) next.addFirst(materialId);
        else next.remove(materialId);
        return new SurveyJournal(maps, next);
    }
}
