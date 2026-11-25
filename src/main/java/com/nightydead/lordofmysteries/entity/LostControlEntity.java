package com.nightydead.lordofmysteries.entity;

import com.mojang.authlib.GameProfile;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
/**
 * 失控者实体
 * 玩家失控死亡后生成的敌对生物：沿用来源玩家的皮肤与名称，
 * 主动攻击玩家与其他生物，并携带导致其失控的特性列表。
 *
 * @author NightlyCode
 */
public class LostControlEntity extends PathfinderMob {
    /** 存档键：来源玩家皮肤档案 */
    private static final String SOURCE_PROFILE_TAG = "SourceProfile";
    /** 存档键：失控者的特性列表 */
    private static final String CHARACTERISTICS_TAG = "Characteristics";
    /** 同步数据：来源玩家皮肤档案（用于客户端渲染皮肤） */
    private static final EntityDataAccessor<CompoundTag> DATA_SOURCE_PROFILE = SynchedEntityData.defineId(
            LostControlEntity.class, EntityDataSerializers.COMPOUND_TAG);

    /** 来源玩家皮肤档案（解码后的缓存） */
    private Optional<GameProfile> sourceProfile = Optional.empty();
    /** 导致失控的特性列表 */
    private List<String> characteristics = List.of();

    /**
     * @param type  实体类型
     * @param level 所在世界
     */
    public LostControlEntity(EntityType<? extends LostControlEntity> type, Level level) {
        super(type, level);
        // 失控者不参与自然消失，必须被击杀或指令清除
        this.setPersistenceRequired();
    }

    /**
     * 创建失控者的属性模板
     * 生命 20、移速 0.276、攻击 9、护甲 2、索敌范围 24。
     *
     * @return 属性构建器
     */
    public static AttributeSupplier.Builder createAttributes() {
        return createMobAttributes()
                .add(Attributes.MAX_HEALTH, 20.0)
                .add(Attributes.MOVEMENT_SPEED, 0.276)
                .add(Attributes.ATTACK_DAMAGE, 9.0)
                .add(Attributes.ARMOR, 2.0)
                .add(Attributes.FOLLOW_RANGE, 24.0);
    }

    /**
     * 注册 AI 目标
     * 行为：浮水 > 近战攻击 > 避水游荡 > 注视玩家 > 随机张望；
     * 目标：优先攻击玩家，其次攻击其他生物。
     */
    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new MeleeAttackGoal(this, 1.0, true));
        this.goalSelector.addGoal(2, new WaterAvoidingRandomStrollGoal(this, 1.0));
        this.goalSelector.addGoal(3, new LookAtPlayerGoal(this, Player.class, 8.0F));
        this.goalSelector.addGoal(4, new RandomLookAroundGoal(this));

        this.targetSelector.addGoal(1, new NearestAttackableTargetGoal<>(this, Player.class, 0, true, false, null));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Mob.class, true));
    }

    /**
     * 和平难度下不主动攻击任何目标
     */
    @Override
    public boolean canAttack(LivingEntity target) {
        return this.level().getDifficulty() != Difficulty.PEACEFUL && super.canAttack(target);
    }

    /**
     * 和平难度下造成伤害失效
     */
    @Override
    public boolean doHurtTarget(Entity target) {
        return this.level().getDifficulty() != Difficulty.PEACEFUL && super.doHurtTarget(target);
    }

    /**
     * 注册同步数据：来源玩家皮肤档案，默认空标签
     */
    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_SOURCE_PROFILE, new CompoundTag());
    }

    /**
     * 同步数据更新时解码皮肤档案，供客户端渲染使用
     */
    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (DATA_SOURCE_PROFILE.equals(key)) {
            this.sourceProfile = ExtraCodecs.GAME_PROFILE.parse(NbtOps.INSTANCE, this.entityData.get(DATA_SOURCE_PROFILE))
                    .result();
        }
    }

    /**
     * 获取来源玩家的皮肤档案
     *
     * @return 皮肤档案，未知时为空
     */
    public Optional<GameProfile> getSourceProfile() {
        return this.sourceProfile;
    }

    /**
     * 设置来源玩家皮肤档案并同步到客户端
     *
     * @param profile 来源玩家皮肤档案
     */
    public void setSourceProfile(GameProfile profile) {
        Tag encoded = ExtraCodecs.GAME_PROFILE.encodeStart(NbtOps.INSTANCE, profile).result().orElse(null);
        if (encoded instanceof CompoundTag profileTag) {
            this.entityData.set(DATA_SOURCE_PROFILE, profileTag);
        }
    }

    /**
     * 获取导致失控的特性列表
     *
     * @return 特性 ID 列表（不可变）
     */
    public List<String> getCharacteristics() {
        return this.characteristics;
    }

    /**
     * 设置导致失控的特性列表
     *
     * @param characteristics 特性 ID 列表
     */
    public void setCharacteristics(List<String> characteristics) {
        this.characteristics = List.copyOf(characteristics);
    }

    /**
     * 写入皮肤档案与特性列表到存档
     */
    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        CompoundTag profileTag = this.entityData.get(DATA_SOURCE_PROFILE);
        if (!profileTag.isEmpty()) {
            tag.put(SOURCE_PROFILE_TAG, profileTag.copy());
        }
        if (!this.characteristics.isEmpty()) {
            ListTag entries = new ListTag();
            for (String characteristic : this.characteristics) {
                entries.add(StringTag.valueOf(characteristic));
            }
            tag.put(CHARACTERISTICS_TAG, entries);
        }
    }

    /**
     * 从存档读取皮肤档案与特性列表
     */
    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.entityData.set(DATA_SOURCE_PROFILE, tag.getCompound(SOURCE_PROFILE_TAG).copy());
        ListTag entries = tag.getList(CHARACTERISTICS_TAG, Tag.TAG_STRING);
        List<String> savedCharacteristics = new ArrayList<>(entries.size());
        for (int i = 0; i < entries.size(); i++) {
            savedCharacteristics.add(entries.getString(i));
        }
        this.setCharacteristics(savedCharacteristics);
    }
}
