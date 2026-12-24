package com.nightydead.lordofmysteries.network;

import com.nightydead.lordofmysteries.LordofMysteries;
import com.nightydead.lordofmysteries.data.ModAttachments;
import com.nightydead.lordofmysteries.item.ModItems;
import com.nightydead.lordofmysteries.pathway.impl.fool.FoolPathway;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/** 仪式中心、持物与灵性均以服务端为准。 */
public record C2SSpiritualityWallPacket() implements CustomPacketPayload {
    public static final Type<C2SSpiritualityWallPacket> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(LordofMysteries.MODID, "c2s_spirituality_wall"));
    public static final StreamCodec<FriendlyByteBuf, C2SSpiritualityWallPacket> STREAM_CODEC =
            StreamCodec.unit(new C2SSpiritualityWallPacket());

    @Override
    public Type<C2SSpiritualityWallPacket> type() { return TYPE; }

    public static void register(PayloadRegistrar registrar) {
        registrar.playToServer(TYPE, STREAM_CODEC, (packet, context) -> context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer player) cast(player);
        }));
    }

    private static void cast(ServerPlayer player) {
        if (!player.isAlive() || player.isSpectator()) return;
        var data = player.getData(ModAttachments.PLAYER_DATA);
        if (!FoolPathway.isSeer(data.getCurrentPathway(), data.getCurrentSequence())) return;
        if (!player.isHolding(ModItems.RITUAL_DAGGER.get())) {
            player.displayClientMessage(Component.translatable("message.lordofmysteries.wall.dagger"), true);
            return;
        }
        var senses = player.getData(ModAttachments.SEER_SENSES);
        if (senses.hasWall(player)) {
            player.displayClientMessage(Component.translatable("message.lordofmysteries.wall.active"), true);
            return;
        }
        int cost = Math.round(20 * data.getStackCostMultiplier());
        if (data.getSpirituality() < cost) {
            player.displayClientMessage(Component.translatable("message.lordofmysteries.wall.cost", cost), true);
            return;
        }
        data.addSpirituality(-cost);
        PacketDistributor.sendToPlayer(player, new SyncSpiritualityPacket(data.getSpirituality(), data.getMaxSpiritual()));
        senses.createWall(player);
        player.displayClientMessage(Component.translatable("message.lordofmysteries.wall.start"), true);
    }
}
