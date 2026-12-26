package com.nightydead.lordofmysteries.client;

import com.nightydead.lordofmysteries.pathway.impl.demoness.DemonessPathway;
import com.nightydead.lordofmysteries.skills.ModSkills;

import java.util.Set;

/**
 * 客户端非凡数据缓存中心
 * 存储从服务端通过网络包同步过来的神秘学属性数据
 * 专供 HUD 渲染器（{@link ModHUDOverlay}）每帧提取使用
 * <p>
 * 所有字段均为 static，因为客户端只有一个玩家，无需多实例管理
 */
public class ClientDataCache {

    /** 当前理智值 */
    private static int sanity = 100;
    /** 理智上限值 */
    private static int maxSanity = 100;
    /** 当前灵性值 */
    private static int spirituality = 0;
    /** 灵性上限值 */
    private static int maxSpirituality = 0;
    /** 魔药消化进度（绝对值） */
    private static int digestion = 0;
    /** 当前序列的消化度上限 */
    private static int maxDigestion = 0;
    /** 当前途径 ID（如 "fool"），"none" 表示凡人 */
    private static String pathway = "none";
    /** 当前序列号（0~9，数字越小等级越高），10 表示凡人 */
    private static int sequence = 10;

    /** 灵视界面开关（预留功能，未来可绑定快捷键切换） */
    private static boolean spiritVisionActive = false;

    /** 已学魔药配方集合，格式 "pathway:sequence" */
    private static Set<String> learnedRecipes = Set.of();

    /** 当前在技能轮盘中选中的技能 ID（null 表示未选中），供 C 键使用与右下角 HUD 显示 */
    private static String selectedSkillId = null;

    /** 服务端同步的刺客状态。持续时间与冷却均为剩余游戏刻，不在客户端预测。 */
    public record AssassinState(boolean hidden, int alertedEntityId, int lightnessTicks, int blowTicks,
                                int lightnessCooldown, int blowCooldown) {
        private static final AssassinState EMPTY = new AssassinState(false, -1, 0, 0, 0, 0);
    }
    private static AssassinState assassinState = AssassinState.EMPTY;

    public static void setAssassinState(boolean hidden, int alertedEntityId, int lightnessTicks, int blowTicks,
                                        int lightnessCooldown, int blowCooldown) {
        assassinState = new AssassinState(hidden, alertedEntityId, lightnessTicks, blowTicks,
                lightnessCooldown, blowCooldown);
    }

    public static AssassinState getAssassinState() { return assassinState; }

    public static boolean isAssassin() { return DemonessPathway.isAssassin(pathway, sequence); }

    // ==================== 理智 (Sanity) ====================

    /** 设置当前理智值和上限 */
    public static void setSanity(int value, int maximum) {
        sanity = value;
        maxSanity = maximum;
    }
    /** 获取当前理智值 */
    public static int getSanity() { return sanity; }
    /** 获取理智上限值 */
    public static int getMaxSanity() { return maxSanity; }

    // ==================== 灵性 (Spirituality) ====================

    /** 设置当前灵性值 */
    public static void setSpirituality(int value) { spirituality = value; }
    /** 获取当前灵性值 */
    public static int getSpirituality() { return spirituality; }

    /** 设置灵性上限值 */
    public static void setMaxSpirituality(int value) { maxSpirituality = value; }
    /** 获取灵性上限值 */
    public static int getMaxSpirituality() { return maxSpirituality; }

    // ==================== 消化度 (Digestion) ====================

    /** 设置魔药消化进度 */
    public static void setDigestion(int value) { digestion = value; }
    /** 获取魔药消化进度 */
    public static int getDigestion() { return digestion; }
    /** 设置消化度上限 */
    public static void setMaxDigestion(int value) { maxDigestion = value; }
    /** 获取消化度上限 */
    public static int getMaxDigestion() { return maxDigestion; }

    // ==================== 灵视状态 (Spirit Vision) ====================

    /** 设置灵视界面开关状态 */
    public static void setSpiritVisionActive(boolean active) { spiritVisionActive = active; }
    /** 获取灵视界面是否激活 */
    public static boolean isSpiritVisionActive() { return spiritVisionActive; }

    // ==================== 途径与序列 (Pathway & Sequence) ====================

    /** 设置当前途径 ID */
    public static void setPathway(String value) { pathway = value; }
    /** 获取当前途径 ID */
    public static String getPathway() { return pathway; }

    /** 设置当前序列号 */
    public static void setSequence(int value) {
        sequence = value;
        // 途径同步和登出均先写入途径再写入序列，避免上个角色的倒计时残留。
        if (!isAssassin()) assassinState = AssassinState.EMPTY;
    }
    /** 获取当前序列号 */
    public static int getSequence() { return sequence; }

    // ==================== 已学配方 (Learned Recipes) ====================

    /** 设置已学配方集合 */
    public static void setLearnedRecipes(Set<String> recipes) { learnedRecipes = Set.copyOf(recipes); }
    /** 获取已学配方集合的不可变视图 */
    public static Set<String> getLearnedRecipes() { return learnedRecipes; }
    /** 检查是否已学习某个配方 */
    public static boolean hasLearnedRecipe(String pathway, int sequence) {
        return learnedRecipes.contains(pathway + ":" + sequence);
    }

    // ==================== 选中技能 (Selected Skill) ====================

    /** 设置当前选中的技能 ID（null 表示未选中） */
    public static void setSelectedSkillId(String id) { selectedSkillId = id; }
    /** 获取当前选中的技能 ID（null 表示未选中） */
    public static String getSelectedSkillId() { return selectedSkillId; }

    /**
     * 获取当前选中且在玩家现有途径/序列下可用的技能
     * 若未选中、技能不存在或尚未解锁，则返回 null。
     *
     * @return 可用的技能条目，不可用时为 null
     */
    public static ModSkills.SkillEntry getAvailableSelectedSkill() {
        var skill = ModSkills.getEntry(selectedSkillId);
        return skill != null && ModSkills.getAvailableSkills(pathway, sequence).contains(skill) ? skill : null;
    }
}
