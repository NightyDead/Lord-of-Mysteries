package com.nightydead.lordofmysteries.pathway.impl.demoness;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.nightydead.lordofmysteries.LordofMysteries;
import com.nightydead.lordofmysteries.network.SyncAssassinPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.HashMap;
import java.util.Map;

import static net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL;

/** 每个玩家独立持有。用世界游戏刻保存冷却，离线期间仍可自然恢复。 */
public final class AssassinState {
    public static final Codec<AssassinState> CODEC = RecordCodecBuilder.create(builder -> builder.group(
            Codec.LONG.fieldOf("lightness_ready").forGetter((AssassinState s) -> s.lightnessReady),
            Codec.LONG.fieldOf("blow_ready").forGetter((AssassinState s) -> s.blowReady),
            Codec.unboundedMap(Codec.STRING, Codec.LONG).optionalFieldOf("acting_until", Map.of())
                    .forGetter((AssassinState s) -> s.actingUntil)
    ).apply(builder, AssassinState::new));

    private static final AttributeModifier LIGHTNESS = new AttributeModifier(
            ResourceLocation.fromNamespaceAndPath(LordofMysteries.MODID, "assassin_lightness"),
            -0.95, ADD_MULTIPLIED_TOTAL);
    private static final int HIDE_TICKS = 20;

    private final Map<String, Long> actingUntil = new HashMap<>();
    private long lightnessReady;
    private long blowReady;
    private long lightnessEnd;
    private long blowEnd;
    private boolean usedThisFall;
    private float priorFall;
    private int shadowTicks;
    private int alertedId = -1;
    private SyncAssassinPacket lastSent;
    // 只在单次近战中有效。伤害进入结算时消耗蓄势，实际扣血后才结算扮演。
    private LivingEntity strikeTarget;
    private boolean backstab;

    public AssassinState() {}

    private AssassinState(long lightnessReady, long blowReady, Map<String, Long> actingUntil) {
        this.actingUntil.putAll(actingUntil);
        this.lightnessReady = lightnessReady;
        this.blowReady = blowReady;
    }

    // 有效的全力一击至少间隔 12 秒。只保留近期目标，避免在存档中积累历史实体。
    boolean recordAct(String key, long now) {
        actingUntil.values().removeIf(until -> until <= now);
        if (actingUntil.containsKey(key) || actingUntil.size() >= 64) return false;
        actingUntil.put(key, now + 2400);
        return true;
    }

    static boolean canHide(ServerPlayer player) {
        return player.isShiftKeyDown() && player.onGround() && !player.isSprinting() && !player.isPassenger()
                && !player.isInLiquid() && player.level().getMaxLocalRawBrightness(player.blockPosition()) <= 7;
    }

    boolean hidden() {
        return shadowTicks >= HIDE_TICKS;
    }

    void reveal(ServerPlayer player) {
        boolean wasHidden = hidden();
        shadowTicks = 0;
        if (wasHidden) sync(player);
    }

    static boolean airborne(ServerPlayer player) {
        return !player.onGround() && !player.isInLiquid() && !player.onClimbable() && !player.isPassenger()
                && !player.getAbilities().flying && !player.isFallFlying();
    }

    boolean usedThisFall() {
        return usedThisFall;
    }

    int cooldown(long now, boolean lightness) {
        return remaining(lightness ? lightnessReady : blowReady, now);
    }

    private static int remaining(long end, long now) {
        return Math.clamp(end - now, 0, Integer.MAX_VALUE);
    }

    void startLightness(ServerPlayer player, long now, float power) {
        lightnessEnd = now + 20;
        lightnessReady = now + 160;
        usedThisFall = true;
        priorFall = player.fallDistance;
        // 重力属性自动同步两端。原版缓降药水会清空施放前的坠距，因此不施加药水。
        player.getAttribute(Attributes.GRAVITY).addTransientModifier(
                new AttributeModifier(LIGHTNESS.id(), LIGHTNESS.amount() * power, LIGHTNESS.operation()));
        Vec3 motion = player.getKnownMovement();
        player.setDeltaMovement(motion.x, Math.max(-0.14, motion.y), motion.z);
        player.hurtMarked = true;
    }

    private void stopLightness(ServerPlayer player) {
        player.getAttribute(Attributes.GRAVITY).removeModifier(LIGHTNESS.id());
        lightnessEnd = 0;
    }

    float limitFallDistance(float distance) {
        return lightnessEnd == 0 ? distance : Math.min(distance, priorFall);
    }

    void primeBlow(long now) {
        blowEnd = now + 80;
        blowReady = now + 240;
    }

    boolean armed(long now) {
        return blowEnd > now;
    }

    void beginAttack(ServerPlayer player) {
        // 上一次攻击可能被无敌、友伤规则或其他模组拒绝，没有进入伤害事件。
        strikeTarget = null;
        reveal(player);
    }

    boolean markStrike(LivingEntity target, boolean backstab) {
        if (strikeTarget != null) return false;
        this.strikeTarget = target;
        this.backstab = backstab;
        return true;
    }

    void spendStrike(ServerPlayer player, LivingEntity target) {
        if (strikeTarget != target || blowEnd == 0) return;
        blowEnd = 0;
        sync(player);
    }

    void finishStrike(ServerPlayer player, LivingEntity target, boolean dealtDamage) {
        if (strikeTarget != target) return;
        strikeTarget = null;
        if (!dealtDamage) return;
        if (!backstab || !AssassinActing.backstab(player, target)) {
            Seq9Assassin.message(player, backstab ? "backstab" : "strike");
        }
    }

    void tick(ServerPlayer player, float power) {
        long now = player.level().getGameTime();
        strikeTarget = null;
        boolean wasHidden = hidden();
        shadowTicks = canHide(player) ? Math.min(shadowTicks + 1, HIDE_TICKS) : 0;
        boolean changed = wasHidden != hidden();
        if (player.onGround()) usedThisFall = false;
        if (lightnessEnd != 0) {
            player.fallDistance = limitFallDistance(player.fallDistance);
            if (!airborne(player) || now >= lightnessEnd || player.getKnownMovement().y > 0) {
                stopLightness(player);
                changed = true;
            }
        }
        if (now % 5 == 0) {
            Mob mob = DemonessPathway.getFocusedMob(player, power);
            alertedId = mob instanceof Enemy && mob.getTarget() == player ? mob.getId() : -1;
        }
        if (changed || lastSent == null || now % 5 == 0 || now == blowEnd || now == lightnessReady || now == blowReady) {
            sync(player);
        }
    }

    void sync(ServerPlayer player) {
        long now = player.level().getGameTime();
        var update = new SyncAssassinPacket(hidden(), alertedId, remaining(lightnessEnd, now),
                remaining(blowEnd, now), cooldown(now, true), cooldown(now, false));
        if (update.equals(lastSent)) return;
        PacketDistributor.sendToPlayer(player, update);
        lastSent = update;
    }

    void clear(ServerPlayer player) {
        if (lightnessEnd != 0) stopLightness(player);
        shadowTicks = 0;
        alertedId = -1;
        usedThisFall = false;
        blowEnd = 0;
        strikeTarget = null;
        if (lastSent != null) PacketDistributor.sendToPlayer(player, SyncAssassinPacket.EMPTY);
        lastSent = null;
    }
}
