package com.nightydead.lordofmysteries.event;

import com.nightydead.lordofmysteries.LordofMysteries;
import com.nightydead.lordofmysteries.block.ModBlocks;
import com.nightydead.lordofmysteries.data.Herb;
import com.nightydead.lordofmysteries.data.KnowledgeProgress;
import com.nightydead.lordofmysteries.data.KnowledgeProgress.CliffClue;
import com.nightydead.lordofmysteries.data.ModAttachments;
import com.nightydead.lordofmysteries.data.SurveyJournal;
import com.nightydead.lordofmysteries.entity.SerpentBird;
import com.nightydead.lordofmysteries.network.SyncKnowledgeProgressPacket;
import com.nightydead.lordofmysteries.survey.SurveyMap;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerListener;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerContainerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/** 背包用原版变动通知，野外见闻按玩家的实际视线记录。 */
@EventBusSubscriber(modid = LordofMysteries.MODID)
public class KnowledgeEvents {
    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) startTracking(player);
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) startTracking(player);
    }

    private static void startTracking(ServerPlayer player) {
        // 原版此时已完成背包初始化，主动补录旧存档里已有的草药，一次发出全部进度。
        var progress = player.getData(ModAttachments.KNOWLEDGE_PROGRESS.get());
        var inventory = player.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            Herb herb = Herb.from(inventory.getItem(i));
            if (herb != null) progress = progress.discover(herb);
        }
        sync(player, progress);
        player.inventoryMenu.addSlotListener(new InventoryListener(player));
    }

    @SubscribeEvent
    public static void onObserve(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.isSpectator() || !player.isAlive()
                || (player.tickCount + player.getId()) % 10 != 0) return;
        var progress = player.getData(ModAttachments.KNOWLEDGE_PROGRESS);
        if (progress.cliffClue() == CliffClue.NEST
                || player.getData(ModAttachments.LEARNED_RECIPES).hasLearned("demoness", 9)) return;

        if (player.pick(12, 1, false) instanceof BlockHitResult hit && hit.getType() == HitResult.Type.BLOCK
                && player.level().getBlockState(hit.getBlockPos()).is(ModBlocks.SERPENT_BIRD_NEST.get())) {
            sync(player, progress.discover(CliffClue.NEST));
            return;
        }
        if (progress.cliffClue() != CliffClue.RUMOR) return;
        var eye = player.getEyePosition();
        var view = player.getLookAngle();
        // 飞鸟无需精确对准准星。只记录视线前方、没有被岩壁遮住的活鸟。
        for (var bird : player.level().getEntitiesOfClass(SerpentBird.class, player.getBoundingBox().inflate(32))) {
            if (!bird.isAlive() || bird.isInvisibleTo(player) || player.distanceToSqr(bird) > 32 * 32) continue;
            if (view.dot(bird.getEyePosition().subtract(eye).normalize()) >= 0.82 && player.hasLineOfSight(bird)) {
                sync(player, progress.discover(CliffClue.BIRD));
                return;
            }
        }
    }

    // 快速右击可能发生在两次观察之间，先发现空巢也应能读到残页。
    @SubscribeEvent
    public static void onInspectNest(PlayerInteractEvent.RightClickBlock event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.isSpectator()
                || !event.getLevel().getBlockState(event.getPos()).is(ModBlocks.SERPENT_BIRD_NEST.get())) return;
        var progress = player.getData(ModAttachments.KNOWLEDGE_PROGRESS);
        if (progress.cliffClue() != CliffClue.NEST) sync(player, progress.discover(CliffClue.NEST));
    }

    @SubscribeEvent
    public static void onOpen(PlayerContainerEvent.Open event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            event.getContainer().addSlotListener(new InventoryListener(player));
        }
    }

    @SubscribeEvent
    public static void onClose(PlayerContainerEvent.Close event) {
        if (event.getEntity() instanceof ServerPlayer player && event.getContainer() != player.inventoryMenu) {
            event.getContainer().removeSlotListener(new InventoryListener(player));
        }
    }

    private static KnowledgeProgress collect(KnowledgeProgress progress, ItemStack stack) {
        Herb herb = Herb.from(stack);
        if (herb != null) return progress.discover(herb);
        SurveyMap map = SurveyMap.read(stack);
        return map == null ? progress : progress.withJournal(progress.journal().record(map, false));
    }

    public static void recordSurvey(ServerPlayer player, SurveyMap map) {
        var current = player.getData(ModAttachments.KNOWLEDGE_PROGRESS);
        updateJournal(player, current.journal().record(map, true));
    }

    public static void updateJournal(ServerPlayer player, SurveyJournal journal) {
        var current = player.getData(ModAttachments.KNOWLEDGE_PROGRESS);
        var updated = current.withJournal(journal);
        if (updated != current) sync(player, updated);
    }

    private static void sync(ServerPlayer player, KnowledgeProgress progress) {
        player.setData(ModAttachments.KNOWLEDGE_PROGRESS.get(), progress);
        PacketDistributor.sendToPlayer(player, new SyncKnowledgeProgressPacket(progress));
    }

    private record InventoryListener(ServerPlayer player) implements ContainerListener {
        @Override
        public void slotChanged(AbstractContainerMenu menu, int index, ItemStack stack) {
            // 只认玩家自己的格子。打开箱子或预览交易、合成产物不会解锁。
            if (menu.getSlot(index).container != player.getInventory()) return;
            var progress = player.getData(ModAttachments.KNOWLEDGE_PROGRESS.get());
            var updated = collect(progress, stack);
            if (updated != progress) sync(player, updated);
        }

        @Override
        public void dataChanged(AbstractContainerMenu menu, int index, int value) {}
    }
}
