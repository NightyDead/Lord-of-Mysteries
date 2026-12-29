package com.nightydead.lordofmysteries.network;

import com.nightydead.lordofmysteries.LordofMysteries;
import com.nightydead.lordofmysteries.client.KnowledgeGuide;
import com.nightydead.lordofmysteries.data.Herb;
import com.nightydead.lordofmysteries.data.KnowledgeProgress;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

import java.util.EnumSet;

/** 仅向玩家本人同步开书提示、已发现的草药和山崖见闻。 */
public record SyncKnowledgeProgressPacket(KnowledgeProgress progress) implements CustomPacketPayload {
    public static final Type<SyncKnowledgeProgressPacket> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(LordofMysteries.MODID, "sync_knowledge_progress"));

    public static final StreamCodec<FriendlyByteBuf, SyncKnowledgeProgressPacket> STREAM_CODEC = StreamCodec.of(
            (buf, packet) -> {
                buf.writeBoolean(packet.progress.hintShown());
                var herbs = EnumSet.noneOf(Herb.class);
                herbs.addAll(packet.progress.herbs());
                buf.writeEnumSet(herbs, Herb.class);
                buf.writeEnum(packet.progress.cliffClue());
            },
            buf -> new SyncKnowledgeProgressPacket(new KnowledgeProgress(buf.readBoolean(), buf.readEnumSet(Herb.class),
                    buf.readEnum(KnowledgeProgress.CliffClue.class)))
    );

    @Override
    public Type<SyncKnowledgeProgressPacket> type() {
        return TYPE;
    }

    public static void register(PayloadRegistrar registrar) {
        registrar.versioned("2").playToClient(TYPE, STREAM_CODEC, (packet, context) -> KnowledgeGuide.sync(packet.progress()));
    }
}
