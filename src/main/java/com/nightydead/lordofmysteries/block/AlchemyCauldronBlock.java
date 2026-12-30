package com.nightydead.lordofmysteries.block;

import com.nightydead.lordofmysteries.item.custom.RitualDaggerItem;
import com.nightydead.lordofmysteries.item.custom.ModPotionItem;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * 炼药锅方块
 * 右键投料，主手留空取回上一份材料，双手留空潜行右键调制。
 */
public class AlchemyCauldronBlock extends Block implements EntityBlock {

    /** 酿造状态属性：0=空, 1=有物品, 2=成功, 3=失败 */
    public static final IntegerProperty BREW_STATE = IntegerProperty.create("brew_state", 0, 3);
    public static final BooleanProperty BORROWED = BooleanProperty.create("borrowed");
    private static final int RECLAIM_INTERVAL = 2_400;

    /**
     * 炼药锅碰撞形状（与原版炼药锅一致）
     * 底部薄板 + 四面墙壁，内部空心
     */
    private static final VoxelShape SHAPE = Shapes.or(
            Block.box(0, 0, 0, 16, 4, 16),   // 底部
            Block.box(0, 4, 0, 2, 16, 16),    // 西墙
            Block.box(14, 4, 0, 16, 16, 16),  // 东墙
            Block.box(0, 4, 0, 16, 16, 2),    // 北墙
            Block.box(0, 4, 14, 16, 16, 16)   // 南墙
    );

    /**
     * @param properties 方块属性
     */
    public AlchemyCauldronBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(BREW_STATE, 0).setValue(BORROWED, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(BREW_STATE, BORROWED);
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        super.onPlace(state, level, pos, oldState, movedByPiston);
        if (!level.isClientSide() && state.getValue(BORROWED) && !oldState.is(this)) {
            level.scheduleTick(pos, this, RECLAIM_INTERVAL);
        }
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (!state.getValue(BORROWED)) return;
        if (level.getBlockEntity(pos) instanceof AlchemyCauldronBlockEntity pot && pot.isEmpty()) {
            level.removeBlock(pos, false);
        } else {
            level.scheduleTick(pos, this, RECLAIM_INTERVAL);
        }
    }

    @Override
    protected List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
        // 借来的锅不能拆走。锅内材料或成品仍由 onRemove 返还一次。
        return state.getValue(BORROWED) ? List.of() : super.getDrops(state, params);
    }

    /**
     * 获取方块的碰撞形状
     * 返回与原版炼药锅相同的空心形状，防止玩家走进锅内
     */
    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos,
                                   CollisionContext context) {
        return SHAPE;
    }

    /**
     * 客户端粒子和动画效果
     * 失败态（brew_state=3）时在锅口上方生成黑烟粒子
     */
    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (state.getValue(BREW_STATE) == 3) {
            double x = pos.getX() + 0.25 + random.nextDouble() * 0.5;
            double y = pos.getY() + 0.9;
            double z = pos.getZ() + 0.25 + random.nextDouble() * 0.5;
            level.addParticle(ParticleTypes.SMOKE, x, y, z,
                    (random.nextDouble() - 0.5) * 0.02,
                    random.nextDouble() * 0.05 + 0.02,
                    (random.nextDouble() - 0.5) * 0.02);
        }
    }

    // ==================== 物品交互（手持物品右键） ====================

    /**
     * 手持物品右键投料，调制成功后用主手玻璃瓶装药。
     */
    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level,
                                               BlockPos pos, Player player, InteractionHand hand,
                                               BlockHitResult hitResult) {
        // 空手时交给 useWithoutItem 处理
        if (stack.isEmpty()) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        if (level.isClientSide()) return ItemInteractionResult.SUCCESS;

        // 旧版匕首操作只提示新的调制方法。
        if (stack.getItem() instanceof RitualDaggerItem) {
            if (state.getValue(BREW_STATE) == AlchemyCauldronBlockEntity.STATE_CONTAINS_ITEMS) {
                player.displayClientMessage(Component.translatable(
                        "message.lordofmysteries.cauldron.empty_hand"), true);
            }
            return ItemInteractionResult.CONSUME;
        }

        BlockEntity be = level.getBlockEntity(pos);
        if (!(be instanceof AlchemyCauldronBlockEntity cauldron)) {
            return ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION;
        }

        // 酿造完成后不允许放入物品
        if (cauldron.isBrewed()) {
            if (cauldron.getBrewState() == AlchemyCauldronBlockEntity.STATE_SUCCESS
                    && hand == InteractionHand.MAIN_HAND && stack.is(Items.GLASS_BOTTLE)) {
                ItemStack potion = cauldron.takeResult();
                if (!potion.isEmpty()) {
                    stack.consume(1, player);
                    if (stack.isEmpty()) {
                        player.setItemInHand(hand, potion);
                    } else if (!player.getInventory().add(potion)) {
                        player.drop(potion, false);
                    }
                    level.setBlock(pos, state.setValue(BREW_STATE, 0), Block.UPDATE_ALL);
                    player.displayClientMessage(Component.translatable(
                            "message.lordofmysteries.cauldron.potion_taken"), true);
                }
            } else {
                player.displayClientMessage(Component.translatable(
                        "message.lordofmysteries.cauldron.brewed_block"), true);
            }
            return ItemInteractionResult.CONSUME;
        }

        // 放入一个物品到锅内
        ItemStack toInsert = stack.copyWithCount(1);
        if (cauldron.addItem(toInsert)) {
            stack.consume(1, player);
            // 更新方块状态为"有物品"
            level.setBlock(pos, state.setValue(BREW_STATE, 1), Block.UPDATE_ALL);
            player.displayClientMessage(Component.translatable(
                    "message.lordofmysteries.cauldron.item_added"), true);
        } else if (stack.getItem() instanceof ModPotionItem) {
            player.displayClientMessage(Component.translatable(
                    "message.lordofmysteries.cauldron.finished_potion"), true);
        }

        // 锅满时也要结束本次交互，避免回落到空手取回逻辑。
        return ItemInteractionResult.CONSUME;
    }

    // ==================== 空手交互 ====================

    /** 主手留空时可撤回最后一件材料或取出失败产物，双手留空潜行时调制。 */
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
                                                Player player, BlockHitResult hitResult) {
        if (level.isClientSide()) return InteractionResult.SUCCESS;

        BlockEntity be = level.getBlockEntity(pos);
        if (!(be instanceof AlchemyCauldronBlockEntity cauldron)) {
            return InteractionResult.PASS;
        }

        // 调制时才校验配方，未能注灵时保留原有材料和锅面状态。
        if (player.isShiftKeyDown() && cauldron.getBrewState() == AlchemyCauldronBlockEntity.STATE_CONTAINS_ITEMS) {
            if (!player.getMainHandItem().isEmpty() || !player.getOffhandItem().isEmpty()) {
                player.displayClientMessage(Component.translatable(
                        "message.lordofmysteries.cauldron.empty_hand"), true);
                return InteractionResult.CONSUME;
            }
            if (!cauldron.triggerBrew(player)) return InteractionResult.CONSUME;
            level.setBlock(pos, state.setValue(BREW_STATE, cauldron.getBrewState()), Block.UPDATE_ALL);
            level.playSound(null, pos, SoundEvents.BREWING_STAND_BREW, SoundSource.BLOCKS, 0.5F, 1.0F);
            return InteractionResult.CONSUME;
        }

        if (cauldron.getBrewState() == AlchemyCauldronBlockEntity.STATE_SUCCESS) {
            player.displayClientMessage(Component.translatable(
                    "message.lordofmysteries.cauldron.use_bottle"), true);
            return InteractionResult.CONSUME;
        }

        if (cauldron.getBrewState() == AlchemyCauldronBlockEntity.STATE_FAILED) {
            ItemStack result = cauldron.takeResult();
            if (!result.isEmpty()) {
                if (!player.getInventory().add(result)) {
                    player.drop(result, false);
                }
                level.setBlock(pos, state.setValue(BREW_STATE, 0), Block.UPDATE_ALL);
                player.displayClientMessage(Component.translatable(
                        "message.lordofmysteries.cauldron.characteristic_taken"), true);
            }
            return InteractionResult.CONSUME;
        }

        if (!cauldron.isEmpty()) {
            ItemStack removed = cauldron.removeLastItem();
            if (!removed.isEmpty()) {
                if (!player.getInventory().add(removed)) {
                    player.drop(removed, false);
                }
                if (cauldron.isEmpty()) {
                    level.setBlock(pos, state.setValue(BREW_STATE, 0), Block.UPDATE_ALL);
                }
                player.displayClientMessage(Component.translatable(
                        "message.lordofmysteries.cauldron.item_removed"), true);
            }
            return InteractionResult.CONSUME;
        }

        return InteractionResult.PASS;
    }

    // ==================== 方块破坏处理 ====================

    /**
     * 方块被移除时，将内部物品或酿造结果掉落到世界中
     * 未酿造 → 掉落所有放入的材料
     * 已酿造 → 掉落酿造结果（成功=魔药，失败=聚合非凡特性）
     */
    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos,
                            BlockState newState, boolean movedByPiston) {
        if (!level.isClientSide() && !state.is(newState.getBlock())) {
            BlockEntity be = level.getBlockEntity(pos);
            if (be instanceof AlchemyCauldronBlockEntity cauldron) {
                for (ItemStack drop : cauldron.getDrops()) {
                    if (!drop.isEmpty()) {
                        ItemEntity itemEntity =
                                new ItemEntity(
                                        level, pos.getX() + 0.5, pos.getY() + 1.0,
                                        pos.getZ() + 0.5, drop);
                        level.addFreshEntity(itemEntity);
                    }
                }
            }
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    // ==================== EntityBlock 接口 ====================

    /**
     * 创建炼药锅对应的方块实体
     */
    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new AlchemyCauldronBlockEntity(pos, state);
    }
}
