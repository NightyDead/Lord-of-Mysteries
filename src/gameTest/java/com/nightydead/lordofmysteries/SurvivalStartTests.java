package com.nightydead.lordofmysteries;

import com.mojang.authlib.GameProfile;
import com.nightydead.lordofmysteries.block.AlchemyCauldronBlockEntity;
import com.nightydead.lordofmysteries.block.ModBlocks;
import com.nightydead.lordofmysteries.data.ModAttachments;
import com.nightydead.lordofmysteries.data.PlayerData;
import com.nightydead.lordofmysteries.item.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static net.minecraft.world.InteractionHand.MAIN_HAND;

/** 固定资源点的生存验收。跳过找路和等待，战利品、野采、合成、调制和晋升走游戏逻辑。 */
@GameTestHolder(LordofMysteries.MODID)
@PrefixGameTestTemplate(false)
public final class SurvivalStartTests {
    private static final String TEMPLATE = "survival_empty";
    private static final String HUT = "apothecary_ruin";
    private static final String OBSERVATORY = "abandoned_observatory";

    @GameTest(template = TEMPLATE)
    public static void seer(GameTestHelper test) {
        new Expedition(test, "fool").brew(false);
    }

    @GameTest(template = TEMPLATE)
    public static void assassin(GameTestHelper test) {
        new Expedition(test, "demoness").brew(false);
    }

    @GameTest(template = TEMPLATE)
    public static void seerCharacteristic(GameTestHelper test) {
        new Expedition(test, "fool").brew(true);
    }

    @GameTest(template = TEMPLATE)
    public static void assassinCharacteristic(GameTestHelper test) {
        new Expedition(test, "demoness").brew(true);
    }

    @GameTest(template = TEMPLATE)
    public static void seerLoot(GameTestHelper test) {
        new Expedition(test, "fool").drinkFromRuin(OBSERVATORY);
    }

    @GameTest(template = TEMPLATE)
    public static void assassinLoot(GameTestHelper test) {
        new Expedition(test, "demoness").drinkFromRuin(HUT);
    }

    private static final class Explorer extends FakePlayer {
        Explorer(ServerLevel level) {
            super(level, new GameProfile(UUID.randomUUID(), "Explorer"));
            gameMode.changeGameModeForPlayer(GameType.SURVIVAL);
        }

        void drink() {
            getMainHandItem().use(level(), this, MAIN_HAND);
            completeUsingItem();
        }
    }

    private static final class Expedition {
        final GameTestHelper test;
        final ServerLevel level;
        final Explorer player;
        final PlayerData data;
        final String pathway;
        final BlockPos pot;
        final BlockPos patch;
        // 暂存从箱子和野外实际取得的物品，每次只从中取走一件。
        final List<ItemStack> supplies = new ArrayList<>();

        Expedition(GameTestHelper test, String pathway) {
            this.test = test;
            this.pathway = pathway;
            level = test.getLevel();
            player = new Explorer(level);
            player.setPos(test.absolutePos(new BlockPos(1, 1, 1)).getBottomCenter());
            data = player.getData(ModAttachments.PLAYER_DATA);
            test.assertTrue(!player.isCreative() && !player.isSpectator() && data.getCurrentSequence() == 10
                    && data.getAbsorbedCharacteristics().isEmpty() && player.getInventory().isEmpty(), "非空白凡人角色");
            pot = test.absolutePos(new BlockPos(2, 1, 1));
            patch = test.absolutePos(new BlockPos(1, 1, 2));
        }

        List<ItemStack> chest(String site, long seed) {
            var id = ResourceLocation.fromNamespaceAndPath(LordofMysteries.MODID, "chests/" + site);
            var table = level.getServer().reloadableRegistries().getLootTable(ResourceKey.create(Registries.LOOT_TABLE, id));
            return table.getRandomItems(new LootParams.Builder(level).create(LootContextParamSets.EMPTY), seed);
        }

        void drinkFromRuin(String site) {
            Item potion = ModItems.getPurePotion(pathway, 9);
            // 穷举固定样本找到一瓶真实成品，本项不验证掉率。
            for (int seed = 1; seed <= 1024; seed++) {
                for (var stack : chest(site, seed * 1561279L)) {
                    if (stack.is(potion)) {
                        drink(stack);
                        return;
                    }
                }
            }
            throw new GameTestAssertException("遗迹中未出现对应的序列 9 成品 " + site);
        }

        ItemStack take(Item item) {
            for (ItemStack stack : supplies) {
                if (stack.is(item)) return stack.split(1);
            }
            throw new GameTestAssertException("采集或加工后仍缺少 " + item);
        }

        void craft(Item expected, Item... materials) {
            var items = new ArrayList<ItemStack>();
            for (Item material : materials) items.add(take(material));
            int width = Math.min(2, items.size());
            if (items.size() == 3) items.add(ItemStack.EMPTY);
            var input = CraftingInput.of(width, items.size() / width, items);
            var recipe = level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, level)
                    .orElseThrow(() -> new GameTestAssertException("缺少合成配方 " + expected));
            var result = recipe.value().assemble(input, level.registryAccess());
            test.assertTrue(result.is(expected), "合成产物不匹配 " + result);
            supplies.add(result);
        }

        void plant(Block block) {
            level.setBlockAndUpdate(patch.below(), Blocks.GRASS_BLOCK.defaultBlockState());
            level.setBlockAndUpdate(patch, block.defaultBlockState());
            test.assertTrue(level.getBlockState(patch).is(block), "资源点放置失败 " + block);
        }

        void gather(Block block) {
            plant(block);
            supplies.addAll(Block.getDrops(level.getBlockState(patch), level, patch, null, player, ItemStack.EMPTY));
            level.removeBlock(patch, false);
        }

        void forage(Block block, ItemStack tool, Item expected) {
            plant(block);
            interact(patch, tool, tool.isEmpty());
            int slot = player.getInventory().findSlotMatchingItem(new ItemStack(expected));
            test.assertTrue(slot >= 0, "没有取得 " + expected);
            supplies.add(player.getInventory().removeItem(slot, 1));
            level.removeBlock(patch, false);
        }

        void interact(BlockPos pos, ItemStack hand, boolean sneak) {
            player.setItemInHand(MAIN_HAND, hand);
            player.setShiftKeyDown(sneak);
            var hit = new BlockHitResult(pos.getCenter(), Direction.UP, pos, false);
            var result = player.gameMode.useItemOn(player, level, hand, MAIN_HAND, hit);
            test.assertTrue(result.consumesAction(), "交互失败 " + pos + " " + hand);
            player.setShiftKeyDown(false);
        }

        void prepareSeer() {
            // 只取小屋的固定辅材，避免随机成品或其他奖励掩盖资源缺口。
            for (var stack : chest(HUT, 4813)) {
                if (stack.is(ModItems.PURE_WATER.get()) || stack.is(ModItems.NIGHT_PERFUME_JUICE.get())
                        || stack.is(ModItems.POISON_HEMLOCK_JUICE.get())) supplies.add(stack);
            }
            gather(ModBlocks.GOLD_MINT_HERB.get());
            gather(ModBlocks.DRAGON_BLOOD_HERB.get());
            craft(ModItems.GOLD_MINT_LEAF.get(), ModBlocks.GOLD_MINT_HERB.asItem());
            craft(ModItems.DRAGON_BLOOD_POWDER.get(), ModBlocks.DRAGON_BLOOD_HERB.asItem());
            put(ModItems.PURE_WATER.get(), ModItems.NIGHT_PERFUME_JUICE.get(), ModItems.GOLD_MINT_LEAF.get(),
                    ModItems.POISON_HEMLOCK_JUICE.get(), ModItems.DRAGON_BLOOD_POWDER.get());
        }

        void prepareAssassin() {
            // 小屋随机奖励不计入原料。普通生存资源按采集完成提供。
            supplies.add(new ItemStack(Items.APPLE));
            supplies.add(new ItemStack(Items.SUGAR));
            supplies.add(new ItemStack(Items.GLASS_BOTTLE, 2));
            supplies.add(new ItemStack(Items.OAK_PLANKS, 2));
            gather(ModBlocks.BUTTERCUP.get());
            gather(ModBlocks.SHADOW_POISON_FLOWER.get());
            forage(ModBlocks.FOREST_WEB.get(), ItemStack.EMPTY, Items.STRING);
            craft(ModItems.STRONG_VINEGAR.get(), Items.APPLE, Items.SUGAR, Items.GLASS_BOTTLE);
            craft(ModItems.BUTTERCUP_OIL.get(), ModBlocks.BUTTERCUP.asItem(), Items.GLASS_BOTTLE);
            craft(ModItems.SPIDER_BOX.get(), Items.OAK_PLANKS, Items.OAK_PLANKS, Items.STRING);
            forage(ModBlocks.FOREST_WEB.get(), take(ModItems.SPIDER_BOX.get()), ModItems.CAPTURED_SPIDER.get());
            put(ModItems.STRONG_VINEGAR.get(), ModItems.SHADOW_POISON_FLOWER_PETALS.get(),
                    ModItems.BUTTERCUP_OIL.get(), ModItems.CAPTURED_SPIDER.get());
        }

        void put(Item... materials) {
            for (Item item : materials) {
                interact(pot, take(item), false);
                test.assertTrue(player.getMainHandItem().isEmpty(), "投料失败 " + item);
            }
        }

        void brew(boolean substitute) {
            boolean seer = pathway.equals("fool");
            var loot = chest(seer ? OBSERVATORY : HUT, 9421);
            for (ItemStack stack : loot) {
                if (stack.is(ModItems.POTION_RECIPE.get()) || stack.is(Items.GLASS_BOTTLE)
                        || stack.is(ModItems.LAVA_OCTOPUS_BLOOD.get()) || stack.is(ModItems.STAR_CRYSTAL.get())) {
                    supplies.add(stack);
                }
            }
            player.setItemInHand(MAIN_HAND, take(ModItems.POTION_RECIPE.get()));
            player.getMainHandItem().use(level, player, MAIN_HAND);
            test.assertTrue(player.getData(ModAttachments.LEARNED_RECIPES).hasLearned(pathway, 9), "研读配方失败");
            data.setSpirituality(0);
            int sanity = data.getSanity();
            level.setBlockAndUpdate(pot, ModBlocks.ALCHEMY_CAULDRON.get().defaultBlockState());
            if (seer) prepareSeer();
            else prepareAssassin();
            if (substitute) {
                Item characteristic = ModItems.getPureCharacteristic(pathway, 9);
                supplies.add(new ItemStack(characteristic));
                put(characteristic);
            } else if (seer) {
                put(ModItems.LAVA_OCTOPUS_BLOOD.get(), ModItems.STAR_CRYSTAL.get());
            } else {
                forage(ModBlocks.SERPENT_BIRD_NEST.get(), ItemStack.EMPTY, ModItems.SERPENT_BIRD_BLACK_FEATHER.get());
                put(ModItems.SHADOW_POISON_FLOWER_ROOT.get(), ModItems.SERPENT_BIRD_BLACK_FEATHER.get());
            }
            interact(pot, ItemStack.EMPTY, true);
            var cauldron = (AlchemyCauldronBlockEntity) level.getBlockEntity(pot);
            test.assertTrue(cauldron != null && cauldron.isBrewed() && pathway.equals(cauldron.getResultPathway())
                    && cauldron.getResultSequence() == 9, "未调制出正确的魔药");
            test.assertTrue(data.getSpirituality() == 0 && data.getSanity() == sanity, "凡人调制被扣费");
            interact(pot, take(Items.GLASS_BOTTLE), false);
            test.assertTrue(cauldron.isEmpty(), "装瓶后锅未清空");
            drink(player.getMainHandItem());
        }

        void drink(ItemStack potion) {
            test.assertTrue(potion.is(ModItems.getPurePotion(pathway, 9)), "装瓶结果错误");
            player.setItemInHand(MAIN_HAND, potion);
            player.drink();
            test.assertTrue(player.getMainHandItem().is(Items.GLASS_BOTTLE), "饮用后未返还空瓶");
            test.assertTrue(pathway.equals(data.getCurrentPathway()) && data.getCurrentSequence() == 9
                    && data.getAbsorbedCharacteristics().size() == 1 && data.getAbilities().owns(pathway, 9), "晋升或能力异常");
            test.assertTrue(player.getData(ModAttachments.LEARNED_RECIPES).hasLearned(pathway, 9), "晋升后缺少配方");
            test.assertTrue(data.getSpirituality() == data.getMaxSpiritual() && data.getSanity() > 0, "晋升后状态异常");
            test.succeed();
        }
    }
}
