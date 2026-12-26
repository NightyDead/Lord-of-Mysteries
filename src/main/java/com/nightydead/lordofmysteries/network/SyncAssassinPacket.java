package com.nightydead.lordofmysteries.network;

import com.nightydead.lordofmysteries.LordofMysteries;
import com.nightydead.lordofmysteries.client.ClientDataCache;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/** 只同步给本人。时间单位为剩余游戏刻，-1 表示准星处没有已警觉的敌人。 */
public record SyncAssassinPacket(boolean hidden, int alertedEntityId, int lightnessTicks, int blowTicks,
                                 int lightnessCooldown, int blowCooldown) implements CustomPacketPayload {
    public static final SyncAssassinPacket EMPTY = new SyncAssassinPacket(false, -1, 0, 0, 0, 0);
    public static final Type<SyncAssassinPacket> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(LordofMysteries.MODID, "sync_assassin"));
    public static final StreamCodec<FriendlyByteBuf, SyncAssassinPacket> STREAM_CODEC = StreamCodec.of(
            (buf, packet) -> {
                buf.writeBoolean(packet.hidden);
                buf.writeVarInt(packet.alertedEntityId);
                buf.writeVarInt(packet.lightnessTicks);
                buf.writeVarInt(packet.blowTicks);
                buf.writeVarInt(packet.lightnessCooldown);
                buf.writeVarInt(packet.blowCooldown);
            },
            buf -> new SyncAssassinPacket(buf.readBoolean(), buf.readVarInt(), buf.readVarInt(),
                    buf.readVarInt(), buf.readVarInt(), buf.readVarInt()));

    @Override
    public Type<SyncAssassinPacket> type() { return TYPE; }

    public static void register(PayloadRegistrar registrar) {
        registrar.playToClient(TYPE, STREAM_CODEC, (packet, context) ->
                context.enqueueWork(() -> ClientDataCache.setAssassinState(packet.hidden, packet.alertedEntityId,
                        packet.lightnessTicks, packet.blowTicks, packet.lightnessCooldown, packet.blowCooldown)));
    }
}
