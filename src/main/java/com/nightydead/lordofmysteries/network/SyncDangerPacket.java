package com.nightydead.lordofmysteries.network;

import com.nightydead.lordofmysteries.LordofMysteries;
import com.nightydead.lordofmysteries.client.VisionGlowHandler;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/** 仅发送预兆与来向，不同步目标实体或坐标。占卜家的模糊预感不含方向。 */
public record SyncDangerPacket(Kind kind, float bearing) implements CustomPacketPayload {
    /** 多种危险同时出现时，服务端优先提示靠后的类型。 */
    public enum Kind { OMEN, MELEE, AIM, EXPLOSION, PROJECTILE }

    public static final Type<SyncDangerPacket> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(LordofMysteries.MODID, "sync_danger"));
    public static final StreamCodec<FriendlyByteBuf, SyncDangerPacket> STREAM_CODEC = StreamCodec.of(
            (buf, packet) -> { buf.writeEnum(packet.kind); buf.writeFloat(packet.bearing); },
            buf -> new SyncDangerPacket(buf.readEnum(Kind.class), buf.readFloat()));

    @Override
    public Type<SyncDangerPacket> type() { return TYPE; }

    public static void register(PayloadRegistrar registrar) {
        registrar.playToClient(TYPE, STREAM_CODEC, (packet, context) ->
                context.enqueueWork(() -> VisionGlowHandler.warn(packet)));
    }
}
