package com.nightydead.lordofmysteries.data;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.util.StringRepresentable;

import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/** 只保存引导提示和采集记录，配方、身份仍由各自的数据决定。 */
public record KnowledgeProgress(boolean hintShown, Set<Herb> herbs) {
    public static final KnowledgeProgress EMPTY = new KnowledgeProgress(false, Set.of());
    public static final Codec<KnowledgeProgress> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.BOOL.fieldOf("hint_shown").forGetter(KnowledgeProgress::hintShown),
            StringRepresentable.fromEnum(Herb::values).listOf().<Set<Herb>>xmap(Set::copyOf, List::copyOf)
                    .fieldOf("herbs").forGetter(KnowledgeProgress::herbs)
    ).apply(instance, KnowledgeProgress::new));

    public KnowledgeProgress {
        herbs = Set.copyOf(herbs);
    }

    public KnowledgeProgress discover(Herb herb) {
        if (herbs.contains(herb)) return this;
        var updated = EnumSet.of(herb);
        updated.addAll(herbs);
        return new KnowledgeProgress(hintShown, updated);
    }
}
