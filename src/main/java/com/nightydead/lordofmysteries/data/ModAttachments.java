package com.nightydead.lordofmysteries.data;

import com.nightydead.lordofmysteries.LordofMysteries;
import com.nightydead.lordofmysteries.pathway.impl.demoness.AssassinState;
import com.nightydead.lordofmysteries.pathway.impl.fool.SeerSenses;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

import java.util.function.Supplier;

/**
 * 模组数据附加组件（Attachment）注册类
 * 负责在 1.21.1 架构下利用 NeoForge Attachment 核心将超凡属性持久化挂载到实体上
 */
public class ModAttachments {

    /** Attachment 类型延迟注册表，使用模组 ID 作为命名空间 */
    public static final DeferredRegister<AttachmentType<?>> ATTACHMENT_TYPES =
            DeferredRegister.create(NeoForgeRegistries.Keys.ATTACHMENT_TYPES, LordofMysteries.MODID);

    /**
     * 玩家非凡数据附加组件
     * 自动挂载 PlayerData，依赖其内部的序列化 CODEC 闭环读写存储
     */
    public static final Supplier<AttachmentType<PlayerData>> PLAYER_DATA = ATTACHMENT_TYPES.register(
            "player_data", () -> AttachmentType.builder(PlayerData::new)
                    .serialize(PlayerData.CODEC)
                    .build()
    );

    /**
     * 玩家已学魔药配方附加组件
     * 持久化存储已学习的配方（pathway:sequence 集合），死亡不掉
     */
    public static final Supplier<AttachmentType<LearnedRecipesData>> LEARNED_RECIPES = ATTACHMENT_TYPES.register(
            "learned_recipes", () -> AttachmentType.builder(LearnedRecipesData::new)
                    .serialize(LearnedRecipesData.CODEC)
                    .build()
    );

    /** 临时预感与灵性之墙随玩家实例销毁，不写入存档。 */
    public static final Supplier<AttachmentType<SeerSenses>> SEER_SENSES = ATTACHMENT_TYPES.register(
            "seer_senses", () -> AttachmentType.builder(SeerSenses::new).build());

    /** 保留技能冷却和近期扮演目标的截止时间，隐蔽、轻身与蓄力随玩家实例重置。 */
    public static final Supplier<AttachmentType<AssassinState>> ASSASSIN_STATE = ATTACHMENT_TYPES.register(
            "assassin_state", () -> AttachmentType.builder(AssassinState::new).serialize(AssassinState.CODEC).build());

    /** 玩家死亡后仍保留知识之书的采集记录和提示状态。 */
    public static final Supplier<AttachmentType<KnowledgeProgress>> KNOWLEDGE_PROGRESS = ATTACHMENT_TYPES.register(
            "knowledge_progress", () -> AttachmentType.builder(() -> KnowledgeProgress.EMPTY)
                    .serialize(KnowledgeProgress.CODEC)
                    .copyOnDeath()
                    .build()
    );

    /**
     * 将 Attachment 注册表绑定到模组事件总线
     */
    public static void register(IEventBus eventBus) {
        ATTACHMENT_TYPES.register(eventBus);
    }
}
