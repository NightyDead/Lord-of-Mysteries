package com.nightydead.lordofmysteries.network;

import com.nightydead.lordofmysteries.LordofMysteries;
import com.nightydead.lordofmysteries.data.ModAttachments;
import com.nightydead.lordofmysteries.data.PotionRecipeRegistry;
import com.nightydead.lordofmysteries.data.SurveyJournal;
import com.nightydead.lordofmysteries.event.KnowledgeEvents;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/** 客户端只能改变自己已学配方中的材料标记，不能向手记写入坐标。 */
public record C2SJournalPacket(String materialId, boolean pinned) implements CustomPacketPayload {
    public static final Type<C2SJournalPacket> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(LordofMysteries.MODID, "journal_pin"));
    public static final StreamCodec<FriendlyByteBuf, C2SJournalPacket> STREAM_CODEC = StreamCodec.of(
            (buf, packet) -> {
                buf.writeUtf(packet.materialId, SurveyJournal.MAX_ID_LENGTH);
                buf.writeBoolean(packet.pinned);
            },
            buf -> new C2SJournalPacket(buf.readUtf(SurveyJournal.MAX_ID_LENGTH), buf.readBoolean()));

    @Override
    public Type<C2SJournalPacket> type() {
        return TYPE;
    }

    public static void register(PayloadRegistrar registrar) {
        registrar.playToServer(TYPE, STREAM_CODEC, (packet, context) -> {
            if (context.player() instanceof ServerPlayer player) setPinned(player, packet.materialId, packet.pinned);
        });
    }

    public static void setPinned(ServerPlayer player, String materialId, boolean pinned) {
        if (materialId == null || materialId.isBlank() || materialId.length() > SurveyJournal.MAX_ID_LENGTH) return;
        var journal = player.getData(ModAttachments.KNOWLEDGE_PROGRESS).journal();
        if (journal.pins().contains(materialId) == pinned) return;
        // 配方被数据包移除后，仍允许取消已有标记。
        if (pinned) {
            if (journal.pins().size() >= SurveyJournal.MAX_PINS) return;
            var learned = player.getData(ModAttachments.LEARNED_RECIPES);
            boolean known = PotionRecipeRegistry.getAll().stream().anyMatch(recipe ->
                    learned.hasLearned(recipe.pathway(), recipe.sequence())
                            && (recipe.mainMaterials().contains(materialId) || recipe.auxiliaryMaterials().contains(materialId)));
            if (!known) return;
        }
        KnowledgeEvents.updateJournal(player, journal.withPin(materialId, pinned));
    }
}
