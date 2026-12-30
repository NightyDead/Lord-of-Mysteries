package com.nightydead.lordofmysteries.block;

import com.nightydead.lordofmysteries.data.BrewRecovery;
import com.nightydead.lordofmysteries.data.ModAttachments;
import com.nightydead.lordofmysteries.data.ModDataComponents;
import com.nightydead.lordofmysteries.data.PlayerData;
import com.nightydead.lordofmysteries.item.ModItems;
import com.nightydead.lordofmysteries.item.custom.CharacteristicItem;
import com.nightydead.lordofmysteries.item.custom.MainMaterialItem;
import com.nightydead.lordofmysteries.item.custom.ModPotionItem;
import com.nightydead.lordofmysteries.network.SyncSpiritualityPacket;
import com.nightydead.lordofmysteries.recipe.ModRecipes;
import com.nightydead.lordofmysteries.recipe.PotionRecipe;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.common.util.RecipeMatcher;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.List;

/**
 * 炼药锅方块实体
 * 管理炼药锅的内部物品栏、酿造状态机、配方匹配与失败惩罚逻辑
 */
public class AlchemyCauldronBlockEntity extends BlockEntity {

    /** 酿造状态：空锅（无物品） */
    public static final int STATE_EMPTY = 0;
    /** 酿造状态：锅内有物品，尚未开始炼制 */
    public static final int STATE_CONTAINS_ITEMS = 1;
    /** 酿造状态：炼制成功 */
    public static final int STATE_SUCCESS = 2;
    /** 酿造状态：炼制失败 */
    public static final int STATE_FAILED = 3;

    /** 最大物品栏容量 */
    private static final int MAX_ITEMS = 16;
    /** 失败惩罚影响半径（方块） */
    private static final double PENALTY_RADIUS = 2.0;

    /** 内部物品栏（按放入顺序排列） */
    private final List<ItemStack> items = new ArrayList<>();
    /** 当前酿造状态 */
    private int brewState = STATE_EMPTY;
    /** 酿造结果类型："potion" 或 "characteristic" */
    private String resultType = "";
    /** 酿造结果对应的途径 ID */
    private String resultPathway = "";
    /** 酿造结果对应的序列号 */
    private int resultSequence = 0;
    private ItemStack failedResult = ItemStack.EMPTY;

    public AlchemyCauldronBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.ALCHEMY_CAULDRON.get(), pos, state);
    }

    // ==================== 状态查询 ====================

    /** 获取当前酿造状态 */
    public int getBrewState() { return brewState; }
    /** 获取内部物品栏的只读副本（用于渲染） */
    public List<ItemStack> getItems() { return List.copyOf(items); }
    /** 获取酿造结果途径 */
    public String getResultPathway() { return resultPathway; }
    /** 获取酿造结果序列 */
    public int getResultSequence() { return resultSequence; }

    /** 判断锅是否为空 */
    public boolean isEmpty() { return brewState == STATE_EMPTY; }
    public boolean isFull() { return items.size() >= MAX_ITEMS; }
    /** 判断是否已完成酿造（成功或失败） */
    public boolean isBrewed() { return brewState == STATE_SUCCESS || brewState == STATE_FAILED; }

    // ==================== 物品交互 ====================

    /**
     * 向锅内放入物品
     * 仅在锅未开始酿造时允许放入，且物品栏未满
     *
     * @param stack 放入的物品堆叠
     * @return 是否成功放入
     */
    public boolean addItem(ItemStack stack) {
        if (stack.getCount() != 1 || stack.getItem() instanceof ModPotionItem || isBrewed() || isFull()) return false;
        items.add(stack.copy());
        updateBrewState();
        setChanged();
        syncToClient();
        return true;
    }

    /**
     * 从锅内逆序弹出最后一个放入的物品
     * 仅在锅未开始酿造时允许取出
     *
     * @return 取出的物品，若无法取出则返回 ItemStack.EMPTY
     */
    public ItemStack removeLastItem() {
        if (isBrewed() || items.isEmpty()) return ItemStack.EMPTY;
        ItemStack removed = items.remove(items.size() - 1);
        updateBrewState();
        setChanged();
        syncToClient();
        return removed;
    }

    // ==================== 酿造触发 ====================

    /**
     * 触发酿造逻辑
     * 玩家双手留空，潜行使用炼药锅时执行一次调制。
     *
     * @return 已结算（含配错的惩罚）时为 true，无法开始时保留锅内物品。
     */
    public boolean triggerBrew(Player player) {
        if (level == null || level.isClientSide() || items.isEmpty() || isBrewed()) return false;

        // 匹配配方
        PotionRecipe matched = findMatchingRecipe();

        if (matched != null) {
            if (PotionRecipe.requiresInfusion(matched.getSequence()) && !infuse(player)) return false;
            // 酿造成功
            brewState = STATE_SUCCESS;
            resultType = "potion";
            resultPathway = matched.getPathway();
            resultSequence = matched.getSequence();
            if (player != null) {
                player.displayClientMessage(Component.translatable(
                        "message.lordofmysteries.cauldron.brew.success"), true);
            }
        } else {
            var recovered = BrewRecovery.collect(items);
            if (recovered.isEmpty()) {
                if (player != null) player.displayClientMessage(Component.translatable(
                        "message.lordofmysteries.cauldron.unrecoverable"), true);
                return false;
            }
            failedResult = recovered.get();
            if (failedResult.isEmpty()) {
                if (player != null) {
                    player.displayClientMessage(Component.translatable(
                            "message.lordofmysteries.cauldron.brew.failed_no_main"), true);
                }
                reset();
                return true;
            }

            // 有可还原材料时，设置为失败状态并生成聚合非凡特性
            brewState = STATE_FAILED;
            resultType = "characteristic";
            // 对范围内玩家施加失败惩罚
            applyFailurePenalty();
            if (player != null) {
                player.displayClientMessage(Component.translatable(
                        "message.lordofmysteries.cauldron.brew.failed"), true);
            }
        }

        setChanged();
        syncToClient();
        return true;
    }

    private static boolean infuse(Player player) {
        if (!(player instanceof ServerPlayer server)) return false;
        PlayerData data = server.getData(ModAttachments.PLAYER_DATA);
        if (data.getCurrentSequence() >= 10 || "none".equals(data.getCurrentPathway())) {
            server.displayClientMessage(Component.translatable(
                    "message.lordofmysteries.cauldron.need_beyonder", PotionRecipe.INFUSION_FROM_SEQUENCE), true);
            return false;
        }
        if (data.getSpirituality() < PotionRecipe.INFUSION_COST) {
            server.displayClientMessage(Component.translatable(
                    "message.lordofmysteries.cauldron.need_spirituality", PotionRecipe.INFUSION_COST), true);
            return false;
        }
        data.addSpirituality(-PotionRecipe.INFUSION_COST);
        PacketDistributor.sendToPlayer(server, new SyncSpiritualityPacket(data.getSpirituality(), data.getMaxSpiritual()));
        return true;
    }

    // ==================== 结果取出 ====================

    /**
     * 取出酿造结果
     * 成功时返回对应魔药，失败时返回按原顺序聚合的主材和特性。
     *
     * @return 酿造结果物品堆叠
     */
    public ItemStack takeResult() {
        if (!isBrewed()) return ItemStack.EMPTY;

        ItemStack result = failedResult;
        if (brewState == STATE_SUCCESS) {
            var item = ModItems.getPurePotion(resultPathway, resultSequence);
            result = item == null ? BrewRecovery.collect(items).orElse(ItemStack.EMPTY) : new ItemStack(item);
        }
        reset();
        return result;
    }

    // ==================== 配方匹配 ====================

    /**
     * 在当前世界中查找匹配的魔药配方
     * 每个条目只包含一件材料，辅材必须全部在主材之前
     *
     * @return 匹配的配方，无匹配返回 null
     */
    private PotionRecipe findMatchingRecipe() {
        if (level == null) return null;

        List<ItemStack> auxiliaryItems = new ArrayList<>();
        List<ItemStack> mainItems = new ArrayList<>();
        for (ItemStack stack : items) {
            if (stack.getCount() != 1) return null;
            if (stack.getItem() instanceof MainMaterialItem || isCharacteristicItem(stack)) {
                mainItems.add(stack);
            } else if (!mainItems.isEmpty()) {
                return null;
            } else {
                auxiliaryItems.add(stack);
            }
        }

        // 获取所有已注册的魔药配方
        var recipes = level.getRecipeManager()
                .getAllRecipesFor(ModRecipes.POTION_BREWING_TYPE.get());

        for (RecipeHolder<PotionRecipe> holder : recipes) {
            if (matchesRecipe(holder.value(), auxiliaryItems, mainItems)) {
                return holder.value();
            }
        }
        return null;
    }

    /**
     * 辅材与主材分别无序匹配，每份材料只能满足一个配方条目。
     * 一份同途径同序列的单体非凡特性可替代整组主材。
     */
    private static boolean matchesRecipe(PotionRecipe recipe, List<ItemStack> auxiliaryItems, List<ItemStack> mainItems) {
        if (RecipeMatcher.findMatches(auxiliaryItems, recipe.getAuxiliaryIngredients()) == null) {
            return false;
        }

        if (mainItems.size() == 1) {
            String key = getCharacteristicKey(mainItems.getFirst());
            if (key != null) {
                return key.equals(recipe.getPathway().toLowerCase() + ":" + recipe.getSequence());
            }
        }

        return RecipeMatcher.findMatches(mainItems, recipe.getMainIngredientsOrder()) != null;
    }

    // ==================== 非凡特性辅助 ====================

    /** 判断物品是否为非凡特性（单体或聚合特性物品） */
    private static boolean isCharacteristicItem(ItemStack stack) {
        return stack.getItem() instanceof CharacteristicItem;
    }

    /**
     * 获取单体非凡特性的"途径:序列"键
     * 聚合特性（无 PATHWAY/SEQUENCE 组件）与非特性物品返回 null
     */
    private static String getCharacteristicKey(ItemStack stack) {
        if (!(stack.getItem() instanceof CharacteristicItem) || stack.is(ModItems.AGGREGATED_CHARACTERISTIC.get())) return null;
        String pathway = stack.get(ModDataComponents.PATHWAY.get());
        Integer sequence = stack.get(ModDataComponents.SEQUENCE.get());
        if (pathway == null || sequence == null) return null;
        return pathway.toLowerCase() + ":" + sequence;
    }

    // ==================== 失败惩罚 ====================

    /**
     * 对炼药锅周围 PENALTY_RADIUS 半径内的所有玩家施加失败惩罚
     * 扣除当前生命值的一半（最小1点伤害）+ 最大理智值的一半
     */
    private void applyFailurePenalty() {
        if (level == null) return;

        AABB area = new AABB(worldPosition).inflate(PENALTY_RADIUS);
        List<Player> nearbyPlayers = level.getEntitiesOfClass(Player.class, area);

        for (Player player : nearbyPlayers) {
            // 扣除当前生命值的一半（最小1点伤害）
            float currentHealth = player.getHealth();
            float damage = Math.max(1.0F, currentHealth / 2.0F);
            player.hurt(player.damageSources().magic(), damage);

            // 扣除最大理智值的一半
            PlayerData data = player.getData(ModAttachments.PLAYER_DATA.get());
            int sanityLoss = Math.max(1, data.getMaxSanity() / 2);
            data.addSanity(-sanityLoss);

            player.displayClientMessage(Component.translatable(
                    "message.lordofmysteries.cauldron.brew.penalty"), true);
        }
    }

    // ==================== 状态管理 ====================

    /** 根据当前物品栏内容更新酿造状态 */
    private void updateBrewState() {
        if (items.isEmpty()) {
            brewState = STATE_EMPTY;
        } else if (brewState != STATE_SUCCESS && brewState != STATE_FAILED) {
            brewState = STATE_CONTAINS_ITEMS;
        }
    }

    /** 重置炼药锅到初始空状态 */
    private void reset() {
        items.clear();
        brewState = STATE_EMPTY;
        resultType = "";
        resultPathway = "";
        resultSequence = 0;
        failedResult = ItemStack.EMPTY;
        setChanged();
        syncToClient();
    }

    /** 获取破坏方块时应掉落的物品列表 */
    public List<ItemStack> getDrops() {
        List<ItemStack> drops = new ArrayList<>();

        if (isBrewed()) {
            // 已酿造 → 掉落酿造结果
            ItemStack result = takeResult();
            if (!result.isEmpty()) {
                drops.add(result);
            }
        } else {
            // 未酿造 → 掉落所有放入的材料
            drops.addAll(items.stream().map(ItemStack::copy).toList());
        }

        return drops;
    }

    // ==================== 数据序列化 ====================

    /**
     * 保存物品栏、酿造状态与失败主材信息到区块 NBT
     */
    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);

        // 保存物品栏
        ListTag itemList = new ListTag();
        for (ItemStack stack : items) {
            itemList.add(stack.saveOptional(registries));
        }
        tag.put("Items", itemList);

        // 保存酿造状态
        tag.putInt("BrewState", brewState);
        tag.putString("ResultType", resultType);
        tag.putString("ResultPathway", resultPathway);
        tag.putInt("ResultSequence", resultSequence);

        if (!failedResult.isEmpty()) tag.put("FailedResult", failedResult.save(registries));
    }

    /**
     * 从区块 NBT 读取物品栏、酿造状态与失败主材信息
     */
    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);

        // 加载物品栏
        items.clear();
        ListTag itemList = tag.getList("Items", Tag.TAG_COMPOUND);
        for (int i = 0; i < itemList.size(); i++) {
            ItemStack parsed = ItemStack.parseOptional(registries, itemList.getCompound(i));
            if (!parsed.isEmpty()) {
                items.add(parsed);
            }
        }

        // 加载酿造状态
        brewState = tag.getInt("BrewState");
        resultType = tag.getString("ResultType");
        resultPathway = tag.getString("ResultPathway");
        resultSequence = tag.getInt("ResultSequence");

        failedResult = ItemStack.EMPTY;
        if (brewState != STATE_FAILED) return;
        if (tag.contains("FailedResult", Tag.TAG_COMPOUND)) {
            failedResult = ItemStack.parseOptional(registries, tag.getCompound("FailedResult"));
        }
        // 旧锅通常仍存有全部原始物品，优先用它们还原身份，即使主材被改过名。
        if (failedResult.isEmpty() && !items.isEmpty()) {
            var recovered = BrewRecovery.collect(items);
            if (recovered.isEmpty()) {
                // 原物中有未辨明的旧聚合物，允许逐件取回，不能再把旧名称当成纯特性。
                brewState = STATE_CONTAINS_ITEMS;
                resultType = "";
                return;
            }
            failedResult = recovered.get();
        }
        if (failedResult.isEmpty() && tag.contains("FailedMainMaterials")) {
            ListTag legacy = tag.getList("FailedMainMaterials", Tag.TAG_STRING);
            if (!legacy.isEmpty()) {
                failedResult = new ItemStack(ModItems.AGGREGATED_CHARACTERISTIC.get());
                failedResult.set(ModDataComponents.AGGREGATED_FEATURES.get(), legacy.stream().map(Tag::getAsString).toList());
                if (!tag.contains("FailedHasMainMaterials") || tag.getBoolean("FailedHasMainMaterials")) {
                    failedResult.set(ModDataComponents.FAILED_BREW_MARKER.get(), true);
                }
            }
        }
    }

    // ==================== 客户端同步 ====================

    /**
     * 构造客户端初次加载时的同步数据（状态 + 结果 + 物品列表）
     */
    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        tag.putInt("BrewState", brewState);
        tag.putString("ResultPathway", resultPathway);
        tag.putInt("ResultSequence", resultSequence);

        // 保存物品数据供渲染器使用
        ListTag itemList = new ListTag();
        for (ItemStack stack : items) {
            itemList.add(stack.saveOptional(registries));
        }
        tag.put("Items", itemList);
        return tag;
    }

    /**
     * 构造方块实体更新包（基于 {@link #getUpdateTag}）
     */
    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    /** 同步方块实体数据到客户端（触发方块更新） */
    private void syncToClient() {
        if (level != null && !level.isClientSide()) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }
    }

    /** 获取酿造状态名称（用于方块属性） */
    public static String getBrewStateName(int state) {
        return switch (state) {
            case STATE_EMPTY -> "empty";
            case STATE_CONTAINS_ITEMS -> "contains_items";
            case STATE_SUCCESS -> "success";
            case STATE_FAILED -> "failed";
            default -> "empty";
        };
    }
}
