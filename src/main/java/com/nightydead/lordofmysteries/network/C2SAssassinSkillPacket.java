package com.nightydead.lordofmysteries.network;

import com.nightydead.lordofmysteries.LordofMysteries;
import com.nightydead.lordofmysteries.pathway.impl.demoness.Seq9Assassin;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/** 只接收技能名，目标、背袭角度和消耗在服务端判定。 */
public record C2SAssassinSkillPacket(String skillId) implements CustomPacketPayload {
    public static final Type<C2SAssassinSkillPacket> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(LordofMysteries.MODID, "c2s_assassin_skill"));
    public static final StreamCodec<FriendlyByteBuf, C2SAssassinSkillPacket> STREAM_CODEC = StreamCodec.of(
            (buf, packet) -> buf.writeUtf(packet.skillId, 32), buf -> new C2SAssassinSkillPacket(buf.readUtf(32)));

    @Override
    public Type<C2SAssassinSkillPacket> type() { return TYPE; }

    public static void register(PayloadRegistrar registrar) {
        registrar.playToServer(TYPE, STREAM_CODEC, (packet, context) -> context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer player) Seq9Assassin.cast(player, packet.skillId);
        }));
    }
}
