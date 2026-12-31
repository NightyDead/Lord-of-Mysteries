package com.nightydead.lordofmysteries.block;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.nightydead.lordofmysteries.data.ModDataComponents;
import com.nightydead.lordofmysteries.data.PotionRecipeRegistry;
import com.nightydead.lordofmysteries.entity.ModEntities;
import com.nightydead.lordofmysteries.item.ModItems;
import com.nightydead.lordofmysteries.pathway.impl.demoness.AssassinActing;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.items.ItemHandlerHelper;

/** 地点自身保存一份库存。方块计划刻随区块保存，卸载不会重新生成材料。 */
public final class ForageBlock extends BushBlock implements BonemealableBlock {
    public enum Kind {
        FLOWER(6000), WEB(2400), NEST(24000);
        final int recovery;
        Kind(int recovery) { this.recovery = recovery; }
    }

    public static final BooleanProperty AVAILABLE = BooleanProperty.create("available");
    private static final MapCodec<ForageBlock> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            Codec.STRING.xmap(Kind::valueOf, Kind::name).fieldOf("kind").forGetter(b -> b.kind),
            propertiesCodec()).apply(instance, ForageBlock::new));
    private static final VoxelShape NEST = box(1, 0, 1, 15, 7, 15);
    private static final VoxelShape PLANT = box(2, 0, 2, 14, 14, 14);
    private final Kind kind;

    public ForageBlock(Kind kind, Properties properties) {
        super(properties);
        this.kind = kind;
        registerDefaultState(defaultBlockState().setValue(AVAILABLE, true));
    }

    @Override
    protected MapCodec<ForageBlock> codec() { return CODEC; }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(AVAILABLE);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return kind == Kind.NEST ? NEST : PLANT;
    }

    @Override
    protected boolean mayPlaceOn(BlockState ground, BlockGetter level, BlockPos pos) {
        return kind == Kind.NEST ? ground.isFaceSturdy(level, pos, Direction.UP) : super.mayPlaceOn(ground, level, pos);
    }

    @Override
    protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
        if (kind == Kind.FLOWER && state.getValue(AVAILABLE) && entity instanceof ServerPlayer player
                && !player.isShiftKeyDown() && !player.isCreative() && !player.isSpectator()
                && !player.hasEffect(MobEffects.POISON)) {
            player.addEffect(new MobEffectInstance(MobEffects.POISON, 45));
        }
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                               Player player, InteractionHand hand, BlockHitResult hit) {
        boolean client = level.isClientSide;
        if (kind == Kind.NEST && stack.is(Items.PAPER)) {
            // 沿用现有配方纸、学习逻辑与数据包重载结果，抄录不取走羽毛。
            var recipe = PotionRecipeRegistry.get("demoness", 9);
            if (recipe == null) return ItemInteractionResult.FAIL;
            if (!client) {
                var paper = new ItemStack(ModItems.POTION_RECIPE.get());
                paper.set(ModDataComponents.RECIPE_DATA.get(), recipe);
                stack.consume(1, player);
                ItemHandlerHelper.giveItemToPlayer(player, paper);
                level.playSound(null, pos, SoundEvents.BOOK_PAGE_TURN, SoundSource.BLOCKS, 1, 1);
            }
            return ItemInteractionResult.sidedSuccess(client);
        }
        if (kind == Kind.FLOWER && stack.is(ItemTags.HOES)) {
            if (!client && player.mayBuild() && level.destroyBlock(pos, !player.isCreative(), player)) {
                wear(stack, player, hand);
            }
            return ItemInteractionResult.sidedSuccess(client);
        }
        boolean cutting = kind == Kind.FLOWER && stack.is(Items.SHEARS);
        boolean catching = kind == Kind.WEB && stack.is(ModItems.SPIDER_BOX.get());
        if (!cutting && !catching) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        if (!client && harvest(level, pos, player)) {
            if (cutting) wear(stack, player, hand);
            else stack.consume(1, player);
            ItemHandlerHelper.giveItemToPlayer(player, new ItemStack(cutting
                    ? ModItems.SHADOW_POISON_FLOWER_PETALS.get() : ModItems.CAPTURED_SPIDER.get()));
        }
        return ItemInteractionResult.sidedSuccess(client);
    }

    private static void wear(ItemStack stack, Player player, InteractionHand hand) {
        stack.hurtAndBreak(1, player, hand == InteractionHand.MAIN_HAND ? EquipmentSlot.MAINHAND : EquipmentSlot.OFFHAND);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (kind == Kind.FLOWER || !player.getMainHandItem().isEmpty()) return InteractionResult.PASS;
        // 原版先调用主手空手交互，返回 PASS 才会继续尝试副手。
        var offhand = player.getOffhandItem();
        if ((kind == Kind.WEB && offhand.is(ModItems.SPIDER_BOX.get()))
                || (kind == Kind.NEST && offhand.is(Items.PAPER))) return InteractionResult.PASS;
        if (player instanceof ServerPlayer server && level instanceof ServerLevel world) {
            boolean guarded = kind == Kind.NEST && !world.getEntities(ModEntities.SERPENT_BIRD.get(),
                    new AABB(pos).inflate(7), bird -> bird.isAlive() && bird.guards(pos)).isEmpty();
            if (guarded && !player.isShiftKeyDown()) {
                hint(player, "guarded");
                return InteractionResult.CONSUME;
            }
            if (harvest(level, pos, player)) {
                ItemHandlerHelper.giveItemToPlayer(player, new ItemStack(kind == Kind.WEB
                        ? Items.STRING : ModItems.SERPENT_BIRD_BLACK_FEATHER.get()));
                if (guarded) AssassinActing.stealFeather(server, pos);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    private boolean harvest(Level level, BlockPos pos, Player player) {
        // 同一刻两人交互也必须重新读方块，不能依赖进入回调时的旧状态。
        BlockState current = level.getBlockState(pos);
        if (!current.is(this) || !player.mayBuild()) return false;
        if (!current.getValue(AVAILABLE)) {
            hint(player, "empty");
            return false;
        }
        if (!level.setBlock(pos, current.setValue(AVAILABLE, false), Block.UPDATE_ALL)) return false;
        level.scheduleTick(pos, this, kind.recovery);
        level.playSound(null, pos, kind == Kind.FLOWER ? SoundEvents.SHEEP_SHEAR : SoundEvents.SWEET_BERRY_BUSH_PICK_BERRIES,
                SoundSource.BLOCKS, 0.8F, 1.1F);
        level.gameEvent(player, GameEvent.BLOCK_CHANGE, pos);
        return true;
    }

    private static void hint(Player player, String key) {
        player.displayClientMessage(Component.translatable("message.lordofmysteries.forage." + key), true);
    }

    @Override
    public boolean isValidBonemealTarget(LevelReader level, BlockPos pos, BlockState state) {
        return kind == Kind.FLOWER && (!state.getValue(AVAILABLE)
                || !HerbBlock.plantingSites(level, pos, state).isEmpty());
    }

    @Override
    public boolean isBonemealSuccess(Level level, RandomSource random, BlockPos pos, BlockState state) {
        return kind == Kind.FLOWER;
    }

    @Override
    public void performBonemeal(ServerLevel level, RandomSource random, BlockPos pos, BlockState state) {
        if (kind != Kind.FLOWER) return;
        if (state.getValue(AVAILABLE)) {
            HerbBlock.spread(level, random, pos, defaultBlockState());
        } else if (level.setBlock(pos, state.setValue(AVAILABLE, true), UPDATE_ALL)) {
            // 取消上次剪花的恢复计时，避免再次采剪沿用旧的开花时间。
            level.getBlockTicks().clearArea(new BoundingBox(pos));
        }
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (!state.getValue(AVAILABLE)) {
            level.setBlock(pos, state.setValue(AVAILABLE, true), Block.UPDATE_ALL);
        }
    }
}
