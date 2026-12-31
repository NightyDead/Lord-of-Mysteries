package com.nightydead.lordofmysteries.client;

import com.nightydead.lordofmysteries.pathway.AbilityProfile;
import com.nightydead.lordofmysteries.skills.ModSkills;

import java.util.List;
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
    private static AbilityProfile abilities = AbilityProfile.EMPTY;
    private static List<ModSkills.SkillEntry> skills = List.of();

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

    public static boolean isAssassin() { return abilities.has("demoness", 9); }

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

    /** 身份与所持能力一次更新。补服后即使主途径不变，也要更新技能池。 */
    public static void setIdentity(String primary, int current, AbilityProfile profile) {
        pathway = primary;
        sequence = current;
        abilities = profile;
        skills = ModSkills.getAvailableSkills(primary, profile);
        if (!isAssassin()) assassinState = AssassinState.EMPTY;
        if (selectedSkillId != null && skills.stream().noneMatch(skill -> skill.id().equals(selectedSkillId))) {
            selectedSkillId = null;
        }
    }

    public static AbilityProfile getAbilities() { return abilities; }
    public static List<ModSkills.SkillEntry> getSkills() { return skills; }
    /** 获取当前途径 ID */
    public static String getPathway() { return pathway; }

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
     * 没有有效选择时回退到第一个可用槽位，空轮盘返回 null。
     *
     * @return 可用的技能条目，不可用时为 null
     */
    public static ModSkills.SkillEntry getAvailableSelectedSkill() {
        return ClientPreferences.currentSkill(selectedSkillId);
    }
}
