package com.nightydead.lordofmysteries.pathway.impl.demoness;

import com.nightydead.lordofmysteries.data.ModAttachments;
import com.nightydead.lordofmysteries.network.SyncDigestionPacket;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.monster.Enemy;
import net.neoforged.neoforge.network.PacketDistributor;

/** 仅由服务端在造成实际伤害、成功取走守巢黑羽后调用。 */
public final class AssassinActing {
    private AssassinActing() {}

    static boolean backstab(ServerPlayer player, LivingEntity target) {
        if (target instanceof TamableAnimal pet && pet.isTame()) return false;
        if (!(target instanceof Animal || target instanceof Enemy)) return false;
        return award(player, target.getStringUUID(), target instanceof Enemy ? 2 : 1, "acting_strike");
    }

    public static void stealFeather(ServerPlayer player, BlockPos pos) {
        award(player, player.level().dimension().location() + "/" + pos.asLong(), 3, "acting_feather");
    }

    private static boolean award(ServerPlayer player, String key, int amount, String message) {
        if (!player.isAlive() || player.isCreative() || player.isSpectator()) return false;
        var data = player.getData(ModAttachments.PLAYER_DATA);
        if (!DemonessPathway.isAssassin(data.getCurrentPathway(), data.getCurrentSequence())) return false;
        int before = data.getDigestion();
        int max = data.getEffectiveMaxDigestion();
        if (before >= max || !player.getData(ModAttachments.ASSASSIN_STATE).recordAct(key, player.level().getGameTime())) {
            return false;
        }
        data.addDigestion(amount);
        player.setData(ModAttachments.PLAYER_DATA.get(), data);
        PacketDistributor.sendToPlayer(player, new SyncDigestionPacket(data.getDigestion(), max));
        Seq9Assassin.message(player, message, data.getDigestion() - before, data.getDigestion(), max);
        return true;
    }
}
