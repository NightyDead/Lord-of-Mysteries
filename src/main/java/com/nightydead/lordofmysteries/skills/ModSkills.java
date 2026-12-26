package com.nightydead.lordofmysteries.skills;

import com.google.common.base.Suppliers;
import com.nightydead.lordofmysteries.item.ModItems;
import com.nightydead.lordofmysteries.pathway.impl.demoness.DemonessPathway;
import com.nightydead.lordofmysteries.pathway.impl.fool.FoolPathway;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.List;
import java.util.function.Supplier;

/**
 * 模组技能注册中心
 * 定义所有可用的主动技能及其解锁条件，供技能轮盘 UI 查询使用
 * <p>
 * 凡人（无途径）→ 返回空列表，轮盘显示灰色空盘 + "凡人之躯"提示
 * 占卜家（愚者途径·序列9）→ 占卜、灵性之墙
 * 小丑（愚者途径·序列8及以上）→ 额外解锁化纸为刀
 * 刺客（魔女途径·序列9）→ 轻身、全力一击
 * 灵视为通用技能，由 V 键直接切换，不走轮盘
 */
public class ModSkills {

    /** 技能唯一标识 — 占卜 */
    public static final String ID_DIVINATION = "divination";
    /** 技能唯一标识 — 化纸为刀 */
    public static final String ID_PAPER_KNIFE = "paper_knife";

    /**
     * 技能条目包含渲染所用的物品图标，首次显示时构造。
     */
    public record SkillEntry(String id, Component name, int color, Supplier<ItemStack> icon) {}

    /** 占卜 — 淡金色调 */
    public static final SkillEntry DIVINATION = new SkillEntry(
            ID_DIVINATION,
            Component.translatable("skill.lordofmysteries.divination"),
            0xFFCCAA44,
            Suppliers.memoize(() -> new ItemStack(ModItems.CITRINE_PENDULUM.get()))
    );

    /** 化纸为刀 — 纸张般的米白色调 */
    public static final SkillEntry PAPER_KNIFE = new SkillEntry(
            ID_PAPER_KNIFE,
            Component.translatable("skill.lordofmysteries.paper_knife"),
            0xFFDDD9C4,
            Suppliers.memoize(() -> new ItemStack(Items.PAPER))
    );

    public static final String ID_WALL = "spirituality_wall";
    public static final SkillEntry WALL = new SkillEntry(
            ID_WALL, Component.translatable("skill.lordofmysteries.spirituality_wall"), 0xFF8ED9DD,
            Suppliers.memoize(() -> new ItemStack(ModItems.RITUAL_DAGGER.get()))
    );

    public static final String ID_LIGHTNESS = "lightness";
    public static final SkillEntry LIGHTNESS = new SkillEntry(
            ID_LIGHTNESS, Component.translatable("skill.lordofmysteries.lightness"), 0xFF98DFD3,
            Suppliers.memoize(() -> new ItemStack(Items.FEATHER))
    );

    public static final String ID_MIGHTY_BLOW = "mighty_blow";
    public static final SkillEntry MIGHTY_BLOW = new SkillEntry(
            ID_MIGHTY_BLOW, Component.translatable("skill.lordofmysteries.mighty_blow"), 0xFFFF9AA8,
            Suppliers.memoize(() -> new ItemStack(Items.IRON_SWORD))
    );

    private static final List<SkillEntry> SEER_SKILLS = List.of(DIVINATION, WALL);
    private static final List<SkillEntry> CLOWN_SKILLS = List.of(DIVINATION, PAPER_KNIFE, WALL);
    private static final List<SkillEntry> ASSASSIN_SKILLS = List.of(LIGHTNESS, MIGHTY_BLOW);

    /**
     * 根据技能 ID 查找对应的技能条目
     *
     * @param id 技能唯一标识
     * @return 技能条目，未找到返回 null
     */
    public static SkillEntry getEntry(String id) {
        if (ID_DIVINATION.equals(id)) return DIVINATION;
        if (ID_WALL.equals(id)) return WALL;
        if (ID_PAPER_KNIFE.equals(id)) return PAPER_KNIFE;
        if (ID_LIGHTNESS.equals(id)) return LIGHTNESS;
        if (ID_MIGHTY_BLOW.equals(id)) return MIGHTY_BLOW;
        return null;
    }

    /**
     * 根据玩家当前途径和序列号，返回可用技能列表
     *
     * @param pathway  途径 ID（如 "fool"），null 或 "none" 表示凡人
     * @param sequence 序列号（0~9 非凡者，10 凡人）
     * @return 可用技能列表，凡人或未实现途径返回空列表
     */
    public static List<SkillEntry> getAvailableSkills(String pathway, int sequence) {
        if (DemonessPathway.isAssassin(pathway, sequence)) return ASSASSIN_SKILLS;
        if (!FoolPathway.isSeer(pathway, sequence)) {
            return List.of();
        }
        return sequence <= 8 ? CLOWN_SKILLS : SEER_SKILLS;
    }
}
