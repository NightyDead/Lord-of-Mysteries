package com.nightydead.lordofmysteries.data;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.util.StringRepresentable;

import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/** 保存引导提示、野外见闻和采集记录，配方、身份仍由各自的数据决定。 */
public record KnowledgeProgress(boolean hintShown, Set<Herb> herbs, CliffClue cliffClue, SurveyJournal journal) {
    /** 可以先发现巢，无需按固定顺序完成观察。 */
    public enum CliffClue implements StringRepresentable {
        RUMOR, BIRD, NEST;

        @Override
        public String getSerializedName() {
            return name().toLowerCase(java.util.Locale.ROOT);
        }
    }

    public static final KnowledgeProgress EMPTY = new KnowledgeProgress(false, Set.of(), CliffClue.RUMOR);
    public static final Codec<KnowledgeProgress> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.BOOL.fieldOf("hint_shown").forGetter(KnowledgeProgress::hintShown),
            StringRepresentable.fromEnum(Herb::values).listOf().<Set<Herb>>xmap(Set::copyOf, List::copyOf)
                    .fieldOf("herbs").forGetter(KnowledgeProgress::herbs),
            StringRepresentable.fromEnum(CliffClue::values).optionalFieldOf("cliff_clue", CliffClue.RUMOR)
                    .forGetter(KnowledgeProgress::cliffClue),
            SurveyJournal.CODEC.optionalFieldOf("journal", SurveyJournal.EMPTY).forGetter(KnowledgeProgress::journal)
    ).apply(instance, KnowledgeProgress::new));

    public KnowledgeProgress {
        herbs = Set.copyOf(herbs);
    }

    public KnowledgeProgress(boolean hintShown, Set<Herb> herbs, CliffClue cliffClue) {
        this(hintShown, herbs, cliffClue, SurveyJournal.EMPTY);
    }

    public KnowledgeProgress withJournal(SurveyJournal updated) {
        return journal.equals(updated) ? this : new KnowledgeProgress(hintShown, herbs, cliffClue, updated);
    }

    public KnowledgeProgress acknowledge() {
        return hintShown ? this : new KnowledgeProgress(true, herbs, cliffClue, journal);
    }

    public KnowledgeProgress discover(CliffClue clue) {
        return clue.ordinal() <= cliffClue.ordinal() ? this : new KnowledgeProgress(hintShown, herbs, clue, journal);
    }

    public KnowledgeProgress discover(Herb herb) {
        if (herbs.contains(herb)) return this;
        var updated = EnumSet.of(herb);
        updated.addAll(herbs);
        return new KnowledgeProgress(hintShown, updated, cliffClue, journal);
    }
}
