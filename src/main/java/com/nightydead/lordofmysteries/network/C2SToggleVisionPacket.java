package com.nightydead.lordofmysteries.network;

import com.nightydead.lordofmysteries.LordofMysteries;
import com.nightydead.lordofmysteries.data.ModAttachments;
import com.nightydead.lordofmysteries.data.MysticalCost;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * 客户端 -> 服务端方向的灵视切换数据包
 * 玩家按下灵视快捷键时发送此包，服务端接收后切换玩家的灵视状态
 * <p>
 * 灵视开启条件：玩家必须已踏上超凡道路（序列号 < 10）
 * 灵视状态会同步到客户端供 HUD 渲染使用
 */
public record C2SToggleVisionPacket() implements CustomPacketPayload {
    /** 数据包的唯一标识 ID，注册名为 "lordofmysteries:c2s_toggle_vision" */
    public static final Type<C2SToggleVisionPacket> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(LordofMysteries.MODID, "c2s_toggle_vision"));

    /** 流式编解码器：无字段数据包，使用 unit 编解码器 */
    public static final StreamCodec<FriendlyByteBuf, C2SToggleVisionPacket> STREAM_CODEC = StreamCodec.unit(new C2SToggleVisionPacket());

    @Override
    public Type<? extends CustomPacketPayload> type() { return TYPE; }

    /**
     * 注册数据包到网络通道（客户端 → 服务端方向）
     *
     * @param registrar 网络注册器
     */
    public static void register(PayloadRegistrar registrar) {
        registrar.playToServer(TYPE, STREAM_CODEC, C2SToggleVisionPacket::handle);
    }

    /**
     * 服务端接收处理：切换玩家的灵视状态
     * 通过 enqueueWork 确保在服务端主线程执行，避免多线程并发问题
     *
     * @param packet  接收到的数据包
     * @param context 网络上下文
     */
    public static void handle(final C2SToggleVisionPacket packet, final IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer player) {
                // 🔧 使用 getData() 而非 getExistingData()，确保首次使用时能自动创建 PlayerData
                // getExistingData() 在 Attachment 未初始化时返回 Optional.empty()，导致切换逻辑静默跳过
                var data = player.getData(ModAttachments.PLAYER_DATA.get());

                if (data.getCurrentSequence() >= 10) {
                    player.displayClientMessage(Component.translatable("message.lordofmysteries.vision.mortal_blocked"), true);
                    LordofMysteries.LOGGER.debug("[Vision] {} 尝试开启灵视被阻止：凡人之躯 (sequence={})", player.getName().getString(), data.getCurrentSequence());
                    return;
                }

                boolean currentStatus = data.isVisionActive();
                boolean newStatus = !currentStatus;

                // 需要消耗灵性时，必须有剩余灵性才能开启。
                if (newStatus && data.getSpirituality() <= 0 && !MysticalCost.isExempt(player)) {
                    player.displayClientMessage(Component.translatable("message.lordofmysteries.vision.no_spirituality"), true);
                    LordofMysteries.LOGGER.debug("[Vision] {} 尝试开启灵视被阻止：灵性不足 (spirituality={})", player.getName().getString(), data.getSpirituality());
                    return;
                }

                data.setVisionActive(newStatus);
                player.setData(ModAttachments.PLAYER_DATA.get(), data);

                // 🔑 将灵视状态同步回客户端，更新 ClientDataCache 以驱动 HUD 渲染和实体发光
                PacketDistributor.sendToPlayer(player, new SyncVisionPacket(newStatus));

                LordofMysteries.LOGGER.info("[Vision] {} 灵视状态切换: {} -> {} (spirituality={}, sequence={})",
                        player.getName().getString(), currentStatus, newStatus,
                        data.getSpirituality(), data.getCurrentSequence());

                if (newStatus) {
                    player.displayClientMessage(Component.translatable("message.lordofmysteries.vision.activated"), true);
                } else {
                    player.displayClientMessage(Component.translatable("message.lordofmysteries.vision.deactivated"), true);
                }
            }
        });
    }
}
