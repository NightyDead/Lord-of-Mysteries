package com.nightydead.lordofmysteries;

import com.nightydead.lordofmysteries.block.AlchemyCauldronBlockEntity;
import com.nightydead.lordofmysteries.block.ModBlocks;
import com.nightydead.lordofmysteries.block.RitualAltarBlockEntity;
import com.nightydead.lordofmysteries.data.BrewRecovery;
import com.nightydead.lordofmysteries.data.ModAttachments;
import com.nightydead.lordofmysteries.entity.IndestructibleItemEntity;
import com.nightydead.lordofmysteries.item.ModItems;
import com.nightydead.lordofmysteries.item.custom.MainMaterialItem;
import com.nightydead.lordofmysteries.item.custom.ModPotionItem;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.List;

import static net.minecraft.world.InteractionHand.MAIN_HAND;

@GameTestHolder(LordofMysteries.MODID)
@PrefixGameTestTemplate(false)
public final class CharacteristicStackTests {
    private static final String TEMPLATE = "survival_empty";

    private static Item seer() {
        return ModItems.getPureCharacteristic("fool", 9);
    }

    private static Item assassin() {
        return ModItems.getPureCharacteristic("demoness", 9);
    }

    private static ItemStack bundle(int count) {
        return BrewRecovery.pack(List.of(seer(), assassin())).copyWithCount(count);
    }

    @GameTest(template = TEMPLATE)
    public static void inventory(GameTestHelper test) {
        for (var path : ModItems.CHARACTERISTIC_MAP.values()) {
            for (var entry : path.values()) {
                test.assertTrue(new ItemStack(entry.get()).getMaxStackSize() == 64, "纯净特性上限错误");
            }
        }
        test.assertTrue(bundle(1).getMaxStackSize() == 64, "聚合物上限错误");
        test.assertTrue(new ItemStack(ModItems.getUniqueness("fool")).getMaxStackSize() == 1, "唯一性不能堆叠");
        var inventory = new SurvivalPlayer(test).getInventory();
        inventory.add(new ItemStack(seer(), 63));
        inventory.add(new ItemStack(seer(), 2));
        test.assertTrue(inventory.getItem(0).getCount() == 64 && inventory.getItem(1).getCount() == 1, "满组溢出");
        inventory.add(new ItemStack(assassin()));
        inventory.add(new ItemStack(ModItems.getPureCharacteristic("fool", 8)));
        inventory.add(bundle(2));
        inventory.add(bundle(3));
        inventory.add(BrewRecovery.pack(List.of(assassin(), seer())));
        inventory.add(BrewRecovery.pack(List.of(seer(), ModItems.STAR_CRYSTAL.get())));
        var renamed = bundle(1);
        renamed.set(DataComponents.CUSTOM_NAME, Component.literal("test"));
        inventory.add(renamed);
        test.assertTrue(ItemStack.matches(inventory.getItem(4), bundle(5)) && inventory.getFreeSlot() == 8,
                "不同途径、序列、聚合顺序、混合成分或名称被错误合并");
        test.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void mainMaterials(GameTestHelper test) {
        var player = new SurvivalPlayer(test);
        var inventory = player.getInventory();
        var pos = player.blockPosition().east();
        test.getLevel().setBlockAndUpdate(pos, ModBlocks.ALCHEMY_CAULDRON.get().defaultBlockState());
        var pot = (AlchemyCauldronBlockEntity) test.getLevel().getBlockEntity(pos);
        for (var entry : ModItems.ITEMS.getEntries()) {
            var item = entry.get();
            if (item instanceof ModPotionItem) {
                test.assertTrue(new ItemStack(item).getMaxStackSize() == 1, "成品魔药应为一格一瓶 " + item);
            }
            if (!(item instanceof MainMaterialItem)) continue;
            inventory.clearContent();
            inventory.selected = 0;
            inventory.add(new ItemStack(item, 63));
            inventory.add(new ItemStack(item, 2));
            test.assertTrue(inventory.getItem(0).getCount() == 64 && inventory.getItem(1).getCount() == 1,
                    "主材应满 64 件另起一组 " + item);
            click(player, pos);
            test.assertTrue(player.getMainHandItem().getCount() == 63 && pot.getItems().size() == 1
                    && ItemStack.matches(pot.getItems().getFirst(), new ItemStack(item)), "投料应只取一份 " + item);
            inventory.selected = 2;
            click(player, pos);
            test.assertTrue(pot.isEmpty() && inventory.countItem(item) == 65 && inventory.getItem(0).getCount() == 64,
                    "取回的主材应合回原有堆叠 " + item);
        }
        test.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void singleUse(GameTestHelper test) {
        var player = new SurvivalPlayer(test);
        var pos = player.blockPosition().east();
        test.getLevel().setBlockAndUpdate(pos, ModBlocks.ALCHEMY_CAULDRON.get().defaultBlockState());
        player.setItemInHand(MAIN_HAND, new ItemStack(seer(), 64));
        click(player, pos);
        var pot = (AlchemyCauldronBlockEntity) test.getLevel().getBlockEntity(pos);
        test.assertTrue(player.getMainHandItem().getCount() == 63 && pot.getItems().size() == 1
                && pot.getItems().getFirst().getCount() == 1, "炼药锅应只接收一份");
        player.consumeHeld();
        test.assertTrue(player.getMainHandItem().getCount() == 62 && player.getData(ModAttachments.PLAYER_DATA)
                .getAbsorbedCharacteristics().equals(List.of("fool:9")), "吞服纯净特性未按件扣除");

        var other = new SurvivalPlayer(test);
        var residue = BrewRecovery.pack(List.of(seer(), ModItems.STAR_CRYSTAL.get())).copyWithCount(3);
        other.setItemInHand(MAIN_HAND, residue.copy());
        other.consumeHeld();
        test.assertTrue(ItemStack.matches(residue, other.getMainHandItem()), "拒绝吞服混合物时丢失了物品");
        other.setItemInHand(MAIN_HAND, bundle(4));
        other.consumeHeld();
        test.assertTrue(ItemStack.matches(other.getMainHandItem(), bundle(3)) && other.getData(ModAttachments.PLAYER_DATA)
                .getAbsorbedCharacteristics().equals(List.of("fool:9", "demoness:9")), "吞服聚合物重复入账或扣除");
        test.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void separation(GameTestHelper test) {
        var player = new SurvivalPlayer(test);
        var level = test.getLevel();
        var pos = player.blockPosition().east();
        level.setBlockAndUpdate(pos, ModBlocks.RITUAL_ALTAR.get().defaultBlockState());
        var altar = (RitualAltarBlockEntity) level.getBlockEntity(pos);
        player.setItemInHand(MAIN_HAND, bundle(2));
        click(player, pos);
        test.assertTrue(player.getMainHandItem().isEmpty() && ItemStack.matches(altar.getItem(0), bundle(2)), "整组放置失败");
        player.setItemInHand(MAIN_HAND, new ItemStack(ModItems.MYSTIC_DUST.get(), 4));
        click(player, pos);
        test.assertTrue(player.getMainHandItem().getCount() == 4 && ItemStack.matches(altar.getItem(0), bundle(2)),
                "灵性不足时错误扣除");
        var data = player.getData(ModAttachments.PLAYER_DATA);
        data.setMaxSpirituality(400);
        data.setSpirituality(400);
        for (Item expected : List.of(assassin(), seer(), assassin(), seer())) {
            click(player, pos);
            var drops = level.getEntitiesOfClass(IndestructibleItemEntity.class, new AABB(pos).inflate(2), e -> e.isAlive());
            test.assertTrue(drops.size() == 1 && ItemStack.matches(drops.getFirst().getItem(), new ItemStack(expected)),
                    "分离数量或顺序错误 " + expected);
            drops.getFirst().discard();
            if (player.getMainHandItem().getCount() == 3) {
                var snapshot = altar.saveWithoutMetadata(level.registryAccess());
                altar.loadWithComponents(snapshot, level.registryAccess());
                test.assertTrue(altar.getItems().size() == 2 && ItemStack.matches(altar.getItem(1), bundle(1))
                        && BrewRecovery.unpack(altar.getItem(0)).equals(List.of(seer())), "分离后存档丢失剩余特性");
            }
        }
        test.assertTrue(altar.isEmpty() && player.getMainHandItem().isEmpty()
                && data.getSpirituality() == 80 && data.getSanity() == 60, "仪式消耗或最终存量错误");
        test.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void recoveredDrop(GameTestHelper test) {
        var level = test.getLevel();
        var drop = new IndestructibleItemEntity(level, 0, 0, 0, bundle(3));
        drop.setAbsoluteHovering(true);
        var restored = new IndestructibleItemEntity(level, 0, 0, 0, ItemStack.EMPTY);
        restored.load(drop.saveWithoutId(new CompoundTag()));
        test.assertTrue(restored.isAbsoluteHovering() && restored.isNoGravity(), "存档丢失悬浮状态");
        var player = new SurvivalPlayer(test);
        player.getInventory().add(bundle(2));
        restored.setPos(player.position());
        restored.setNoPickUpDelay();
        restored.playerTouch(player);
        test.assertTrue(ItemStack.matches(player.getInventory().getItem(0), bundle(5)), "打捞物无法与原有物品合堆");
        test.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void groundMerge(GameTestHelper test) {
        var level = test.getLevel();
        var pos = test.absolutePos(new BlockPos(1, 1, 1));
        level.setBlockAndUpdate(pos.below(), Blocks.STONE.defaultBlockState());
        for (int count : List.of(12, 20)) {
            for (var stack : List.of(bundle(count), new ItemStack(ModItems.STAR_CRYSTAL.get(), count))) {
                var drop = new IndestructibleItemEntity(level, pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, stack);
                drop.setDeltaMovement(Vec3.ZERO);
                level.addFreshEntity(drop);
            }
        }
        test.runAfterDelay(45, () -> {
            var drops = level.getEntitiesOfClass(IndestructibleItemEntity.class, new AABB(pos), e -> e.isAlive());
            test.assertTrue(drops.size() == 2 && drops.stream().allMatch(drop -> drop.getAge() < 0)
                    && drops.stream().anyMatch(drop -> ItemStack.matches(drop.getItem(), bundle(32)))
                    && drops.stream().anyMatch(drop -> ItemStack.matches(drop.getItem(), new ItemStack(ModItems.STAR_CRYSTAL.get(), 32))),
                    "地面特性或主材合堆、续期失败");
            test.succeed();
        });
    }

    private static void click(SurvivalPlayer player, BlockPos pos) {
        player.gameMode.useItemOn(player, player.level(), player.getMainHandItem(), MAIN_HAND,
                new BlockHitResult(pos.getCenter(), Direction.UP, pos, false));
    }
}
