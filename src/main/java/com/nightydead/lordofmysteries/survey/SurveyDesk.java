package com.nightydead.lordofmysteries.survey;

import com.nightydead.lordofmysteries.LordofMysteries;
import com.nightydead.lordofmysteries.data.Herb;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.HitResult;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import org.jetbrains.annotations.Nullable;

/** 手持普通纸在制图台勘测，也可以直接使用空地图。 */
@EventBusSubscriber(modid = LordofMysteries.MODID)
public final class SurveyDesk {
    private static final String TEXT = "survey.lordofmysteries.";

    private SurveyDesk() {}

    @SubscribeEvent
    public static void useDesk(PlayerInteractEvent.RightClickBlock event) {
        Player player = event.getEntity();
        BlockPos desk = event.getPos().immutable();
        if (event.getHand() != InteractionHand.MAIN_HAND || !player.isShiftKeyDown() || !canSurvey(player, desk)) return;
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.sidedSuccess(player.level().isClientSide()));
        if (player instanceof ServerPlayer server) open(server, desk);
    }

    @SubscribeEvent
    public static void useMap(PlayerInteractEvent.RightClickItem event) {
        Player player = event.getEntity();
        if (event.getHand() != InteractionHand.MAIN_HAND || !player.isShiftKeyDown() || !canSurvey(player, null)
                || player.pick(player.blockInteractionRange(), 1, false).getType() != HitResult.Type.MISS) return;
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.sidedSuccess(player.level().isClientSide()));
        if (player instanceof ServerPlayer server) open(server, null);
    }

    static boolean canSurvey(Player player, @Nullable BlockPos desk) {
        ItemStack stack = player.getMainHandItem();
        if (!player.isAlive() || player.isSpectator() || player.level().dimension() != Level.OVERWORLD
                || !stack.isComponentsPatchEmpty()) return false;
        if (desk == null) return stack.is(Items.MAP);
        return stack.is(Items.PAPER) && player.canInteractWithBlock(desk, 0)
                && player.level().getBlockState(desk).is(Blocks.CARTOGRAPHY_TABLE);
    }

    private static void open(ServerPlayer player, @Nullable BlockPos desk) {
        player.openMenu(new SimpleMenuProvider((id, inventory, owner) -> new Menu(id, inventory, desk),
                Component.translatable(TEXT + "menu")));
    }

    /** 服务端只接受点击目标的操作，不将展示物交给原版容器的物品移动逻辑。 */
    private static final class Menu extends ChestMenu {
        private static final Herb[] HERBS = Herb.values();
        private static final int ROWS = Math.ceilDiv(HERBS.length, 9) + 1;
        private static final MenuType<?>[] TYPES = {MenuType.GENERIC_9x2, MenuType.GENERIC_9x3,
                MenuType.GENERIC_9x4, MenuType.GENERIC_9x5, MenuType.GENERIC_9x6};
        private final String[] targets = new String[ROWS * 9];
        @Nullable private final BlockPos desk;

        Menu(int id, Inventory inventory, @Nullable BlockPos desk) {
            super(TYPES[ROWS - 2], id, inventory, new SimpleContainer(ROWS * 9), ROWS);
            this.desk = desk;
            for (int i = 0; i < HERBS.length; i++) {
                targets[i] = HERBS[i].id();
                getContainer().setItem(i, new ItemStack(HERBS[i].plant()));
            }
            landmark((ROWS - 1) * 9 + 3, "geode", Items.AMETHYST_CLUSTER);
            landmark((ROWS - 1) * 9 + 5, "geothermal", Items.BLACKSTONE);
        }

        private void landmark(int index, String kind, Item item) {
            targets[index] = kind;
            var icon = new ItemStack(item);
            icon.set(DataComponents.ITEM_NAME, Component.translatable(TEXT + kind));
            getContainer().setItem(index, icon);
        }

        @Override
        public boolean stillValid(Player player) {
            return canSurvey(player, desk);
        }

        @Override
        public ItemStack quickMoveStack(Player player, int index) {
            return ItemStack.EMPTY;
        }

        @Override
        public void clicked(int index, int button, ClickType type, Player player) {
            if (!(player instanceof ServerPlayer server) || server.containerMenu != this || !stillValid(server)
                    || type != ClickType.PICKUP || (button != 0 && button != 1) || !getCarried().isEmpty()
                    || index < 0 || index >= targets.length || targets[index] == null) return;
            server.closeContainer();
            SurveyService.request(server, targets[index], desk);
        }
    }
}
