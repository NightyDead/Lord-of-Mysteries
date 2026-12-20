package com.nightydead.lordofmysteries.event;

import com.nightydead.lordofmysteries.LordofMysteries;
import com.nightydead.lordofmysteries.data.Herb;
import com.nightydead.lordofmysteries.data.KnowledgeProgress;
import com.nightydead.lordofmysteries.data.ModAttachments;
import com.nightydead.lordofmysteries.network.SyncKnowledgeProgressPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerListener;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerContainerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/** 沿用原版背包变动通知，避免每个游戏刻遍历所有玩家的物品。 */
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

    private static void sync(ServerPlayer player, KnowledgeProgress progress) {
        player.setData(ModAttachments.KNOWLEDGE_PROGRESS.get(), progress);
        PacketDistributor.sendToPlayer(player, new SyncKnowledgeProgressPacket(progress));
    }

    private record InventoryListener(ServerPlayer player) implements ContainerListener {
        @Override
        public void slotChanged(AbstractContainerMenu menu, int index, ItemStack stack) {
            // 只认玩家自己的格子。打开箱子或预览交易、合成产物不会解锁。
            if (menu.getSlot(index).container != player.getInventory()) return;
            Herb herb = Herb.from(stack);
            if (herb == null) return;
            var progress = player.getData(ModAttachments.KNOWLEDGE_PROGRESS.get());
            var updated = progress.discover(herb);
            if (updated != progress) sync(player, updated);
        }

        @Override
        public void dataChanged(AbstractContainerMenu menu, int index, int value) {}
    }
}
