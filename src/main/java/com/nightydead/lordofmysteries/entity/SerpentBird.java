package com.nightydead.lordofmysteries.entity;

import com.nightydead.lordofmysteries.block.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.FlyingMob;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** 非敌对的守巢鸟。自然生成的个体只看守自己的巢，刷怪蛋生成的个体自由盘旋。 */
public final class SerpentBird extends FlyingMob {
    private static final EntityDataAccessor<Boolean> PERCHED =
            SynchedEntityData.defineId(SerpentBird.class, EntityDataSerializers.BOOLEAN);
    private float lastFold;
    private float fold;
    private BlockPos home;
    private boolean guarding;
    private int fleeing;

    public SerpentBird(EntityType<? extends SerpentBird> type, Level level) {
        super(type, level);
        setNoGravity(true);
    }

    public static AttributeSupplier.Builder attributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 16).add(Attributes.MOVEMENT_SPEED, 0.25);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(PERCHED, false);
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            lastFold = fold;
            fold = Mth.approach(fold, entityData.get(PERCHED) ? 1 : 0, 0.1F);
        }
    }

    public float fold(float partialTick) {
        return Mth.lerp(partialTick, lastFold, fold);
    }

    public void bindToNest(BlockPos pos) {
        home = pos.immutable();
        guarding = true;
        setPersistenceRequired();
    }

    public boolean guards(BlockPos pos) {
        return guarding && pos.equals(home);
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (home == null) home = blockPosition();
        if (guarding && level().isLoaded(home) && !level().getBlockState(home).is(ModBlocks.SERPENT_BIRD_NEST.get())) {
            guarding = false;
            entityData.set(PERCHED, false);
            fleeing = 80;
        }
        if (fleeing > 0) {
            setDeltaMovement(getDeltaMovement().lerp(new Vec3(0.17, 0.22, 0.05), 0.15));
            if (--fleeing == 0 && !hasCustomName() && !isLeashed()) discard();
            return;
        }

        double phase = (tickCount + getId() * 17L) * 0.046;
        boolean resting = guarding && (tickCount + getId()) % 360 < 90 && hurtTime == 0;
        Vec3 center = Vec3.atBottomCenterOf(home);
        Vec3 goal = resting ? center.add(0, 0.35, 0)
                : center.add(Math.cos(phase) * 3.6, hurtTime > 0 ? 5 : 2.8 + Math.sin(phase * 2), Math.sin(phase) * 3.6);
        Vec3 offset = goal.subtract(position());
        entityData.set(PERCHED, resting && offset.lengthSqr() < 0.36);
        if (horizontalCollision && !resting) offset = offset.add(0, 4, 0);
        Vec3 velocity = getDeltaMovement().lerp(offset.scale(0.34 / Math.max(1.5, offset.length())), 0.28);
        setDeltaMovement(velocity);
        if (velocity.horizontalDistanceSqr() > 0.001) {
            float yaw = (float) (Mth.atan2(velocity.z, velocity.x) * Mth.RAD_TO_DEG) - 90;
            setYRot(Mth.approachDegrees(getYRot(), yaw, 14));
            yBodyRot = yHeadRot = getYRot();
        }
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (home != null) tag.putLong("Home", home.asLong());
        tag.putBoolean("Guarding", guarding);
        tag.putInt("Fleeing", fleeing);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("Home")) home = BlockPos.of(tag.getLong("Home"));
        guarding = home != null && tag.getBoolean("Guarding");
        fleeing = tag.getInt("Fleeing");
    }
}
