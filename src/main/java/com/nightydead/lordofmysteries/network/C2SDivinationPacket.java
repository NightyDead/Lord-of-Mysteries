package com.nightydead.lordofmysteries.network;

import com.nightydead.lordofmysteries.LordofMysteries;
import com.nightydead.lordofmysteries.pathway.impl.fool.FoolPathway;
import com.nightydead.lordofmysteries.data.ModAttachments;
import com.nightydead.lordofmysteries.data.PlayerData;
import com.nightydead.lordofmysteries.item.ModItems;
import com.nightydead.lordofmysteries.skills.DivinationHandler;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.TickTask;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

import java.util.List;

/**
 * 客户端 → 服务端方向的占卜请求数据包
 * <p>
 * 玩家持灵摆、另一手为空时占卜前路吉凶。若另一手持有矿物，则
 * 搜索半径 32 格内的对应矿石，并生成粒子轨迹指引方向
 */
public record C2SDivinationPacket() implements CustomPacketPayload {
    /** 数据包唯一标识 ID，注册名为 "lordofmysteries:c2s_divination" */
    public static final Type<C2SDivinationPacket> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(LordofMysteries.MODID, "c2s_divination"));

    /** 占卜灵性消耗 */
    private static final int SPIRITUALITY_COST = 20;
    private static final int OMEN_COST = 10;
    /** 占卜失败扣除的理智值 */
    private static final int SANITY_LOSS = 5;

    /** 无字段数据包，使用 unit 编解码器 */
    public static final StreamCodec<FriendlyByteBuf, C2SDivinationPacket> STREAM_CODEC =
            StreamCodec.unit(new C2SDivinationPacket());

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    /**
     * 注册数据包到网络通道（客户端 → 服务端方向）
     *
     * @param registrar 网络注册器
     */
    public static void register(PayloadRegistrar registrar) {
        registrar.playToServer(TYPE, STREAM_CODEC, C2SDivinationPacket::handle);
    }

    /**
     * 服务端接收处理：校验途径资格 → 灵性预扣 → 识别矿物 → 搜索矿石 → 成败结算 → 粒子轨迹
     * <p>
     * <b>消耗与收益：</b>
     * <ul>
     *   <li>灵性不足 → 拒绝施放</li>
     *   <li>成功找到矿石 → 扣灵性 + 增加消化度 + 粒子指引</li>
     *   <li>失败（无矿物/无矿脉） → 扣灵性 + 扣少量理智</li>
     * </ul>
     *
     * @param packet  接收到的数据包
     * @param context 网络上下文
     */
    public static void handle(final C2SDivinationPacket packet, final IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player) || !player.isAlive() || player.isSpectator()) return;

            // 校验：必须是占卜家途径的非凡者
            player.getExistingData(ModAttachments.PLAYER_DATA.get()).ifPresent(data -> {
                if (!FoolPathway.isSeer(data.getCurrentPathway(), data.getCurrentSequence())) {
                    player.displayClientMessage(
                            Component.translatable("message.lordofmysteries.divination.not_seer", "矿物"), true);
                    return;
                }

                ItemStack main = player.getMainHandItem();
                ItemStack off = player.getOffhandItem();
                boolean mainPendulum = main.is(ModItems.CITRINE_PENDULUM.get());
                if (!mainPendulum && !off.is(ModItems.CITRINE_PENDULUM.get())) {
                    player.displayClientMessage(Component.translatable("message.lordofmysteries.divination.need_pendulum"), true);
                    return;
                }
                ItemStack held = mainPendulum ? off : main;
                if (!held.isEmpty() && !DivinationHandler.isMineralItem(held.getItem())) {
                    player.displayClientMessage(Component.translatable("message.lordofmysteries.divination.need_mineral"), true);
                    return;
                }
                int baseCost = held.isEmpty() ? OMEN_COST : SPIRITUALITY_COST;
                int effectiveCost = Math.round(baseCost * data.getStackCostMultiplier());
                if (data.getSpirituality() < effectiveCost) {
                    player.displayClientMessage(
                            Component.translatable("message.lordofmysteries.divination.no_spirituality", effectiveCost), true);
                    return;
                }

                data.addSpirituality(-effectiveCost);
                PacketDistributor.sendToPlayer(player,
                        new SyncSpiritualityPacket(data.getSpirituality(), data.getMaxSpiritual()));

                if (held.isEmpty()) {
                    String omen = DivinationHandler.readOmen(player);
                    player.displayClientMessage(Component.translatable("message.lordofmysteries.omen." + omen), true);
                    return;
                }

                List<Block> targets = DivinationHandler.getOreTargets(held.getItem());
                if (targets == null) {
                    // 失败：扣理智
                    data.addSanity(-SANITY_LOSS);
                    player.setData(ModAttachments.PLAYER_DATA.get(), data);
                    PacketDistributor.sendToPlayer(player, new SyncSanityPacket(data.getSanity(), data.getMaxSanity()));
                    player.displayClientMessage(
                            Component.translatable("message.lordofmysteries.divination.failed"), true);
                    return;
                }

                // 搜索最近矿石
                var nearest = DivinationHandler.findNearestOre(player, targets,
                        DivinationHandler.SEARCH_RADIUS);

                if (nearest == null) {
                    // 失败：扣理智
                    data.addSanity(-SANITY_LOSS);
                    player.setData(ModAttachments.PLAYER_DATA.get(), data);
                    PacketDistributor.sendToPlayer(player, new SyncSanityPacket(data.getSanity(), data.getMaxSanity()));
                    player.displayClientMessage(
                            Component.translatable("message.lordofmysteries.divination.no_response",
                                    DivinationHandler.SEARCH_RADIUS, "矿石"), true);
                    return;
                }

                // ==================== 成功：增加消化度 ====================
                int gain = PlayerData.getDigestionGain(data.getCurrentSequence());
                data.addDigestion(gain);
                player.setData(ModAttachments.PLAYER_DATA.get(), data);
                PacketDistributor.sendToPlayer(player, new SyncDigestionPacket(data.getDigestion(), data.getEffectiveMaxDigestion()));

                // 生成粒子指引轨迹（分8波生成，每5tick一波，持续约1.75秒）
                // 固定起点，避免玩家移动导致后续波次轨迹偏移
                Vec3 startPos = player.getEyePosition();
                DivinationHandler.spawnGuidanceTrail(player.serverLevel(), player, nearest);
                int baseTick = player.getServer().getTickCount();
                for (int wave = 1; wave <= 7; wave++) {
                    player.getServer().tell(new TickTask(baseTick + wave * 5,
                            () -> DivinationHandler.spawnGuidanceTrail(
                                    player.serverLevel(), startPos, nearest)));
                }

                int dist = (int) Math.sqrt(player.blockPosition().distSqr(nearest));
                Component successMsg = Component.translatable("message.lordofmysteries.divination.success",
                        dist, held.getDisplayName().getString() + "矿脉");
                player.displayClientMessage(successMsg, true);
                // 40 tick 后重发一次，延长显示时间
                player.getServer().tell(new TickTask(baseTick + 40,
                        () -> player.displayClientMessage(successMsg, true)));
            });
        });
    }
}
