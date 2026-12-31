package com.nightydead.lordofmysteries.network;

import com.nightydead.lordofmysteries.LordofMysteries;
import com.nightydead.lordofmysteries.data.ModAttachments;
import com.nightydead.lordofmysteries.data.MysticalCost;
import com.nightydead.lordofmysteries.skills.DivinationGuidance;
import com.nightydead.lordofmysteries.skills.DivinationHandler;
import com.nightydead.lordofmysteries.skills.StructureDivinationHandler;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/**
 * 客户端 → 服务端方向的结构占卜请求数据包
 * <p>
 * 玩家在结构占卜 UI 中选中目标结构后发送此包，
 * 服务端在玩家周围搜索对应结构并生成粒子轨迹指引方向
 */
public record C2SStructureDivinationPacket(ResourceLocation structureKey) implements CustomPacketPayload {

    /** 数据包唯一标识 ID */
    public static final Type<C2SStructureDivinationPacket> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(LordofMysteries.MODID, "c2s_structure_divination"));

    /** 单次占卜的基础灵性消耗 */
    private static final int SPIRITUALITY_COST = 20;
    /** 基础搜索半径（方块） */
    private static final int SEARCH_RADIUS = 6000;

    /** 流式编解码器：仅包含目标结构 ID */
    public static final StreamCodec<FriendlyByteBuf, C2SStructureDivinationPacket> STREAM_CODEC =
            StreamCodec.composite(
                    ResourceLocation.STREAM_CODEC,
                    C2SStructureDivinationPacket::structureKey,
                    C2SStructureDivinationPacket::new
            );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    /**
     * 注册数据包到网络通道（客户端 → 服务端方向）
     */
    public static void register(PayloadRegistrar registrar) {
        registrar.playToServer(TYPE, STREAM_CODEC, C2SStructureDivinationPacket::handle);
    }

    /**
     * 服务端接收处理：校验途径与灵性 -> 扣除灵性 -> 搜索最近结构 ->
     * 命中则生成指引并增加消化度，未命中则损失理智。
     */
    public static void handle(final C2SStructureDivinationPacket packet, final IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player) || !player.isAlive() || player.isSpectator()) return;

            player.getExistingData(ModAttachments.PLAYER_DATA.get()).ifPresent(data -> {
                float power = data.getAbilities().power("fool", 9);
                if (power <= 0) {
                    player.displayClientMessage(
                            Component.translatable("message.lordofmysteries.divination.not_seer", "结构"), true);
                    return;
                }

                MysticalCost cost = MysticalCost.skill(player, data, SPIRITUALITY_COST);
                if (!DivinationHandler.tryPay(player, data, cost)) return;

                // 搜索最近结构（搜索半径含堆叠能力倍率）
                int effectiveRadius = Math.round(SEARCH_RADIUS * power * data.getStackPowerMultiplier());
                BlockPos nearest = StructureDivinationHandler.findNearestStructure(
                        player.serverLevel(), player.blockPosition(), packet.structureKey(), effectiveRadius);

                if (nearest == null) {
                    DivinationHandler.penalizeFailedSearch(player, data);
                    player.displayClientMessage(
                            Component.translatable("message.lordofmysteries.divination.no_response", effectiveRadius, "结构"), true);
                    return;
                }

                DivinationHandler.rewardSuccess(player, data);

                int dist = (int) Math.sqrt(player.blockPosition().distSqr(nearest));
                String structureName = Component.translatable(
                        "structure." + packet.structureKey().getNamespace() + "." + packet.structureKey().getPath()
                ).getString();
                Component successMsg = Component.translatable("message.lordofmysteries.divination.success",
                        dist, structureName);
                DivinationGuidance.show(player, nearest, successMsg);
            });
        });
    }
}
