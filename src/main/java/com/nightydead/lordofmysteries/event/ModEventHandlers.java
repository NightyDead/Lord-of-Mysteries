package com.nightydead.lordofmysteries.event;

import com.nightydead.lordofmysteries.LordofMysteries;
import com.nightydead.lordofmysteries.block.AlchemyCauldronBlock;
import com.nightydead.lordofmysteries.block.AlchemyCauldronBlockEntity;
import com.nightydead.lordofmysteries.data.LearnedRecipesData;
import com.nightydead.lordofmysteries.data.ModAttachments;
import com.nightydead.lordofmysteries.data.ModDataComponents;
import com.nightydead.lordofmysteries.data.PlayerData;
import com.nightydead.lordofmysteries.entity.IndestructibleItemEntity;
import com.nightydead.lordofmysteries.entity.LostControlEntity;
import com.nightydead.lordofmysteries.entity.ModEntities;
import com.nightydead.lordofmysteries.item.ModItems;
import com.nightydead.lordofmysteries.item.custom.CharacteristicItem;
import com.nightydead.lordofmysteries.item.custom.MainMaterialItem;
import com.nightydead.lordofmysteries.item.custom.ModPotionItem;
import com.nightydead.lordofmysteries.item.custom.RitualDaggerItem;
import com.nightydead.lordofmysteries.pathway.PathwayRegistry;
import com.nightydead.lordofmysteries.pathway.impl.demoness.Seq9Assassin;
import com.nightydead.lordofmysteries.pathway.impl.fool.FoolPathway;
import com.nightydead.lordofmysteries.pathway.impl.fool.Seq9Seer;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.PacketDistributor;
import com.nightydead.lordofmysteries.network.SyncVisionPacket;
import com.nightydead.lordofmysteries.network.SyncLearnedRecipesPacket;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * 模组事件处理器类
 * 统一处理玩家登录、Tick调度、死亡、掉落物、实体生成等核心游戏事件
 * 通过 @EventBusSubscriber 注解自动注册到模组事件总线
 */
@EventBusSubscriber(modid = LordofMysteries.MODID)
public class ModEventHandlers {

    /** 灵视灵性消耗频率：每 8 tick（0.4秒）消耗 2 点灵性（约 5点/秒，100点 ~20秒耗尽） */
    private static final int VISION_SPIRITUALITY_DRAIN_INTERVAL = 8;
    /** 灵视每次消耗的灵性点数 */
    private static final int VISION_SPIRITUALITY_DRAIN_AMOUNT = 2;

    /**
     * 玩家登录事件 - 在玩家加入世界时同步所有神秘学数据到客户端
     *
     * @param event 玩家登录事件
     */
    @SubscribeEvent
    public static void onPlayerJoin(PlayerEvent.PlayerLoggedInEvent event) {
        if (!event.getEntity().level().isClientSide && event.getEntity() instanceof ServerPlayer serverPlayer) {
            ModMysticalMechanics.syncAllData(serverPlayer, serverPlayer.getData(ModAttachments.PLAYER_DATA.get()));
            // 同步已学配方到客户端
            LearnedRecipesData learned = serverPlayer.getData(ModAttachments.LEARNED_RECIPES.get());
            PacketDistributor.sendToPlayer(serverPlayer, new SyncLearnedRecipesPacket(learned.getAll()));
        }
    }

    /**
     * 玩家 Tick 事件 - 每游戏刻执行神秘学系统调度
     * 包括：序列能力调度、失控倒计时、自然恢复机制、定期数据同步
     *
     * @param event 玩家 Tick 事件
     */
    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        if (player.level().isClientSide || !player.isAlive()) return;

        if (player.isSpectator()) {
            if (player.hasData(ModAttachments.ASSASSIN_STATE)) Seq9Assassin.clear(player);
            if (player.tickCount % 20 == 0) Seq9Seer.clearSenses(player);
            return;
        }

        var data = player.getData(ModAttachments.PLAYER_DATA.get());
        String currentPathwayId = data.getCurrentPathway();
        int currentSeqNum = data.getCurrentSequence();

        if (player.tickCount % 20 == 0 && !FoolPathway.isSeer(currentPathwayId, currentSeqNum)) {
            Seq9Seer.clearSenses(player);
        }

        // 1. 执行序列能力 Tick调度
        if (currentPathwayId != null && !currentPathwayId.equalsIgnoreCase("none") && currentSeqNum < 10) {
            var pathwayObj = PathwayRegistry.get(currentPathwayId);
            if (pathwayObj != null) pathwayObj.tick(player, currentSeqNum);
        }

        // 2. 失控倒计时调度（生存模式专用）
        if (!player.isCreative()) {
            int ticksLeft = data.getSdcTicks();
            if (ticksLeft > 0) {
                data.setSdcTicks(ticksLeft - 1);
                if (ticksLeft % 60 == 0) {
                    player.displayClientMessage(Component.translatable("message.lordofmysteries.madness.whisper"), true);
                }
                if (data.getSdcTicks() <= 0) {
                    data.setSdcTicks(-2); // 触发生成倒计时锁
                    player.displayClientMessage(Component.translatable("message.lordofmysteries.madness.failed"), true);
                    player.hurt(player.damageSources().outOfBorder(), Float.MAX_VALUE);
                }
            }
        }

        // 3. 理智惩罚效果（生存模式专用）
        if (!player.isCreative()) {
            int sanity = data.getSanity();
            if (sanity > 0) {
                // 理智低于20：反胃
                if (sanity < 20 && player.tickCount % 100 == 0) {
                    player.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 200, 0));
                }
                // 理智低于10：失明（同时仍受反胃影响）
                if (sanity < 10 && player.tickCount % 100 == 0) {
                    player.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 200, 0));
                }
            } else if (data.getSdcTicks() == -1) {
                // 理智归零：触发失控倒计时
                data.setSdcTicks(300);
                player.displayClientMessage(
                        Component.translatable("message.lordofmysteries.sanity.collapse.immediate"), true);
            }
        }

        // 4. 自然恢复机制（200t恢复理智，40t恢复灵性）
        if (player.tickCount % 200 == 0 && data.getSanity() < data.getMaxSanity()
                && (data.getSdcTicks() == -1 || player.isCreative())) {
            data.setSanity(data.getSanity() + 1);
        }

        // 灵视激活时暂停自然灵性恢复，避免与消耗抵消导致无代价使用
        if (player.tickCount % 40 == 0 && !data.isVisionActive()) {
            int maxSp = data.getMaxSpiritual();
            if (maxSp > 0 && data.getSpirituality() < maxSp) {
                data.addSpirituality(Math.max(1, (int) (maxSp * 0.05f)));
            }
        }

        // 5. 定期兜底数据传输（合并优化减少发包）
        if (player.tickCount % 20 == 0 && player instanceof ServerPlayer serverPlayer) {
            ModMysticalMechanics.syncAllData(serverPlayer, data);
        }

        // 6. 灵视灵性消耗
        handleVisionDrain(player, data);
    }

    /**
     * 服务端灵视灵性消耗处理
     * 灵视激活时持续消耗灵性，灵性耗尽时自动关闭灵视并施加反胃 + 失明 debuff
     *
     * @param player 当前 Tick 的玩家
     * @param data   玩家非凡数据
     */
    private static void handleVisionDrain(Player player, PlayerData data) {
        if (player.level().isClientSide()) return;

        boolean visionActive = data.isVisionActive();
        if (!visionActive) return;

        // ==================== 🔮 灵视灵性消耗机制 ====================
        // 灵视持续消耗灵性：每 8 tick（0.4秒）消耗 2 点灵性，约 20 秒耗尽
        if (player.tickCount % VISION_SPIRITUALITY_DRAIN_INTERVAL == 0 && !player.isCreative()) {
            int currentSp = data.getSpirituality();
            if (currentSp > 0) {
                data.addSpirituality(-VISION_SPIRITUALITY_DRAIN_AMOUNT);
            }

            // 灵性耗尽：自动关闭灵视 + 施加头晕眼花 debuff
            if (data.getSpirituality() <= 0) {
                data.setVisionActive(false);
                player.setData(ModAttachments.PLAYER_DATA.get(), data);

                // 同步灵视关闭状态到客户端
                if (player instanceof ServerPlayer serverPlayer) {
                    PacketDistributor.sendToPlayer(serverPlayer, new SyncVisionPacket(false));
                }

                // 施加反胃 + 失明效果（头晕眼花），持续 10 秒（200 tick）
                player.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 200, 0));
                player.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 200, 0));

                player.displayClientMessage(Component.translatable("message.lordofmysteries.vision.spirituality_exhausted"), true);
                return; // 灵视已关闭
            }
        }

        // 灵性为 0 但灵视仍激活（极端情况兜底）：强制关闭 + debuff
        if (data.getSpirituality() <= 0 && !player.isCreative()) {
            data.setVisionActive(false);
            player.setData(ModAttachments.PLAYER_DATA.get(), data);
            if (player instanceof ServerPlayer serverPlayer) {
                PacketDistributor.sendToPlayer(serverPlayer, new SyncVisionPacket(false));
            }
            player.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 200, 0));
            player.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 200, 0));
            player.displayClientMessage(Component.translatable("message.lordofmysteries.vision.spirituality_exhausted"), true);
            return;
        }
    }

    /**
     * 失控死亡时将特性移交给失控者。生成失败或普通死亡时直接析出特性。
     */
    @SubscribeEvent
    public static void onPlayerDrops(LivingDropsEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.isAlive()) return;

        var data = player.getData(ModAttachments.PLAYER_DATA.get());
        var history = data.getAbsorbedCharacteristics();
        boolean lostControl = data.getSdcTicks() == -2;
        boolean hasCharacteristics = !history.isEmpty();
        if (!lostControl && !hasCharacteristics) return;

        boolean transferred = lostControl && spawnLostControlMob(player, history);
        if (hasCharacteristics && !transferred) {
            dropCharacteristics(event, history);
        }
        ModMysticalMechanics.invokeOnRemoved(player, data.getCurrentPathway(), data.getCurrentSequence());
        data.reset();
        if (hasCharacteristics) {
            String message = transferred
                    ? "message.lordofmysteries.characteristic.transferred"
                    : "message.lordofmysteries.characteristic.dropped";
            player.displayClientMessage(Component.translatable(message), true);
        }
    }

    /**
     * 玩家克隆事件 - 在玩家重生或维度转移时复制神秘学数据到新实例
     *
     * @param event 玩家克隆事件
     */
    @SubscribeEvent
    public static void onPlayerClone(PlayerEvent.Clone event) {
        var oldData = event.getOriginal().getData(ModAttachments.PLAYER_DATA.get());
        var newData = event.getEntity().getData(ModAttachments.PLAYER_DATA.get());

        newData.setCurrentPathway(oldData.getCurrentPathway());
        newData.setCurrentSequence(oldData.getCurrentSequence());
        newData.setMaxSanity(oldData.getMaxSanity());
        newData.setMaxSpirituality(oldData.getMaxSpiritual());
        newData.setSpirituality(oldData.getSpirituality());
        newData.setSameSeqStackCount(oldData.getSameSeqStackCount());
        newData.setDigestion(oldData.getDigestion());
        newData.setAbsorbedCharacteristics(new ArrayList<>(oldData.getAbsorbedCharacteristics()));

        if (event.isWasDeath()) {
            newData.setSanity(newData.getMaxSanity());
            newData.setSdcTicks(-1);
        } else {
            newData.setSanity(oldData.getSanity());
            newData.setSdcTicks(oldData.getSdcTicks());
        }

        // 复制已学配方（死亡不掉知识，符合原著设定）
        var oldLearned = event.getOriginal().getData(ModAttachments.LEARNED_RECIPES.get());
        var newLearned = event.getEntity().getData(ModAttachments.LEARNED_RECIPES.get());
        newLearned.setAll(oldLearned.getAll());

        if (event.getEntity() instanceof ServerPlayer serverPlayer) {
            ModMysticalMechanics.syncAllData(serverPlayer, newData);
            PacketDistributor.sendToPlayer(serverPlayer, new SyncLearnedRecipesPacket(newLearned.getAll()));
        }
    }

    /**
     * 在服务端以非凡掉落实体替换原版的魔药、特性和主材掉落。
     *
     * @param event 实体加入世界事件
     */
    @SubscribeEvent
    public static void onEntityJoinLevel(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide() || !(event.getEntity() instanceof ItemEntity itemEntity)
                || itemEntity instanceof IndestructibleItemEntity) {
            return;
        }

        ItemStack stack = itemEntity.getItem();
        var item = stack.getItem();
        if (item instanceof ModPotionItem || item instanceof CharacteristicItem || item instanceof MainMaterialItem) {
            IndestructibleItemEntity customEntity = new IndestructibleItemEntity(
                    event.getLevel(), itemEntity.getX(), itemEntity.getY(), itemEntity.getZ(), stack
            );
            customEntity.setDeltaMovement(itemEntity.getDeltaMovement());
            customEntity.setTarget(itemEntity.getTarget());
            customEntity.setPickUpDelay(40);

            if (event.getLevel().addFreshEntity(customEntity)) {
                event.setCanceled(true);
            }
        }
    }

    /**
     * 玩家右键方块事件 - 处理仪式匕首与炼药锅的交互
     * 手持仪式匕首 shift+右键炼药锅时，普通人也能注入灵性触发酿造
     * 永远阻止匕首被当作材料放入炼药锅
     */
    @SubscribeEvent
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        // 只在服务端处理实际逻辑
        if (event.getLevel().isClientSide()) return;

        ItemStack stack = event.getItemStack();
        if (!(stack.getItem() instanceof RitualDaggerItem)) return;

        // 只拦截炼药锅交互
        BlockPos pos = event.getPos();
        BlockState state = event.getLevel().getBlockState(pos);
        if (!(state.getBlock() instanceof AlchemyCauldronBlock)) return;

        BlockEntity be = event.getLevel().getBlockEntity(pos);
        if (!(be instanceof AlchemyCauldronBlockEntity cauldron)) return;

        Player player = event.getEntity();

        // shift+右键 + 锅内有物品且未酿造 → 触发酿造
        if (player.isShiftKeyDown() && !cauldron.isEmpty() && !cauldron.isBrewed()) {
            cauldron.triggerBrew(player);
            int newState = cauldron.getBrewState();
            event.getLevel().setBlock(pos, state.setValue(AlchemyCauldronBlock.BREW_STATE, newState),
                    Block.UPDATE_ALL);
            player.displayClientMessage(Component.translatable(
                    "message.lordofmysteries.ritual_dagger.cauldron_brew"), true);
        }

        // 始终取消事件，防止匕首被当作材料误吞
        event.setCanceled(true);
    }

    /**
     * 生物死亡掉落事件 - 将失控者携带的非凡特性以聚合特性物品形式掉落
     * 同时兼容旧存档中仍携带特性的失控僵尸。
     *
     * @param event 生物掉落事件
     */
    @SubscribeEvent
    public static void onMadnessDrops(LivingDropsEvent event) {
        LivingEntity entity = event.getEntity();
        if (entity.level().isClientSide()) return;
        if (entity instanceof LostControlEntity lostControl) {
            dropCharacteristics(event, lostControl.getCharacteristics());
        } else if (entity instanceof Zombie zombie && zombie.getPersistentData().getBoolean("lordofmysteries.madness")) {
            // 兼容旧存档中仍携带特性的失控僵尸。
            String joined = zombie.getPersistentData().getString("lordofmysteries.chars");
            dropCharacteristics(event, Arrays.stream(joined.split(";")).filter(s -> !s.isEmpty()).toList());
        }
    }

    /**
     * 将一组非凡特性条目打包为聚合特性物品并加入掉落列表
     *
     * @param event           生物掉落事件
     * @param characteristics 特性条目列表（格式 "途径:序列"）
     */
    private static void dropCharacteristics(LivingDropsEvent event, List<String> characteristics) {
        if (characteristics.isEmpty()) return;

        LivingEntity entity = event.getEntity();
        ItemStack stack = new ItemStack(ModItems.AGGREGATED_CHARACTERISTIC.get());
        stack.set(ModDataComponents.AGGREGATED_FEATURES.get(), List.copyOf(characteristics));
        event.getDrops().add(new ItemEntity(entity.level(), entity.getX(), entity.getY() + 0.5, entity.getZ(), stack));
    }

    /**
     * 在玩家死亡位置生成携带其特性的失控者
     * 复制玩家皮肤档案与名称，并写入特性列表供击杀后归还。
     *
     * @param player          死亡玩家
     * @param characteristics 玩家吸收过的特性列表
     * @return 生成成功返回 true
     */
    private static boolean spawnLostControlMob(ServerPlayer player, List<String> characteristics) {
        var level = player.serverLevel();
        LostControlEntity mob = ModEntities.LOST_CONTROL.get().create(level);
        if (mob == null) return false;

        mob.moveTo(player.getX(), player.getY(), player.getZ(), player.getYRot(), player.getXRot());
        mob.setSourceProfile(player.getGameProfile());
        mob.setCharacteristics(characteristics);
        mob.setCustomName(Component.translatable("entity.lordofmysteries.lost_control.named", player.getGameProfile().getName()));
        mob.setCustomNameVisible(true);
        return level.addFreshEntity(mob);
    }
}
