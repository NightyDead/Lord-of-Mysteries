package com.nightydead.lordofmysteries.network;

import com.nightydead.lordofmysteries.LordofMysteries;
import com.nightydead.lordofmysteries.data.KnowledgeProgress;
import com.nightydead.lordofmysteries.data.ModAttachments;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/** 客户端在提示出现或主动开书时确认。服务端仅修改发送者自己的提示标记。 */
public record KnowledgeHintSeenPacket() implements CustomPacketPayload {
    public static final Type<KnowledgeHintSeenPacket> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(LordofMysteries.MODID, "knowledge_hint_seen"));
    public static final StreamCodec<FriendlyByteBuf, KnowledgeHintSeenPacket> STREAM_CODEC =
            StreamCodec.unit(new KnowledgeHintSeenPacket());

    @Override
    public Type<KnowledgeHintSeenPacket> type() {
        return TYPE;
    }

    public static void register(PayloadRegistrar registrar) {
        registrar.playToServer(TYPE, STREAM_CODEC, (packet, context) -> {
            var player = context.player();
            var type = ModAttachments.KNOWLEDGE_PROGRESS.get();
            var progress = player.getData(type);
            if (!progress.hintShown()) {
                player.setData(type, new KnowledgeProgress(true, progress.herbs()));
            }
        });
    }
}
