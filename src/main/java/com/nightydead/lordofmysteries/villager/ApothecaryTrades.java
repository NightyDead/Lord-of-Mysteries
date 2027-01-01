package com.nightydead.lordofmysteries.villager;

import com.nightydead.lordofmysteries.LordofMysteries;
import com.nightydead.lordofmysteries.block.ModBlocks;
import com.nightydead.lordofmysteries.data.ModAttachments;
import com.nightydead.lordofmysteries.data.ModDataComponents;
import com.nightydead.lordofmysteries.data.PotionRecipeRegistry;
import com.nightydead.lordofmysteries.item.ModItems;
import com.nightydead.lordofmysteries.worldgen.CampResidents;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.entity.npc.WanderingTrader;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.MerchantMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;
import net.minecraft.world.level.ItemLike;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

import javax.annotation.Nullable;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Supplier;

/** 持纸潜行打开补给货单，保留村民原有的职业、等级、报价和补货。 */
@EventBusSubscriber(modid = LordofMysteries.MODID)
public final class ApothecaryTrades {
    private static final String TEXT = "merchant.lordofmysteries.supply.";
    private static final String LEDGER = LordofMysteries.MODID + ":supply";
    private static final String ORDER = "order";
    private static final int DEPOSIT = 4;
    private static final int DAY = 24_000;

    private record Material(String id, String pathway, Supplier<Item> item, int price, int balance) {}

    private static final List<Material> MATERIALS = List.of(
            new Material("star_crystal", "fool", ModItems.STAR_CRYSTAL, 16, 8),
            new Material("lava_octopus_blood", "fool", ModItems.LAVA_OCTOPUS_BLOOD, 20, 12),
            new Material("shadow_poison_flower_root", "demoness", ModItems.SHADOW_POISON_FLOWER_ROOT, 12, 5),
            new Material("serpent_bird_black_feather", "demoness", ModItems.SERPENT_BIRD_BLACK_FEATHER, 16, 8));

    static boolean isSupplier(AbstractVillager trader) {
        return trader.isAlive() && !trader.isBaby() && (trader instanceof WanderingTrader
                || trader instanceof Villager villager && (villager.getVillagerData().getProfession() == VillagerProfession.CLERIC
                || CampResidents.isResident(villager)));
    }

    @SubscribeEvent
    public static void onInteract(PlayerInteractEvent.EntityInteract event) {
        Player player = event.getEntity();
        boolean borrow = event.getItemStack().is(Items.GLASS_BOTTLE);
        boolean emptyHand = event.getItemStack().isEmpty();
        if (event.getHand() != InteractionHand.MAIN_HAND || !(borrow || emptyHand || event.getItemStack().is(Items.PAPER))
                || !player.isShiftKeyDown() || player.isSpectator()
                || !(event.getTarget() instanceof AbstractVillager trader)
                || !isSupplier(trader) || trader.isSleeping() || trader.isTrading()) return;

        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.sidedSuccess(player.level().isClientSide));
        if (player instanceof ServerPlayer server) {
            if (borrow) PublicCauldron.borrow(server, trader.blockPosition());
            else new Counter(trader, server).open();
        }
    }

    // 和玩家背包一起保存。换商人、死亡或断线不影响订单，纸条只作提示，不能凭条重复领货。
    static CompoundTag ledger(ServerPlayer player) {
        CompoundTag data = player.getPersistentData();
        if (!data.contains(Player.PERSISTED_NBT_TAG, Tag.TAG_COMPOUND)) {
            data.put(Player.PERSISTED_NBT_TAG, new CompoundTag());
        }
        CompoundTag persistent = data.getCompound(Player.PERSISTED_NBT_TAG);
        if (!persistent.contains(LEDGER, Tag.TAG_COMPOUND)) persistent.put(LEDGER, new CompoundTag());
        return persistent.getCompound(LEDGER);
    }

    private static ItemCost emeralds(int price) {
        return new ItemCost(Items.EMERALD, price);
    }

    /**
     * 使用原版交易菜单。菜单在 Shift 取货时将 Merchant 强制转换为 Entity，
     * 因此每次会话使用一个不加入世界的交易实体，独立保存这个买家的报价。
     */
    private static final class Counter extends WanderingTrader {
        private final AbstractVillager trader;
        private final ServerPlayer buyer;
        private final CompoundTag ledger;
        private final Map<MerchantOffer, Runnable> orderActions = new IdentityHashMap<>();
        private final Map<MerchantOffer, String> stock = new IdentityHashMap<>();

        Counter(AbstractVillager trader, ServerPlayer buyer) {
            super(EntityType.WANDERING_TRADER, trader.level());
            this.trader = trader;
            this.buyer = buyer;
            this.ledger = ledger(buyer);
            setPos(trader.position());
            offers = new MerchantOffers();
        }

        void open() {
            offer(new ItemCost(Items.WHEAT, 16), null, new ItemStack(Items.EMERALD));
            addOrders();
            addSupplies();
            setTradingPlayer(buyer);
            openTradingScreen(buyer, Component.translatable(TEXT + "title"), 1);
            if (!(buyer.containerMenu instanceof MerchantMenu menu) || menu.getOffers() != offers) {
                setTradingPlayer(null);
                return;
            }
            trader.setTradingPlayer(buyer);
            buyer.displayClientMessage(Component.translatable(TEXT + "borrow"), false);
        }

        @Override
        public Player getTradingPlayer() {
            if (!trader.isAlive() || trader.level() != buyer.level() || trader.distanceToSqr(buyer) > 36
                    || trader.getTradingPlayer() != buyer) return null;
            return super.getTradingPlayer();
        }

        @Override
        public void setTradingPlayer(@Nullable Player player) {
            super.setTradingPlayer(player);
            if (player == null && trader.getTradingPlayer() == buyer) trader.setTradingPlayer(null);
        }

        private MerchantOffer offer(ItemCost first, @Nullable ItemCost second, ItemStack result) {
            MerchantOffer offer = new MerchantOffer(first, Optional.ofNullable(second), result, 64, 0, 0);
            getOffers().add(offer);
            return offer;
        }

        private MerchantOffer sell(int price, ItemLike item) {
            return offer(emeralds(price), null, new ItemStack(item));
        }

        private void addSupplies() {
            offer(new ItemCost(Items.BEETROOT, 24), null, new ItemStack(Items.EMERALD));
            offer(new ItemCost(Items.OAK_LOG, 16), null, new ItemStack(Items.EMERALD));
            for (Item wood : List.of(Items.SPRUCE_LOG, Items.BIRCH_LOG, Items.JUNGLE_LOG, Items.ACACIA_LOG,
                    Items.DARK_OAK_LOG, Items.CHERRY_LOG, Items.MANGROVE_LOG)) {
                offer(new ItemCost(wood, 16), null, new ItemStack(Items.EMERALD));
            }
            offer(new ItemCost(Items.KELP, 12), null, new ItemStack(Items.EMERALD));
            offer(new ItemCost(Items.COBBLESTONE, 16), null, new ItemStack(Items.EMERALD));
            offer(emeralds(1), null, new ItemStack(Items.PAPER, 4));
            for (var recipe : PotionRecipeRegistry.getAll()) {
                if (!recipe.isDiscoverable() || recipe.sequence() != 9) continue;
                var paper = new ItemStack(ModItems.POTION_RECIPE.get());
                paper.set(ModDataComponents.RECIPE_DATA.get(), recipe);
                offer(emeralds(10), null, paper);
            }
            sell(10, ModBlocks.ALCHEMY_CAULDRON.get());
            sell(1, Items.GLASS_BOTTLE);
            sell(1, ModItems.PURE_WATER.get());
            // 水瓶按药水组件匹配，避免误收其他药水。
            var water = new ItemCost(Items.POTION).withComponents(builder ->
                    builder.expect(DataComponents.POTION_CONTENTS, new PotionContents(Potions.WATER)));
            offer(new ItemCost(ModBlocks.NIGHT_PERFUME_HERB.get()), water, new ItemStack(ModItems.NIGHT_PERFUME_JUICE.get()));
            offer(new ItemCost(ModBlocks.POISON_HEMLOCK_HERB.get()), water, new ItemStack(ModItems.POISON_HEMLOCK_JUICE.get()));
            offer(new ItemCost(ModBlocks.MANDRAKE_HERB.get()), water, new ItemStack(ModItems.MANDRAKE_JUICE.get()));
            offer(new ItemCost(ModBlocks.BUTTERCUP.get()), new ItemCost(Items.GLASS_BOTTLE), new ItemStack(ModItems.BUTTERCUP_OIL.get()));
            sell(3, ModItems.NIGHT_PERFUME_JUICE.get());
            sell(3, ModItems.POISON_HEMLOCK_JUICE.get());
            sell(2, ModItems.GOLD_MINT_LEAF.get());
            sell(2, ModItems.DRAGON_BLOOD_POWDER.get());
            sell(2, ModItems.STRONG_VINEGAR.get());
            sell(3, ModItems.SHADOW_POISON_FLOWER_PETALS.get());
            sell(2, ModItems.BUTTERCUP_OIL.get());
            sell(3, ModItems.CAPTURED_SPIDER.get());
            for (Material material : MATERIALS) {
                var sale = sell(material.price(), material.item().get());
                if (ledger.getLong(material.id()) > level().getGameTime()) sale.setToOutOfStock();
                stock.put(sale, material.id());
            }
        }

        private void addOrders() {
            if (ledger.contains(ORDER)) {
                CompoundTag order = ledger.getCompound(ORDER);
                for (Material material : MATERIALS) {
                    if (!material.id().equals(order.getString("id"))) continue;
                    long remaining = order.getLong("ready") - level().getGameTime();
                    var name = material.item().get().getDescription();
                    if (remaining > 0) {
                        buyer.displayClientMessage(Component.translatable(TEXT + "waiting", name,
                                Math.ceilDiv(remaining, 1200L)), false);
                    } else {
                        int balance = order.getInt("balance");
                        buyer.displayClientMessage(Component.translatable(TEXT + "ready", name, balance), false);
                        orderActions.put(sell(balance, material.item().get()), () -> {
                            ledger.remove(ORDER);
                            buyer.displayClientMessage(Component.translatable(TEXT + "paid", name), false);
                        });
                    }
                }
                // 只凭玩家账本退定金。交一张纸即可，物品遗失后也能退款。
                var refund = offer(new ItemCost(Items.PAPER), null, new ItemStack(Items.EMERALD, DEPOSIT));
                orderActions.put(refund, () -> {
                    ledger.remove(ORDER);
                    buyer.displayClientMessage(Component.translatable(TEXT + "cancelled"), false);
                });
                return;
            }

            var learned = buyer.getData(ModAttachments.LEARNED_RECIPES);
            for (Material material : MATERIALS) {
                if (!learned.hasLearned(material.pathway(), 9)) continue;
                var name = material.item().get().getDescription();
                var receipt = new ItemStack(Items.PAPER);
                receipt.set(DataComponents.ITEM_NAME, Component.translatable(TEXT + "receipt", name));
                receipt.set(DataComponents.LORE, new ItemLore(List.of(
                        Component.translatable(TEXT + "price", DEPOSIT + material.balance(), DEPOSIT, material.balance()),
                        Component.translatable(TEXT + "delivery"), Component.translatable(TEXT + "refund"))));
                var purchase = offer(emeralds(DEPOSIT), new ItemCost(Items.PAPER), receipt);
                orderActions.put(purchase, () -> {
                    var order = new CompoundTag();
                    order.putString("id", material.id());
                    order.putInt("balance", material.balance());
                    order.putLong("ready", level().getGameTime() + DAY);
                    ledger.put(ORDER, order);
                    buyer.displayClientMessage(Component.translatable(TEXT + "placed", name), false);
                });
            }
        }

        // 原版在成功扣除交易栏内的物品后回调，预览、关闭界面或背包放不下都不会扣款。
        @Override
        public void notifyTrade(MerchantOffer offer) {
            offer.increaseUses();
            var action = orderActions.get(offer);
            if (action != null) {
                // 同一货单只允许下一单，领货和退款也互斥。
                orderActions.keySet().forEach(MerchantOffer::setToOutOfStock);
                action.run();
            } else if (stock.containsKey(offer)) {
                ledger.putLong(stock.get(offer), level().getGameTime() + DAY);
                offer.setToOutOfStock();
            }
            if (action != null || stock.containsKey(offer)) {
                buyer.sendMerchantOffers(buyer.containerMenu.containerId, getOffers(), 1, 0, false, false);
            }
            trader.playSound(trader.getNotifyTradeSound());
        }
    }
}
