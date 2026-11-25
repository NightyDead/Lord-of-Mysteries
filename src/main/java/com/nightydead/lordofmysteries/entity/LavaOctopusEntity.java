package com.nightydead.lordofmysteries.entity;

import com.nightydead.lordofmysteries.LordofMysteries;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.GlowSquid;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;

/**
 * 拉瓦章鱼（Lava Octopus）
 * 继承荧光鱿鱼，生活在下界岩浆湖中。
 * 沿用荧光鱿鱼的模型和游泳动画，在岩浆中自主游动并免疫火焰。
 * 仅在大型岩浆湖中生成。
 * 会主动浮向岩浆表面以便玩家发现和狩猎。
 */
@SuppressWarnings("deprecation")
public class LavaOctopusEntity extends GlowSquid {

    /** 岩浆湖最小规模阈值：检查范围内至少需要的岩浆方块数量（降低门槛，避免过度限制生成） */
    private static final int MIN_LAVA_BLOCK_COUNT = 10;
    /** 水平检测范围半径 */
    private static final int CHECK_RADIUS = 3;
    /** 上浮检测深度：距离岩浆表面超过此距离时触发上浮 */
    private static final int SURFACE_DETECT_DEPTH = 5;

    /**
     * @param entityType 实体类型
     * @param level      所在世界
     */
    public LavaOctopusEntity(EntityType<? extends GlowSquid> entityType, Level level) {
        super(entityType, level);
    }

    /**
     * 注册 AI：仅使用自定义的章鱼游泳目标（代替原版鱿鱼游动）
     */
    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new OctopusSwimGoal());
    }

    /**
     * 在岩浆中也视为"在水中"，使鱿鱼游泳AI正常工作
     * 覆盖 isInWaterOrBubble 而非已弃用的 isInWater
     * 使用 FluidTags.LAVA 直接检测流体状态，避免已弃用的 isInLava()
     */
    @Override
    public boolean isInWaterOrBubble() {
        return super.isInWaterOrBubble() || this.level().getFluidState(this.blockPosition()).is(FluidTags.LAVA);
    }

    /**
     * 覆盖已弃用的 isInWater()，确保原版内部仍使用此方法的路径
     * （如 WaterAnimal 的溺水检测）也能正确识别岩浆为可呼吸流体
     */
    @Override
    @Deprecated
    public boolean isInWater() {
        return super.isInWater() || this.level().getFluidState(this.blockPosition()).is(FluidTags.LAVA);
    }

    /**
     * 覆盖空气供应管理，防止在岩浆中被识别为"缺水"而溺水
     * 在岩浆中始终维持满空气值，等价于水生生物在水中呼吸
     */
    @Override
    protected void handleAirSupply(int airSupply) {
        if (this.level().getFluidState(this.blockPosition()).is(FluidTags.LAVA)) {
            // 岩浆中等价于在水中：满空气，永不溺水
            this.setAirSupply(this.getMaxAirSupply());
            return;
        }
        super.handleAirSupply(airSupply);
    }

    /**
     * 免疫火焰伤害（在岩浆中不受伤害）
     */
    @Override
    public boolean fireImmune() {
        return true;
    }

    /**
     * 每 tick 在岩浆中产生气泡粒子（覆盖荧光鱿鱼的发光粒子效果，
     * 改为冒泡粒子模拟岩浆气泡）
     */
    @Override
    public void aiStep() {
        super.aiStep();
        if (this.level().getFluidState(this.blockPosition()).is(FluidTags.LAVA)) {
            // 在岩浆中生成岩浆气泡粒子
            if (this.random.nextInt(3) == 0) {
                this.level().addParticle(
                    ParticleTypes.LAVA,
                    this.getRandomX(0.5),
                    this.getRandomY(),
                    this.getRandomZ(0.5),
                    0.0, 0.0, 0.0
                );
            }
        }
    }

    /** 保留鱿鱼的脉冲式推进，由同一个目标选择巡游、上浮和逃跑方向。 */
    private final class OctopusSwimGoal extends Goal {
        /** 巡游速度 */
        private static final float SWIM_SPEED = 0.22F;
        /** 逃跑速度（受击后短暂提速） */
        private static final float FLEE_SPEED = 0.32F;
        /** 流体检测的前置探测距离（方块） */
        private static final double LOOK_AHEAD = 1.5;
        /** 当前游动方向 */
        private Vec3 direction = Vec3.ZERO;
        /** 距下次重新选向的剩余 tick */
        private int ticksUntilTurn;
        /** 上一刻是否处于逃跑状态（状态切换时立即重选方向） */
        private boolean wasFleeing;

        private OctopusSwimGoal() {
            this.setFlags(EnumSet.of(Goal.Flag.MOVE));
        }

        /**
         * 存活且处于水/岩浆中时才启用
         */
        @Override
        public boolean canUse() {
            return isAlive() && isInWaterOrBubble();
        }

        /**
         * 停止时清空方向与计时状态
         */
        @Override
        public void stop() {
            direction = Vec3.ZERO;
            ticksUntilTurn = 0;
            wasFleeing = false;
            setMovementVector(0, 0, 0);
        }

        /** 需要每 tick 更新以维持推进力 */
        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        /**
         * 每 tick 推进：检测受击逃跑状态，必要时重选方向，并按速度设置移动向量
         */
        @Override
        public void tick() {
            boolean inLava = level().getFluidState(blockPosition()).is(FluidTags.LAVA);
            TagKey<Fluid> fluid = inLava ? FluidTags.LAVA : FluidTags.WATER;
            LivingEntity attacker = getLastHurtByMob();
            boolean fleeing = attacker != null && attacker.isAlive() && distanceToSqr(attacker) < 100.0;
            if (--ticksUntilTurn <= 0 || fleeing != wasFleeing || horizontalCollision || !staysInFluid(direction, fluid)) {
                direction = chooseDirection(fluid, inLava, fleeing ? attacker : null);
                ticksUntilTurn = fleeing ? 8 : 30 + random.nextInt(31);
            }
            wasFleeing = fleeing;

            Vec3 movement = direction.scale(fleeing ? FLEE_SPEED : SWIM_SPEED);
            setMovementVector((float) movement.x, (float) movement.y, (float) movement.z);
        }

        /**
         * 选择新的游动方向
         * 被攻击时优先远离攻击者；处于岩浆深处时倾向向上浮；
         * 否则在水平面上随机选向，多次尝试保证前路仍在流体中。
         *
         * @param fluid    当前所在流体类型
         * @param inLava   是否在岩浆中
         * @param attacker 当前攻击者（无则为 null）
         * @return 选定的方向向量
         */
        private Vec3 chooseDirection(TagKey<Fluid> fluid, boolean inLava, LivingEntity attacker) {
            if (attacker != null) {
                Vec3 away = position().subtract(attacker.position()).normalize();
                if (staysInFluid(away, fluid)) {
                    return away;
                }
            }

            boolean shouldSurface = inLava && isDeepInLava();
            for (int attempt = 0; attempt < 8; attempt++) {
                float angle = random.nextFloat() * Mth.TWO_PI;
                double vertical = shouldSurface ? 0.5 : (random.nextDouble() - 0.5) * 0.4;
                Vec3 candidate = new Vec3(Mth.cos(angle), vertical, Mth.sin(angle)).normalize();
                if (staysInFluid(candidate, fluid)) {
                    return candidate;
                }
            }
            Vec3 up = new Vec3(0, 1, 0);
            return shouldSurface && staysInFluid(up, fluid) ? up : Vec3.ZERO;
        }

        /**
         * 判断沿指定方向前进是否仍停留在同类流体中（避免撞出液面/撞墙）
         *
         * @param direction 待检测方向
         * @param fluid     目标流体类型
         * @return 中点和终点均处于该流体时返回 true
         */
        private boolean staysInFluid(Vec3 direction, TagKey<Fluid> fluid) {
            if (direction.lengthSqr() == 0.0) {
                return false;
            }
            Vec3 ahead = position().add(direction.scale(LOOK_AHEAD));
            Vec3 halfway = position().lerp(ahead, 0.5);
            return level().getFluidState(BlockPos.containing(halfway)).is(fluid)
                    && level().getFluidState(BlockPos.containing(ahead)).is(fluid);
        }

        /**
         * 判断是否深入岩浆（上方 SURFACE_DETECT_DEPTH 格仍是岩浆）
         *
         * @return 需要上浮时返回 true
         */
        private boolean isDeepInLava() {
            BlockPos.MutableBlockPos above = blockPosition().mutable();
            for (int depth = 0; depth < SURFACE_DETECT_DEPTH; depth++) {
                if (!level().getFluidState(above.move(0, 1, 0)).is(FluidTags.LAVA)) {
                    return false;
                }
            }
            return true;
        }
    }

    /** 调试计数器：限制 spawn rules 日志刷屏频率 */
    private static int debugCallCount = 0;
    /** 调试计数器：被拒绝的生成检查次数 */
    private static int debugRejectCount = 0;
    /** 调试计数器：通过生成检查的次数 */
    private static int debugPassCount = 0;
    /** 调试日志输出上限（超过后不再打印） */
    private static final int MAX_DEBUG_LOGS = 50;

    /**
     * 拉瓦章鱼的生成规则检测
     * 仿照炽足兽：从生成位置向上穿越岩浆层，岩浆上方必须为空气，
     * 且水平方向岩浆面积达到 {@link #MIN_LAVA_BLOCK_COUNT} 才允许生成。
     *
     * @param lavaOctopus 实体类型
     * @param level       生成所在世界
     * @param spawnType   生成类型
     * @param pos         生成位置
     * @param random      随机源
     * @return 允许生成返回 true
     */
    public static boolean checkLavaOctopusSpawnRules(
        EntityType<? extends LivingEntity> lavaOctopus,
        ServerLevelAccessor level,
        MobSpawnType spawnType,
        BlockPos pos,
        RandomSource random
    ) {
        debugCallCount++;
        boolean debugEnabled = debugCallCount <= MAX_DEBUG_LOGS;
        if (debugEnabled) {
            LordofMysteries.LOGGER.info("[OctopusSpawn] #{}/{} 检查生成: pos={}, dim={}, spawnType={}",
                    debugCallCount, debugRejectCount + debugPassCount, pos, level.getLevel().dimension().location(), spawnType);
        }

        // 🔥 仿照炽足兽：从 pos 向上穿越岩浆层，找到岩浆表面
        BlockPos.MutableBlockPos mutable = pos.mutable();
        do {
            mutable.move(0, 1, 0);
        } while (level.getFluidState(mutable).is(FluidTags.LAVA));

        // 穿出岩浆后必须是空气（不能在固体下方）
        if (!level.getBlockState(mutable).isAir()) {
            debugRejectCount++;
            if (debugEnabled) {
                LordofMysteries.LOGGER.info("[OctopusSpawn] ❌ 被拒: 岩浆上方非空气, 上方方块={}, 上方Y={}",
                        level.getBlockState(mutable), mutable.getY());
            }
            return false;
        }

        // 🌋 附加：岩浆范围至少达到最低阈值，避免在小岩浆池生成
        int lavaCount = 0;
        for (int dx = -CHECK_RADIUS; dx <= CHECK_RADIUS; dx++) {
            for (int dz = -CHECK_RADIUS; dz <= CHECK_RADIUS; dz++) {
                BlockPos checkPos = new BlockPos(pos.getX() + dx, pos.getY(), pos.getZ() + dz);
                if (level.getFluidState(checkPos).is(FluidTags.LAVA)) {
                    lavaCount++;
                }
            }
        }
        boolean passed = lavaCount >= MIN_LAVA_BLOCK_COUNT;
        if (passed) {
            debugPassCount++;
            if (debugEnabled) {
                LordofMysteries.LOGGER.info("[OctopusSpawn] ✅ 通过: pos={}, lavaCount={}/{}, 上方空气Y={}",
                        pos.toShortString(), lavaCount, MIN_LAVA_BLOCK_COUNT, mutable.getY());
            }
        } else {
            debugRejectCount++;
            if (debugEnabled) {
                LordofMysteries.LOGGER.info("[OctopusSpawn] ❌ 被拒: 岩浆不足, pos={}, lavaCount={}/{}",
                        pos.toShortString(), lavaCount, MIN_LAVA_BLOCK_COUNT);
            }
        }
        return passed;
    }
}
