package com.nightydead.lordofmysteries.pathway.impl.fool;

import com.nightydead.lordofmysteries.LordofMysteries;
import com.nightydead.lordofmysteries.data.ModAttachments;
import com.nightydead.lordofmysteries.entity.PaperKnifeEntity;
import com.nightydead.lordofmysteries.network.SyncDangerPacket;
import com.nightydead.lordofmysteries.network.SyncDangerPacket.Kind;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.AbstractHurtingProjectile;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ProjectileWeaponItem;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/** 每个玩家独立的短时预感和仪式状态。只在服务端使用。 */
@EventBusSubscriber(modid = LordofMysteries.MODID)
public final class SeerSenses {
    private static final int RADIUS = 4;
    private static final int DURATION = 20 * 30;
    private record Wall(ResourceKey<Level> dimension, Vec3 center, double radius, int expires) {
        boolean contains(Entity entity) {
            return entity.level().dimension() == dimension && center.distanceToSqr(entity.position()) <= radius * radius;
        }
    }
    private Wall wall;
    private int lastWarning;
    private Kind lastKind;

    public boolean hasWall(ServerPlayer player) {
        return wall != null && player.tickCount < wall.expires && wall.contains(player);
    }

    public void createWall(ServerPlayer player, float power) {
        wall = new Wall(player.level().dimension(), player.position(), RADIUS * power, player.tickCount + DURATION);
        showBoundary(player);
    }

    private void showBoundary(ServerPlayer player) {
        for (int i = 0; i < 24; i++) {
            double angle = Math.PI * i / 12;
            player.serverLevel().sendParticles(ParticleTypes.END_ROD,
                    wall.center.x + wall.radius * Math.cos(angle), wall.center.y + 0.15,
                    wall.center.z + wall.radius * Math.sin(angle),
                    1, 0, 0.08, 0, 0.005);
        }
    }

    /** 只影响通常的视觉索敌，保留既有仇恨、近身察觉和非视觉感知。 */
    @SubscribeEvent
    public static void onVisibility(LivingEvent.LivingVisibilityEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.isSpectator()
                || !(event.getLookingEntity() instanceof Mob mob) || !(mob instanceof Enemy)
                || mob.getTarget() == player || mob.getLastHurtByMob() == player) return;
        var senses = player.getExistingData(ModAttachments.SEER_SENSES).orElse(null);
        if (senses != null && senses.hasWall(player) && !senses.wall.contains(mob)) {
            event.modifyVisibility(0);
        }
    }

    @SubscribeEvent
    public static void onAttack(LivingIncomingDamageEvent event) {
        if (event.getSource().getEntity() instanceof ServerPlayer player && event.getEntity() != player) {
            player.getExistingData(ModAttachments.SEER_SENSES).ifPresent(senses -> senses.endWall(player));
        }
    }

    private void endWall(ServerPlayer player) {
        if (wall == null) return;
        wall = null;
        player.displayClientMessage(Component.translatable("message.lordofmysteries.wall.end"), true);
    }

    public void tick(ServerPlayer player, float seerPower, float clownPower) {
        if (wall != null) {
            if (!hasWall(player)) endWall(player);
            else if (player.tickCount % 20 == 0) showBoundary(player);
        }
        if (player.isCreative() || player.tickCount % 2 != 0) return;

        // 小丑的危险预感取代占卜家的基础预警，不能把两份继承倍率相乘。
        boolean clown = clownPower > 0;
        double power = clown ? clownPower : seerPower;
        double range = (clown ? 16 : 8) * power;
        Entity source = null;
        Kind best = null;
        double nearest = Double.MAX_VALUE;
        // 只检查附近已加载的实体。先按类型和轨迹筛选，最后才检查遮挡。
        for (Entity entity : player.level().getEntities(player, player.getBoundingBox().inflate(range),
                e -> e instanceof Mob || e instanceof PrimedTnt || e instanceof AbstractArrow
                        || e instanceof AbstractHurtingProjectile || e instanceof PaperKnifeEntity)) {
            double distance = entity.distanceToSqr(player);
            if (distance > range * range || !entity.isAlive()) continue;
            Kind kind = threat(player, entity, distance, clown, power);
            if (kind == null || best != null && (kind.ordinal() < best.ordinal()
                    || kind == best && distance >= nearest)) continue;
            best = kind;
            source = entity;
            nearest = distance;
        }
        if (source == null) return;
        Kind warning = clown ? best : Kind.OMEN;
        if (lastKind == warning && player.tickCount - lastWarning < 8) return;
        float bearing = clown ? (float) Math.toDegrees(Math.atan2(player.getX() - source.getX(),
                source.getZ() - player.getZ())) : 0;
        PacketDistributor.sendToPlayer(player, new SyncDangerPacket(warning, bearing));
        lastKind = warning;
        lastWarning = player.tickCount;
    }

    private static Kind threat(ServerPlayer player, Entity entity, double distance, boolean clown, double power) {
        if (entity instanceof Projectile projectile) {
            if (projectile.getOwner() == player || projectile.getOwner() instanceof Player shooter
                    && !shooter.canHarmPlayer(player)) return null;
            Vec3 velocity = projectile.getDeltaMovement();
            if (velocity.lengthSqr() < 0.01) return null;
            Vec3 start = projectile.position();
            var hit = player.getBoundingBox().inflate(0.3).clip(start, start.add(velocity.scale((clown ? 10 : 5) * power)));
            if (hit.isPresent() && player.level().clip(new ClipContext(start, hit.get(),
                    ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, projectile)).getType() == HitResult.Type.MISS) {
                return Kind.PROJECTILE;
            }
            return null;
        }
        if (entity instanceof PrimedTnt tnt) {
            return distance <= 64 && tnt.getFuse() <= (clown ? 40 : 20) * power ? Kind.EXPLOSION : null;
        }
        if (!(entity instanceof Mob mob)) return null;
        if (mob instanceof Creeper creeper) {
            return (creeper.getSwellDir() > 0 || creeper.isIgnited()) && distance <= (clown ? 100 : 36) * power * power
                    ? Kind.EXPLOSION : null;
        }
        if (mob.getTarget() != player) return null;
        if (mob.isUsingItem() && mob.getUseItem().getItem() instanceof ProjectileWeaponItem) {
            return clown && mob.hasLineOfSight(player) ? Kind.AIM : null;
        }
        return distance <= (clown ? 25 : 9) * power * power && mob.hasLineOfSight(player) ? Kind.MELEE : null;
    }
}
