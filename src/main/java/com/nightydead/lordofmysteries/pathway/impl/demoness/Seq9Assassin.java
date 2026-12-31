package com.nightydead.lordofmysteries.pathway.impl.demoness;

import com.nightydead.lordofmysteries.LordofMysteries;
import com.nightydead.lordofmysteries.data.ModAttachments;
import com.nightydead.lordofmysteries.data.MysticalCost;
import com.nightydead.lordofmysteries.pathway.abstracts.ISequence;
import com.nightydead.lordofmysteries.skills.ModSkills;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingEvent;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.entity.player.CriticalHitEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

@EventBusSubscriber(modid = LordofMysteries.MODID)
public class Seq9Assassin implements ISequence {
    private static final AttributeModifier SPEED = new AttributeModifier(
            ResourceLocation.fromNamespaceAndPath(LordofMysteries.MODID, "assassin_speed"),
            0.08, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);

    @Override
    public int getSequenceNumber() { return 9; }

    @Override
    public String getTranslationKey() { return "sequence.lordofmysteries.demoness.9"; }

    private static float power(Player player) {
        if (!player.isAlive() || player.isSpectator()) return 0;
        return player.getData(ModAttachments.PLAYER_DATA).getAbilities().power("demoness", 9);
    }

    private static void grantSpeed(Player player, float power) {
        var speed = player.getAttribute(Attributes.MOVEMENT_SPEED);
        double amount = SPEED.amount() * power;
        var current = speed.getModifier(SPEED.id());
        if (current == null || current.amount() != amount) {
            speed.addOrUpdateTransientModifier(new AttributeModifier(SPEED.id(), amount, SPEED.operation()));
        }
    }

    @Override
    public void onAbsorbed(Player player) {
        var data = player.getData(ModAttachments.PLAYER_DATA);
        data.setMaxSpirituality(100);
        data.setSpirituality(100);
        if (!player.isSpectator()) grantSpeed(player, 1);
    }

    @Override
    public void onRemoved(Player player) {
        removePassives(player);
        var data = player.getData(ModAttachments.PLAYER_DATA);
        data.setMaxSpirituality(20);
        data.setSpirituality(Math.min(data.getSpirituality(), 20));
    }

    @Override
    public void removePassives(Player player) {
        clear(player);
    }

    public static void clear(Player player) {
        player.getAttribute(Attributes.MOVEMENT_SPEED).removeModifier(SPEED.id());
        if (player instanceof ServerPlayer server && player.hasData(ModAttachments.ASSASSIN_STATE)) {
            player.getData(ModAttachments.ASSASSIN_STATE).clear(server);
        }
    }

    @SubscribeEvent
    public static void onDimensionChange(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity().hasData(ModAttachments.ASSASSIN_STATE)) clear(event.getEntity());
    }

    @Override
    public void tick(Player player) {
        if (!(player instanceof ServerPlayer server)) return;
        float power = power(server);
        if (power <= 0) {
            clear(player);
            return;
        }
        grantSpeed(player, power);
        server.getData(ModAttachments.ASSASSIN_STATE).tick(server, power);
    }

    static void message(ServerPlayer player, String key, Object... args) {
        player.displayClientMessage(Component.translatable("message.lordofmysteries.assassin." + key, args), true);
    }

    public static void cast(ServerPlayer player, String skillId) {
        boolean lightness = ModSkills.ID_LIGHTNESS.equals(skillId);
        if (!lightness && !ModSkills.ID_MIGHTY_BLOW.equals(skillId)) return;
        float power = power(player);
        if (power <= 0) {
            message(player, "not_assassin");
            return;
        }
        var state = player.getData(ModAttachments.ASSASSIN_STATE);
        long now = player.level().getGameTime();
        if (lightness) {
            if (!AssassinState.airborne(player) || player.fallDistance <= 0 || player.getKnownMovement().y >= 0) {
                message(player, "fall_only");
                return;
            }
            if (state.usedThisFall()) {
                message(player, "once_per_fall");
                return;
            }
        }
        int cooldown = state.cooldown(now, lightness);
        if (cooldown > 0) {
            message(player, "cooldown", (cooldown + 19) / 20);
            return;
        }
        var data = player.getData(ModAttachments.PLAYER_DATA);
        MysticalCost cost = MysticalCost.skill(player, data, lightness ? 8 : 15);
        if (data.getSpirituality() < cost.spirituality()) {
            message(player, "no_spirituality", cost.spirituality());
            return;
        }
        if (lightness) state.startLightness(player, now, power);
        else state.primeBlow(now);
        cost.applyAndSync(player, data);
        state.sync(player);
    }

    @SubscribeEvent
    public static void onFall(LivingFallEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && power(player) > 0) {
            var state = player.getData(ModAttachments.ASSASSIN_STATE);
            event.setDistance(state.limitFallDistance(event.getDistance()));
        }
    }

    /** 只缩短初次发现距离，不改写已锁定的目标或特殊感知。 */
    @SubscribeEvent
    public static void onVisibility(LivingEvent.LivingVisibilityEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && event.getLookingEntity() instanceof Mob mob
                && mob instanceof Enemy && mob.getTarget() != player && mob.distanceToSqr(player) > 9
                && player.hasData(ModAttachments.ASSASSIN_STATE) && player.getData(ModAttachments.ASSASSIN_STATE).hidden()
                && AssassinState.canHide(player)) {
            float power = power(player);
            if (power > 0) event.modifyVisibility(1 - 0.40 * power);
        }
    }

    @SubscribeEvent
    public static void onAttack(AttackEntityEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && player.hasData(ModAttachments.ASSASSIN_STATE)) {
            player.getData(ModAttachments.ASSASSIN_STATE).beginAttack(player);
        }
    }

    @SubscribeEvent
    public static void onShoot(EntityJoinLevelEvent event) {
        if (!event.getLevel().isClientSide() && !event.loadedFromDisk()
                && event.getEntity() instanceof Projectile projectile
                && projectile.getOwner() instanceof ServerPlayer player && player.hasData(ModAttachments.ASSASSIN_STATE)) {
            player.getData(ModAttachments.ASSASSIN_STATE).reveal(player);
        }
    }

    /** 水平夹角在目标背后左右各 60°，俯仰不影响判定。 */
    private static boolean isBackstab(ServerPlayer player, LivingEntity target) {
        Vec3 towardPlayer = player.position().subtract(target.position()).multiply(1, 0, 1);
        Vec3 facing = Vec3.directionFromRotation(0, target.getYHeadRot());
        return (!(target instanceof Mob mob) || mob.getTarget() != player)
                && facing.dot(towardPlayer.normalize()) <= -0.5;
    }

    @SubscribeEvent
    public static void onCriticalHit(CriticalHitEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !(event.getTarget() instanceof LivingEntity target)
                || target instanceof ArmorStand || !target.isAlive() || target == player
                || player.isAutoSpinAttack() || player.getAttackStrengthScale(0.5F) < 1) return;
        float power = power(player);
        if (power <= 0) return;
        var state = player.getData(ModAttachments.ASSASSIN_STATE);
        if (!state.armed(player.level().getGameTime())) return;
        boolean backstab = isBackstab(player, target);
        if (!state.markStrike(target, backstab)) return;
        // 使用原版主目标暴击通道，跳劈倍率不叠乘，横扫和附魔附加伤害不放大。
        event.setCriticalHit(true);
        event.setDamageMultiplier(1 + (backstab ? 0.5F : 0.25F) * power);
        event.setDisableSweep(true);
    }

    // 在吸收、盾牌和减伤之前消费。即使命中只打掉黄心，也不能再用同一次蓄势。
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        if (event.getAmount() > 0 && event.getSource().getDirectEntity() instanceof ServerPlayer player
                && player.hasData(ModAttachments.ASSASSIN_STATE)) {
            player.getData(ModAttachments.ASSASSIN_STATE).spendStrike(player, event.getEntity());
        }
    }

    @SubscribeEvent
    public static void onDamage(LivingDamageEvent.Post event) {
        boolean dealtDamage = event.getNewDamage() > 0;
        if (dealtDamage && event.getEntity() instanceof ServerPlayer victim && victim.hasData(ModAttachments.ASSASSIN_STATE)) {
            victim.getData(ModAttachments.ASSASSIN_STATE).reveal(victim);
        }
        if (event.getSource().getDirectEntity() instanceof ServerPlayer player
                && player.hasData(ModAttachments.ASSASSIN_STATE)) {
            player.getData(ModAttachments.ASSASSIN_STATE).finishStrike(player, event.getEntity(), dealtDamage);
        }
    }
}
