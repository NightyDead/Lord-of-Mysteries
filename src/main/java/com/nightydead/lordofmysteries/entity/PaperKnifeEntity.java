package com.nightydead.lordofmysteries.entity;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ItemSupplier;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.entity.projectile.ThrowableProjectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * 「化纸为刀」- 纸刀抛射物实体
 * <p>
 * 将纸化作飞刀直线掷出：无重力、无下坠，速度 1.5 格/tick，
 * 最长飞行 20 tick（共 30 格攻击范围），命中生物造成 5 点伤害，
 * 无论是否命中目标，纸刀都会消失且不可回收
 */
public class PaperKnifeEntity extends ThrowableProjectile implements ItemSupplier {

    /** 最大飞行时长（tick），对应 30 格射程 */
    private static final int MAX_LIFETIME = 20;
    /** 命中伤害 */
    private static final float DAMAGE = 5.0F;
    // 在投掷时确定伤害，换途径或重新加载区块都不会影响已经飞出的纸刀。
    private float damage = DAMAGE;

    /**
     * 反序列化构造器
     *
     * @param type  实体类型
     * @param level 所在世界
     */
    public PaperKnifeEntity(EntityType<? extends PaperKnifeEntity> type, Level level) {
        super(type, level);
    }

    /**
     * 由发射者创建纸刀（仅绑定发射者，初速度由调用方 shoot 设置）
     *
     * @param type    实体类型
     * @param shooter 发射者
     * @param level   所在世界
     */
    public PaperKnifeEntity(EntityType<? extends PaperKnifeEntity> type, LivingEntity shooter, Level level) {
        super(type, shooter, level);
    }

    public PaperKnifeEntity(EntityType<? extends PaperKnifeEntity> type, LivingEntity shooter, Level level, float power) {
        this(type, shooter, level);
        damage = DAMAGE * power;
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putFloat("PaperKnifeDamage", damage);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        damage = tag.contains("PaperKnifeDamage") ? tag.getFloat("PaperKnifeDamage") : DAMAGE;
    }

    /** 渲染用的物品：一张纸 */
    @Override
    public ItemStack getItem() {
        return new ItemStack(Items.PAPER);
    }

    /** 纸刀无需同步实体数据 */
    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
    }

    /** 无重力：直线飞行，没有下坠 */
    @Override
    protected double getDefaultGravity() {
        return 0.0D;
    }

    /**
     * 完全自定义飞行逻辑（不调用 super.tick()，绕开默认重力与命中检测）：
     * <ul>
     *   <li>超过 20 tick（30 格）立即消失</li>
     *   <li>服务端：实体命中 → 5 点伤害后消失；方块命中 → 消失；否则继续直线前进</li>
     *   <li>客户端：本地同步移动（最终位置由服务端插值覆盖）</li>
     * </ul>
     */
    @Override
    public void tick() {
        this.baseTick();

        if (this.tickCount > MAX_LIFETIME) {
            this.discard();
            return;
        }

        Vec3 vel = this.getDeltaMovement();
        if (this.level().isClientSide) {
            this.setPos(this.getX() + vel.x, this.getY() + vel.y, this.getZ() + vel.z);
            return;
        }

        Vec3 pos = this.position();
        Vec3 next = pos.add(vel);

        // 先用方块碰撞截断射线，再查找挡板前最近的实体。
        BlockHitResult blockHit = this.level().clip(
                new ClipContext(pos, next, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
        if (!blockHit.isInside()) {
            Vec3 visibleEnd = blockHit.getLocation();
            EntityHitResult entityHit = ProjectileUtil.getEntityHitResult(
                    this, pos, visibleEnd,
                    this.getBoundingBox().expandTowards(visibleEnd.subtract(pos)).inflate(1.0),
                    this::canHitEntity, pos.distanceToSqr(visibleEnd));
            if (entityHit != null) {
                this.onHit(entityHit);
                return;
            }
        }

        if (blockHit.getType() != HitResult.Type.MISS) {
            this.onHitBlock(blockHit);
            return;
        }

        this.setPos(next.x, next.y, next.z);
    }

    /** 命中生物：造成 5 点抛射物伤害，纸刀消失（不可回收） */
    @Override
    protected void onHitEntity(EntityHitResult result) {
        Entity target = result.getEntity();
        Entity owner = this.getOwner();
        target.hurt(this.damageSources().thrown(this, owner), damage);
        this.discard();
    }

    /** 命中方块：纸刀撞墙消失（不可回收） */
    @Override
    protected void onHitBlock(BlockHitResult result) {
        this.discard();
    }

    /** 不可命中发射者本人 */
    @Override
    protected boolean canHitEntity(Entity entity) {
        if (entity instanceof Player target && getOwner() instanceof Player shooter
                && !shooter.canHarmPlayer(target)) return false;
        return super.canHitEntity(entity) && entity != this.getOwner();
    }
}
