package com.nightydead.lordofmysteries.entity;

import com.nightydead.lordofmysteries.item.custom.CharacteristicItem;
import com.nightydead.lordofmysteries.item.custom.ModPotionItem;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.portal.DimensionTransition;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForgeMod;
import org.jetbrains.annotations.NotNull;

/**
 * 可从虚空打捞的非凡掉落物。特性和主材免疫伤害，魔药碎裂时析出特性。
 */
public class IndestructibleItemEntity extends ItemEntity {

    /** 岩浆中漂浮的浸没深度（流体高度阈值） */
    private static final double LAVA_FLOAT_DEPTH = 0.12;
    /** 岩浆中最大上浮速度 */
    private static final double MAX_LAVA_RISE_SPEED = 0.12;

    /** 是否正在进行维度转移的标志位，防止重复触发 */
    private boolean isTransferringDimension = false;
    /** 悬浮属于掉落实体，写进物品组件会让打捞后的特性无法与同类合堆。 */
    private static final EntityDataAccessor<Boolean> HOVERING =
            SynchedEntityData.defineId(IndestructibleItemEntity.class, EntityDataSerializers.BOOLEAN);

    /**
     * 构造不可破坏物品实体（通过 EntityType 创建）
     *
     * @param type  实体类型
     * @param level 所在世界
     */
    public IndestructibleItemEntity(EntityType<? extends ItemEntity> type, Level level) {
        super(type, level);
        initIndestructible();
    }

    /**
     * 构造不可破坏物品实体（通过坐标创建）
     *
     * @param level 所在世界
     * @param x     X 坐标
     * @param y     Y 坐标
     * @param z     Z 坐标
     * @param stack 携带的物品堆栈
     */
    public IndestructibleItemEntity(Level level, double x, double y, double z, ItemStack stack) {
        this(ModEntities.INDESTRUCTIBLE_ITEM.get(), level);
        this.setPos(x, y, z);
        this.setItem(stack);
        this.setDeltaMovement(level.random.nextDouble() * 0.2 - 0.1, 0.2, level.random.nextDouble() * 0.2 - 0.1);
    }

    /** 初始化不可破坏属性：设置无敌状态和无限生命周期 */
    private void initIndestructible() {
        this.setInvulnerable(true);
        this.setUnlimitedLifetime();
    }

    /**
     * 设置携带物品
     * 除魔药以外的物品（特性/主材）设为无敌；魔药则保留可受伤以支持碎裂机制。
     */
    @Override
    public void setItem(ItemStack stack) {
        super.setItem(stack);
        this.setInvulnerable(!(stack.getItem() instanceof ModPotionItem));
        refreshLifetime();
    }

    private void refreshLifetime() {
        // 原版无限寿命的掉落物禁止合堆。特性改用定期续期，仍由原版核对拾取权限和物品组件。
        if (getItem().getItem() instanceof CharacteristicItem && !isAbsoluteHovering()) {
            if (getAge() == Short.MIN_VALUE || getAge() >= 0) setExtendedLifetime();
        } else {
            setUnlimitedLifetime();
        }
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(HOVERING, false);
    }

    public boolean isAbsoluteHovering() {
        return getEntityData().get(HOVERING);
    }

    public void setAbsoluteHovering(boolean hovering) {
        getEntityData().set(HOVERING, hovering);
        setNoGravity(hovering);
        refreshLifetime();
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (isAbsoluteHovering()) tag.putBoolean("IsAbsoluteHovering", true);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setAbsoluteHovering(tag.getBoolean("IsAbsoluteHovering"));
    }

    /**
     * 仅非魔药物品（特性/主材）免疫火焰伤害；
     * 魔药不免疫，以便火焰/岩浆伤害触发碎裂析出特性
     */
    @Override
    public boolean fireImmune() {
        return !(this.getItem().getItem() instanceof ModPotionItem) || super.fireImmune();
    }

    /**
     * 受伤处理
     * 特性/主材：仅允许“掉出世界”伤害（用于触发虚空打捞，悬浮在出生点上方时不响应），其余伤害全部免疫；
     * 魔药：来自创造模式玩家的伤害直接销毁；其他伤害触发魔药碎裂逻辑后销毁实体。
     *
     * @param damageSource 伤害来源
     * @param damage       伤害数值
     * @return 是否成功造成伤害
     */
    @Override
    public boolean hurt(@NotNull DamageSource damageSource, float damage) {
        if (!(this.getItem().getItem() instanceof ModPotionItem potion)) {
            return damageSource.is(DamageTypes.FELL_OUT_OF_WORLD) && !isAtOverworldSpawn();
        }
        if (this.isRemoved() || damageSource.is(DamageTypes.FELL_OUT_OF_WORLD) || damageSource.is(DamageTypes.IN_WALL)) {
            return false;
        }
        if (!this.level().isClientSide()) {
            if (!damageSource.isCreativePlayer()) {
                this.markHurt();
                potion.onDestroyed(this, damageSource);
            }
            this.discard();
        }
        return true;
    }

    /**
     * 同步数据更新钩子
     * 若物品处于悬浮状态且位于主世界出生点，立即锁定其物理状态。
     */
    @Override
    public void onSyncedDataUpdated(@NotNull EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (this.isAbsoluteHovering() && isAtOverworldSpawn()) {
            lockPhysicalState();
        }
    }

    /**
     * 每刻更新
     * 1. 悬浮物品离开出生点则取消悬浮，否则锁定物理状态；
     * 2. 接近岩浆表面时减慢上浮，使物品漂浮在液面附近；
     * 3. 定期刷新无限生命周期，保证实体永不自然消失。
     */
    @Override
    public void tick() {
        if (this.isAbsoluteHovering()) {
            if (!isAtOverworldSpawn()) {
                this.setAbsoluteHovering(false);
            } else {
                lockPhysicalState();
            }
        }

        double lavaDepth = this.getFluidTypeHeight(NeoForgeMod.LAVA_TYPE.value());
        if (lavaDepth > LAVA_FLOAT_DEPTH) {
            Vec3 motion = this.getDeltaMovement();
            double riseSpeed = Math.min(MAX_LAVA_RISE_SPEED, lavaDepth - LAVA_FLOAT_DEPTH);
            this.setDeltaMovement(motion.x * 0.8, riseSpeed, motion.z * 0.8);
            this.hasImpulse = true;
        }

        super.tick();

        if (this.isAbsoluteHovering() && isAtOverworldSpawn()) {
            this.setDeltaMovement(Vec3.ZERO);
            this.hasImpulse = false;
        }

        if (!this.level().isClientSide() && this.tickCount % 20 == 0) {
            refreshLifetime();
        }
    }

    /**
     * 将悬浮实体的移动向量与插值历史焊死在原地，阻断客户端抖动
     */
    private void lockPhysicalState() {
        this.setDeltaMovement(Vec3.ZERO);
        this.setNoGravity(true);
        this.hasImpulse = false;
        this.xo = this.getX();
        this.yo = this.getY();
        this.zo = this.getZ();
    }

    /** 检测实体是否位于主世界出生点附近（用于判断是否应悬浮） */
    private boolean isAtOverworldSpawn() {
        if (this.level().dimension() != Level.OVERWORLD) return false;
        BlockPos spawnPos = this.level().getSharedSpawnPos();
        return Math.abs(this.getX() - (spawnPos.getX() + 0.5)) < 2.0
                && Math.abs(this.getY() - (spawnPos.getY() + 3.0)) < 5.0
                && Math.abs(this.getZ() - (spawnPos.getZ() + 0.5)) < 2.0;
    }

    /**
     * 虚空打捞逻辑
     * 实体跌落到世界底部以下时，将其传送到主世界出生点上方并永久悬浮展示；
     * 若当前不在主世界，则先执行跨维度转移。
     */
    @Override
    public void checkBelowWorld() {
        if (this.isTransferringDimension || this.getY() >= (double)(this.level().getMinBuildHeight() - 20)) return;

        if (!this.level().isClientSide() && this.level() instanceof ServerLevel currentLevel) {
            ServerLevel overworld = currentLevel.getServer().getLevel(Level.OVERWORLD);
            if (overworld != null) {
                BlockPos spawnPos = overworld.getSharedSpawnPos();
                double tx = spawnPos.getX() + 0.5, ty = spawnPos.getY() + 3.0, tz = spawnPos.getZ() + 0.5;

                this.setAbsoluteHovering(true);
                this.setDeltaMovement(Vec3.ZERO);

                if (currentLevel.dimension() != Level.OVERWORLD) {
                    this.isTransferringDimension = true;
                    this.changeDimension(new DimensionTransition(
                            overworld, new Vec3(tx, ty, tz), Vec3.ZERO, this.getYRot(), this.getXRot(),
                            entity -> {
                                if (entity instanceof IndestructibleItemEntity indestructible) {
                                    indestructible.isTransferringDimension = false;
                                    indestructible.setAbsoluteHovering(true);
                                    indestructible.setDeltaMovement(Vec3.ZERO);
                                }
                            }
                    ));
                } else {
                    this.teleportTo(tx, ty, tz);
                }
            }
        }
    }
}
