package com.nightydead.lordofmysteries.data;

import com.nightydead.lordofmysteries.network.SyncSanityPacket;
import com.nightydead.lordofmysteries.network.SyncSpiritualityPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.network.PacketDistributor;

/** 先按行为执行者计算实际消耗，余额检查、扣除和提示共用同一份数值。 */
public record MysticalCost(int spirituality, int sanity) {
    private static final MysticalCost FREE = new MysticalCost(0, 0);

    public static boolean isExempt(Player player) {
        return player.isCreative();
    }

    public static MysticalCost of(Player player, int spirituality, int sanity) {
        return isExempt(player) ? FREE : new MysticalCost(spirituality, sanity);
    }

    public static MysticalCost skill(Player player, PlayerData data, int baseSpirituality) {
        return of(player, Math.round(baseSpirituality * data.getStackCostMultiplier()), 0);
    }

    public void apply(PlayerData data) {
        if (spirituality > 0) data.addSpirituality(-spirituality);
        if (sanity > 0) data.addSanity(-sanity);
    }

    public void applyAndSync(ServerPlayer player, PlayerData data) {
        apply(data);
        if (spirituality > 0) {
            PacketDistributor.sendToPlayer(player,
                    new SyncSpiritualityPacket(data.getSpirituality(), data.getMaxSpiritual()));
        }
        if (sanity > 0) {
            PacketDistributor.sendToPlayer(player, new SyncSanityPacket(data.getSanity(), data.getMaxSanity()));
        }
    }
}
