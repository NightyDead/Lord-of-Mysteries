package com.nightydead.lordofmysteries.event;

import com.nightydead.lordofmysteries.LordofMysteries;
import com.nightydead.lordofmysteries.data.LearnedRecipesData;
import com.nightydead.lordofmysteries.data.BrewRecovery;
import com.nightydead.lordofmysteries.data.ModAttachments;
import com.nightydead.lordofmysteries.data.ModDataComponents;
import com.nightydead.lordofmysteries.data.MysticalCost;
import com.nightydead.lordofmysteries.data.PlayerData;
import com.nightydead.lordofmysteries.item.ModItems;
import com.nightydead.lordofmysteries.item.custom.CharacteristicItem;
import com.nightydead.lordofmysteries.item.custom.ModPotionItem;
import com.nightydead.lordofmysteries.network.*;
import com.nightydead.lordofmysteries.pathway.AbilityProfile;
import com.nightydead.lordofmysteries.pathway.PathwayRegistry;
import com.nightydead.lordofmysteries.pathway.abstracts.AbstractPathway;
import com.nightydead.lordofmysteries.pathway.abstracts.ISequence;
import com.nightydead.lordofmysteries.ritual.MysticalRitualManager;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.List;

/**
 * 神秘学核心机制处理器
 * 负责处理玩家吸收非凡特性/魔药的完整晋升、跨途径、堆叠与疯狂判定
 */
@EventBusSubscriber(modid = LordofMysteries.MODID)
public class ModMysticalMechanics {

    private static boolean canAbsorb(Player player, ItemStack stack) {
        if (!(stack.getItem() instanceof CharacteristicItem || stack.getItem() instanceof ModPotionItem)) return true;
        int count = Integer.valueOf(0).equals(stack.get(ModDataComponents.SEQUENCE.get())) ? 4 : 1;
        if (stack.is(ModItems.AGGREGATED_CHARACTERISTIC.get())) {
            var features = stack.get(ModDataComponents.AGGREGATED_FEATURES.get());
            if (BrewRecovery.hasResidue(stack) || features == null || features.isEmpty()
                    || features.stream().anyMatch(key -> BrewRecovery.characteristic(key) == null)) {
                if (!player.level().isClientSide()) {
                    player.displayClientMessage(Component.translatable(BrewRecovery.hasResidue(stack)
                            ? "message.lordofmysteries.cauldron.separate_first"
                            : "message.lordofmysteries.ritual.separate_failed"), true);
                }
                return false;
            }
            count = features.size();
        }
        if (!player.level().isClientSide() && player.getData(ModAttachments.PLAYER_DATA)
                .getAbsorbedCharacteristics().size() + count > ModDataComponents.MAX_AGGREGATED_FEATURES) {
            player.displayClientMessage(Component.translatable("message.lordofmysteries.absorption.full",
                    ModDataComponents.MAX_AGGREGATED_FEATURES), true);
            return false;
        }
        return true;
    }

    /** 含主材的聚合物必须分离。开始使用时阻止消耗，避免丢失物品。 */
    @SubscribeEvent
    public static void onStartAbsorption(LivingEntityUseItemEvent.Start event) {
        if (event.getEntity() instanceof Player player && !canAbsorb(player, event.getItem())) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onAbsorbCharacteristic(LivingEntityUseItemEvent.Finish event) {
        if (!(event.getEntity() instanceof Player player) || player.level().isClientSide()) return;

        ItemStack stack = event.getItem();
        if (!(stack.getItem() instanceof CharacteristicItem || stack.getItem() instanceof ModPotionItem)) return;
        if (!canAbsorb(player, stack)) {
            event.setResultStack(stack.copy());
            return;
        }
        var data = player.getData(ModAttachments.PLAYER_DATA.get());

        // 仅吞服确实存在的纯特性，保留同序列的重复份数。
        var features = stack.get(ModDataComponents.AGGREGATED_FEATURES.get());
        if (stack.is(ModItems.AGGREGATED_CHARACTERISTIC.get()) && features != null) {
            player.displayClientMessage(Component.translatable("message.lordofmysteries.absorption.start"), true);
            data.addContamination(features);
            // 吞服聚合特性本身会导致失控，创造模式仅免除理智损失。
            MysticalCost.of(player, 0, data.getSanity()).apply(data);
            startMadness(player, data, "message.lordofmysteries.sanity.collapse.aggregated");
            if (player instanceof ServerPlayer serverPlayer) {
                syncAllData(serverPlayer, data);
            }
            return;
        }

        // 2. 处理单体非凡特性/魔药物品
        if (!stack.has(ModDataComponents.PATHWAY.get()) || !stack.has(ModDataComponents.SEQUENCE.get())) return;

        String itemPathway = stack.get(ModDataComponents.PATHWAY.get());
        Integer itemSequence = stack.get(ModDataComponents.SEQUENCE.get());
        if (itemPathway == null || itemSequence == null) return;

        boolean isPotion = stack.getItem() instanceof ModPotionItem;

        executeAbsorptionLogic(player, data, itemPathway, itemSequence, isPotion);
    }

    /**
     * 执行吸收逻辑的核心方法
     * 根据玩家当前状态判断是凡人首次吸收还是非凡者继续吸收
     *
     * @param player   吸收玩家
     * @param data     玩家非凡数据
     * @param pathway  吸收的途径 ID
     * @param seq      吸收的序列号
     * @param isPotion 是否为魔药（而非原始特性）
     */
    private static void executeAbsorptionLogic(Player player, PlayerData data, String pathway, int seq, boolean isPotion) {
        int ticksBefore = data.getSdcTicks();
        MysticalCost cost = MysticalCost.of(player, 0, calculateSanityPenalty(seq, isPotion));

        // 只有实际消耗理智时，才要求扣除后仍有剩余。
        if (cost.sanity() > 0 && data.getSanity() <= cost.sanity()) {
            player.displayClientMessage(Component.translatable("message.lordofmysteries.sanity.insufficient"), true);
            handleContaminationAndMadness(player, data, pathway, seq);
            if (player instanceof ServerPlayer serverPlayer) {
                syncAllData(serverPlayer, data);
            }
            return;
        }

        // 判断是否为凡人首次走上超凡道路
        if (isMortal(data)) {
            handleNormalHumanAbsorption(player, data, pathway, seq, isPotion);
        } else {
            handleBeyonderAbsorption(player, data, pathway, seq, isPotion);
        }

        // 扣除理智值
        cost.apply(data);

        // 堆叠成功会降低理智上限。此时特性已入账，理智归零只触发失控。
        if (cost.sanity() > 0 && data.getSanity() <= 0) {
            if (ticksBefore == -1 && data.getSdcTicks() != -1) {
                player.displayClientMessage(Component.translatable("message.lordofmysteries.sanity.collapse.irreversible"), true);
            } else if (ticksBefore == -1) {
                triggerMadnessOnSanityZero(player, data);
            }
        }
        if (player instanceof ServerPlayer serverPlayer) {
            syncAllData(serverPlayer, data);
        }
    }

    /**
     * 处理凡人首次吸收的逻辑
     * 检查仪式条件、计算成功概率、写入超凡状态
     */
    private static void handleNormalHumanAbsorption(Player player, PlayerData data, String pathway, int seq, boolean isPotion) {
        if (!MysticalRitualManager.checkAndConsumeRitual(player, data, pathway, seq)) {
            String pathKey = "pathway." + LordofMysteries.MODID + "." + pathway.toLowerCase();
            player.displayClientMessage(Component.translatable("message.lordofmysteries.rejection.mortal", Component.translatable(pathKey)), true);
            handleContaminationAndMadness(player, data, pathway, seq);
            return;
        }

        double chance = advancementChance(data, pathway, seq, isPotion);

        if (player.level().random.nextDouble() < chance) {
            String pathKey = "pathway." + LordofMysteries.MODID + "." + pathway.toLowerCase();
            player.displayClientMessage(Component.translatable("message.lordofmysteries.potion.consumed", Component.translatable(pathKey), seq), true);

            advance(player, data, pathway, seq);
        } else {
            handleContaminationAndMadness(player, data, pathway, seq);
        }
    }

    private static boolean isMortal(PlayerData data) {
        return "none".equals(data.getCurrentPathway()) || data.getCurrentSequence() >= 10;
    }

    /** 理智与仪式另行检查。凡人首次服药和非凡者逐级晋升分别计算。 */
    public static double advancementChance(PlayerData data, String pathway, int seq, boolean isPotion) {
        if (seq < 0 || seq > 9) return 0;
        if (isMortal(data)) {
            return isPotion ? mortalPotionChance(seq) : calculateRawCharacteristicChance(seq);
        }
        if (data.getCurrentSequence() - 1 != seq) return 0;
        boolean same = pathway.equals(data.getCurrentPathway());
        double chance = data.getDigestionRatio();
        if (!isPotion) {
            // 直接吞服原始特性仍沿用原有风险，不享受完全消化后的魔药保底。
            return same ? Math.min(1.0, calculateRawCharacteristicChance(seq) * (chance + 0.1)) : 0;
        }
        if (same) return chance;
        return chance * (PathwayRegistry.areAdjacent(data.getCurrentPathway(), pathway) ? 0.8 : 0.5);
    }

    private static void handleBeyonderAbsorption(Player player, PlayerData data, String pathway, int seq, boolean isPotion) {
        if (seq == data.getCurrentSequence() - 1) {
            double chance = advancementChance(data, pathway, seq, isPotion);
            if (chance > 0 && !MysticalRitualManager.checkAndConsumeRitual(player, data, pathway, seq)) {
                player.displayClientMessage(Component.translatable("message.lordofmysteries.rejection.beyonder", seq), true);
            } else if (chance > 0 && player.level().random.nextDouble() < chance) {
                boolean cross = !data.getCurrentPathway().equals(pathway);
                advance(player, data, pathway, seq);
                player.displayClientMessage(cross
                        ? Component.translatable("message.lordofmysteries.cross_pathway.success",
                                Component.translatable("pathway.lordofmysteries." + pathway), seq)
                        : Component.translatable("message.lordofmysteries.upgrade.success", seq), true);
                return;
            }
        } else if (isPotion && data.getAbilities().has(pathway, seq) && !data.getAbilities().owns(pathway, seq)) {
            // 补全只改变能力来源，不能触发低序列的晋升回调、重置消化或充满灵性。
            if (player.level().random.nextDouble() < AbilityProfile.RESTORATION_CHANCE) {
                data.addAbsorbedRecord(pathway, seq);
                autoLearnRecipe(player, pathway, seq);
                player.displayClientMessage(Component.translatable("message.lordofmysteries.ability.restored",
                        Component.translatable("sequence.lordofmysteries." + pathway + "." + seq)), true);
                return;
            }
        } else if (seq > 0 && seq >= data.getCurrentSequence() && data.getCurrentPathway().equals(pathway)
                && data.getAbilities().owns(pathway, seq)) {
            handleSameSequenceStacking(player, data, pathway, seq);
            return;
        }
        handleContaminationAndMadness(player, data, pathway, seq);
    }

    private static void advance(Player player, PlayerData data, String pathway, int seq) {
        data.setCurrentPathway(pathway);
        data.setCurrentSequence(seq);
        data.addAbsorbedRecord(pathway, seq);
        data.setDigestion(0);
        initializeSequence(player, data);
    }

    /** 晋升与管理员设置身份共用初始化流程，旧途径的被动由能力记录保留。 */
    static void initializeSequence(Player player, PlayerData data) {
        String pathway = data.getCurrentPathway();
        int seq = data.getCurrentSequence();
        data.setSameSeqStackCount(0);
        data.setMaxSpirituality(getFallbackSpirituality(seq));
        invokeOnAbsorbed(player, pathway, seq);
        setCharacteristicStacks(data, data.countCharacteristicStacks());
        data.setSpirituality(data.getMaxSpiritual());
        autoLearnRecipe(player, pathway, seq);
    }

    private static int getFallbackSpirituality(int sequence) {
        return switch (sequence) {
            case 9 -> 100;
            case 8 -> 200;
            case 7 -> 350;
            case 6 -> 500;
            case 5 -> 750;
            case 4 -> 1000;
            case 3 -> 2000;
            case 2 -> 4000;
            case 1 -> 8000;
            case 0 -> 15000;
            default -> 100;
        };
    }

    /**
     * 处理同序列堆叠吸收逻辑
     * <p>
     * <b>成功率：</b>1/N（N 为吸收后的总份数）。已有 1 份再喝 = 1/2 = 50%，已有 2 份再喝 = 1/3 ≈ 33%
     * <b>前提：</b>需要消耗理智时，扣除后必须 > 0（由 executeAbsorptionLogic 预先校验）
     * <p>
     * <b>成功后属性变更（以单份为基准）：</b>
     * <ul>
     *   <li>灵性上限 +10%/份（2份=110%, 3份=120%...）</li>
     *   <li>能力消耗 -10%/份（2份=90%, 3份=80%...）</li>
     *   <li>能力强度 +10%/份</li>
     *   <li>消化度上限 ×N</li>
     *   <li>理智上限 -20%/份（2份=80, 3份=60, 4份=40...）</li>
     * </ul>
     */
    private static void handleSameSequenceStacking(Player player, PlayerData data, String pathway, int seq) {
        int currentStack = data.getSameSeqStackCount();
        int newTotal = currentStack + 2; // N = 已有份数 + 新吸收的 1 份
        double successRate = 1.0 / newTotal;

        if (player.level().random.nextDouble() < successRate) {
            data.addAbsorbedRecord(pathway, seq);
            int newCount = currentStack + 1; // 新的堆叠次数
            setCharacteristicStacks(data, newCount);

            player.displayClientMessage(Component.translatable("message.lordofmysteries.characteristic.stack", seq), true);
            player.displayClientMessage(Component.translatable("message.lordofmysteries.stack.detail",
                    newCount + 1,
                    String.format("%.0f%%", data.getStackPowerMultiplier() * 100),
                    String.format("%.0f%%", (1 - 0.1 * newCount) * 100),
                    data.getMaxSanity()), true);
        } else {
            handleContaminationAndMadness(player, data, pathway, seq);
        }
    }

    static void setCharacteristicStacks(PlayerData data, int stacks) {
        int baseSpirituality = Math.round(data.getMaxSpiritual() / data.getStackPowerMultiplier());
        data.setSameSeqStackCount(stacks);
        data.setMaxSpirituality(Math.round(baseSpirituality * data.getStackPowerMultiplier()));
        data.setMaxSanity(Math.max(1, (int) Math.round(100 * (1 - 0.2 * stacks))));
        data.setSpirituality(data.getSpirituality());
        data.setSanity(data.getSanity());
        data.setDigestion(data.getDigestion());
    }

    /**
     * 处理污染与失控逻辑
     * 赋予负面效果、启动失控倒计时
     */
    private static void handleContaminationAndMadness(Player player, PlayerData data, String pathway, int sequence) {
        data.addContamination(List.of(pathway + ":" + sequence));
        startMadness(player, data, "message.lordofmysteries.contamination.loss_of_control");
    }

    /**
     * 理智归零即时失控（能力扣除理智后调用，如知识载体占卜）
     * 与玩家Tick理智兜底逻辑保持一致：提示崩溃、施加负面效果并启动失控倒计时
     * <p>
     * 注意：不记录污染来源（区别于吸收失败的失控，避免污染历史混入占卜配方）
     *
     * @param player 失控玩家
     * @param data   玩家非凡数据
     */
    public static void triggerMadnessOnSanityZero(Player player, PlayerData data) {
        startMadness(player, data, "message.lordofmysteries.sanity.collapse.immediate");
    }

    private static void startMadness(Player player, PlayerData data, String messageKey) {
        player.displayClientMessage(Component.translatable(messageKey), true);
        player.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 300, 0));
        player.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 300, 0));
        data.setSdcTicks(300); // 15 秒失控倒计时
    }

    /**
     * 调用序列的 onAbsorbed 回调
     * 用于触发序列专属的晋升逻辑（如设置灵性上限、赋予被动能力等）
     *
     * @param player  吸收成功的玩家
     * @param pathway 途径 ID
     * @param seq     序列号
     */
    public static void invokeOnAbsorbed(Player player, String pathway, int seq) {
        AbstractPathway pathwayObj = PathwayRegistry.get(pathway);
        if (pathwayObj != null) {
            ISequence sequenceObj = pathwayObj.getSequence(seq);
            if (sequenceObj != null) {
                sequenceObj.onAbsorbed(player);
            }
        }
    }

    /**
     * 调用序列的 onRemoved 回调
     * 用于触发序列专属的移除逻辑（如回退灵性上限、剥离被动能力等）
     *
     * @param player  失去序列的玩家
     * @param pathway 途径 ID
     * @param seq     序列号
     */
    public static void invokeOnRemoved(Player player, String pathway, int seq) {
        var previous = player.getData(ModAttachments.PLAYER_DATA).getAbilities();
        for (var other : PathwayRegistry.getAllPathways()) {
            String id = other.getRegistryName().getPath();
            if (!id.equals(pathway)) other.clearPassives(player, previous.highestSequence(id));
        }
        AbstractPathway pathwayObj = PathwayRegistry.get(pathway);
        if (pathwayObj != null) {
            // 回退灵性上限仅执行当前序列的回调，低序列只清理继承的被动。
            pathwayObj.clearPassives(player, seq + 1);
            ISequence sequenceObj = pathwayObj.getSequence(seq);
            if (sequenceObj != null) {
                sequenceObj.onRemoved(player);
            }
        }
    }


    /** 魔药说明和服务端扣费使用相同的理智门槛。 */
    public static int calculateSanityPenalty(int seq) {
        return calculateSanityPenalty(seq, true);
    }

    private static int calculateSanityPenalty(int seq, boolean isPotion) {
        return switch (seq) {
            case 9, 8, 7 -> 40;
            case 6, 5, 4 -> 80;
            case 3, 2, 1 -> isPotion ? 90 : 150;
            case 0 -> isPotion ? 95 : 500;
            default -> 500;
        };
    }

    /** 凡人从序列 9 入门必定成功。直饮序列 8 为 1/20，此后每高一级再除以 5。 */
    public static double mortalPotionChance(int seq) {
        if (seq < 0 || seq > 9) return 0;
        if (seq == 9) return 1;
        return 1.0 / (20 * Math.pow(5, 8 - seq));
    }

    /** 根据序列号计算原始特性吸收成功率：极低，远低于魔药 */
    private static double calculateRawCharacteristicChance(int seq) {
        return switch (seq) {
            case 9 -> 0.20;
            case 8 -> 0.01;
            case 7 -> 0.0005;
            case 6, 5 -> 0.00001;
            default -> 0.0;
        };
    }

    /**
     * 同步所有神秘学数据到客户端
     * 发送理智、灵性、消化度、途径/序列、灵视状态五个数据包
     *
     * @param player 目标玩家
     * @param data   玩家非凡数据
     */
    public static void syncAllData(ServerPlayer player, PlayerData data) {
        PacketDistributor.sendToPlayer(player, new SyncSanityPacket(data.getSanity(), data.getMaxSanity()));
        PacketDistributor.sendToPlayer(player, new SyncSpiritualityPacket(data.getSpirituality(), data.getMaxSpiritual()));
        PacketDistributor.sendToPlayer(player, new SyncDigestionPacket(data.getDigestion(), data.getEffectiveMaxDigestion()));
        PacketDistributor.sendToPlayer(player, new SyncPathwayPacket(data.getCurrentPathway(), data.getCurrentSequence(), data.getAbilities()));
        // 👁️ 同步灵视状态，确保客户端登录/定期兑底时灵视 HUD 和实体发光正确渲染
        PacketDistributor.sendToPlayer(player, new SyncVisionPacket(data.isVisionActive()));
    }

    /**
     * 自动学习魔药配方
     * 玩家在成功吸收特性/魔药晋升后，自动习得对应途径序列的配方知识
     *
     * @param player  晋升成功的玩家
     * @param pathway 途径 ID
     * @param seq     序列号
     */
    public static void autoLearnRecipe(Player player, String pathway, int seq) {
        LearnedRecipesData learned = player.getData(ModAttachments.LEARNED_RECIPES.get());
        if (!learned.hasLearned(pathway, seq)) {
            learned.learn(pathway, seq);
            player.setData(ModAttachments.LEARNED_RECIPES.get(), learned);
            if (player instanceof ServerPlayer serverPlayer) {
                PacketDistributor.sendToPlayer(serverPlayer, new SyncLearnedRecipesPacket(learned.getAll()));
            }
        }
    }
}
