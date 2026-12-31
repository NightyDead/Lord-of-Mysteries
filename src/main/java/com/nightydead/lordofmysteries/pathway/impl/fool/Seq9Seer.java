package com.nightydead.lordofmysteries.pathway.impl.fool;

import com.nightydead.lordofmysteries.data.ModAttachments;
import com.nightydead.lordofmysteries.data.PlayerData;
import com.nightydead.lordofmysteries.pathway.abstracts.ISequence;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.EffectCure;

/**
 * 占卜家（Fool）途径 - 序列 9「占卜家」
 * <p>
 * 晋升效果：灵性上限提升至 100（该值为愚者途径序列9专属，与其他途径同序列号无关）
 * 被动能力：在夜间或身处地底/洞穴/室内时自动获得夜视
 * 失去效果：灵性上限回退至 20（凡人水平）
 */
public class Seq9Seer implements ISequence {
    /** 占卜家专属夜视的解除标记，用于将被动夜视与药水夜视区分开 */
    private static final EffectCure SEER_NIGHT_VISION = EffectCure.get("lordofmysteries:seer_night_vision");
    /** 单次授予夜视的持续时间（tick） */
    private static final int NIGHT_VISION_DURATION = 600;
    // 原版夜视剩余 200 tick 以下会闪烁，预留一个环境检查周期。
    private static final int NIGHT_VISION_REFRESH_THRESHOLD = 220;

    /** 序列号：9（最低序列） */
    @Override
    public int getSequenceNumber() { return 9; }

    /** 本地化键：占卜家序列名称 */
    @Override
    public String getTranslationKey() { return "sequence.lordofmysteries.fool.9"; }

    /**
     * 晋升时触发：将灵性上限和当前灵性设置为 100
     */
    @Override
    public void onAbsorbed(Player player) {
        PlayerData data = player.getData(ModAttachments.PLAYER_DATA.get());
        data.setMaxSpirituality(100);
        data.setSpirituality(100);
    }

    /**
     * 失去序列时触发：将灵性上限回退至 20，超出部分截断
     */
    @Override
    public void onRemoved(Player player) {
        removePassives(player);
        PlayerData data = player.getData(ModAttachments.PLAYER_DATA.get());
        data.setMaxSpirituality(20);
        if (data.getSpirituality() > 20) {
            data.setSpirituality(20);
        }
    }

    /** 每 tick 被动逻辑：仅服务端每 20 tick 检查一次环境，夜晚或身处地底/室内时续期夜视，白天露天则移除 */
    @Override
    public void tick(Player player) {
        Level level = player.level();
        if (level.isClientSide()) return;
        if (player instanceof ServerPlayer serverPlayer) {
            var abilities = player.getData(ModAttachments.PLAYER_DATA).getAbilities();
            player.getData(ModAttachments.SEER_SENSES).tick(serverPlayer,
                    abilities.power("fool", 9), abilities.power("fool", 8));
        }
        if (player.tickCount % 20 != 0) return;

        if (!level.isNight() && level.canSeeSky(player.blockPosition())) {
            removeNightVision(player);
            return;
        }

        MobEffectInstance current = player.getEffect(MobEffects.NIGHT_VISION);
        if (current == null || isSeerNightVision(current) && current.endsWithin(NIGHT_VISION_REFRESH_THRESHOLD)) {
            MobEffectInstance passive = new MobEffectInstance(MobEffects.NIGHT_VISION, NIGHT_VISION_DURATION, 0, false, false, false);
            passive.getCures().add(SEER_NIGHT_VISION);
            player.addEffect(passive);
        }
    }

    /** 判断指定效果是否为占卜家被动授予的夜视（带专属解除标记） */
    public static boolean isSeerNightVision(MobEffectInstance effect) {
        return effect != null && effect.is(MobEffects.NIGHT_VISION) && effect.getCures().contains(SEER_NIGHT_VISION);
    }

    @Override
    public void removePassives(Player player) {
        clearSenses(player);
    }

    public static void clearSenses(Player player) {
        removeNightVision(player);
        if (player.hasData(ModAttachments.SEER_SENSES)) player.removeData(ModAttachments.SEER_SENSES);
    }

    /** 若玩家身上的夜视来自占卜家被动，则将其移除 */
    public static void removeNightVision(Player player) {
        if (isSeerNightVision(player.getEffect(MobEffects.NIGHT_VISION))) {
            player.removeEffect(MobEffects.NIGHT_VISION);
        }
    }
}
