package com.nightydead.lordofmysteries.network;

import com.nightydead.lordofmysteries.LordofMysteries;
import com.nightydead.lordofmysteries.data.ModAttachments;
import com.nightydead.lordofmysteries.data.MysticalCost;
import com.nightydead.lordofmysteries.skills.BiomeDivinationHandler;
import com.nightydead.lordofmysteries.skills.DivinationGuidance;
import com.nightydead.lordofmysteries.skills.DivinationHandler;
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
 * 客户端 → 服务端方向的群系占卜请求数据包
 * <p>
 * 玩家在群系占卜 UI 中选中目标群系后发送此包，
 * 服务端在玩家周围搜索对应群系并生成粒子轨迹指引方向
 */
public record C2SBiomeDivinationPacket(ResourceLocation biomeKey) implements CustomPacketPayload {

    /** 数据包唯一标识 ID */
    public static final Type<C2SBiomeDivinationPacket> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(LordofMysteries.MODID, "c2s_biome_divination"));

    /** 群系占卜灵性消耗 */
    private static final int SPIRITUALITY_COST = 20;
    /** 搜索半径（方块） */
    private static final int SEARCH_RADIUS = 6000;

    /** 编解码器：ResourceLocation + unit 模式 */
    public static final StreamCodec<FriendlyByteBuf, C2SBiomeDivinationPacket> STREAM_CODEC =
            StreamCodec.composite(
                    ResourceLocation.STREAM_CODEC,
                    C2SBiomeDivinationPacket::biomeKey,
                    C2SBiomeDivinationPacket::new
            );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    /**
     * 注册数据包到网络通道（客户端 → 服务端方向）
     */
    public static void register(PayloadRegistrar registrar) {
        registrar.playToServer(TYPE, STREAM_CODEC, C2SBiomeDivinationPacket::handle);
    }

    /**
     * 服务端接收处理：校验途径 → 灵性预扣 → 搜索群系 → 粒子指引
     */
    public static void handle(final C2SBiomeDivinationPacket packet, final IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player) || !player.isAlive() || player.isSpectator()) return;

            player.getExistingData(ModAttachments.PLAYER_DATA.get()).ifPresent(data -> {
                // 校验：必须是占卜家途径
                float power = data.getAbilities().power("fool", 9);
                if (power <= 0) {
                    player.displayClientMessage(
                            Component.translatable("message.lordofmysteries.divination.not_seer", "群系"), true);
                    return;
                }

                MysticalCost cost = MysticalCost.skill(player, data, SPIRITUALITY_COST);
                if (!DivinationHandler.tryPay(player, data, cost)) return;

                // 搜索最近的目标群系位置（搜索半径含堆叠能力倍率）
                int effectiveRadius = Math.round(SEARCH_RADIUS * power * data.getStackPowerMultiplier());
                BlockPos nearest = BiomeDivinationHandler.findNearestBiome(
                        player.serverLevel(), player.blockPosition(), packet.biomeKey(), effectiveRadius);

                if (nearest == null) {
                    DivinationHandler.penalizeFailedSearch(player, data);
                    player.displayClientMessage(
                            Component.translatable("message.lordofmysteries.divination.no_response", effectiveRadius, "群系"), true);
                    return;
                }

                DivinationHandler.rewardSuccess(player, data);

                int dist = (int) Math.sqrt(player.blockPosition().distSqr(nearest));
                String biomeName = Component.translatable(
                        "biome." + packet.biomeKey().getNamespace() + "." + packet.biomeKey().getPath()
                ).getString();
                Component successMsg = Component.translatable("message.lordofmysteries.divination.success",
                        dist, biomeName + "群系");
                DivinationGuidance.show(player, nearest, successMsg);
            });
        });
    }
}
