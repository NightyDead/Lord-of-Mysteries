package com.nightydead.lordofmysteries.pathway.impl.demoness;

import com.nightydead.lordofmysteries.LordofMysteries;
import com.nightydead.lordofmysteries.pathway.abstracts.AbstractPathway;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;

import javax.annotation.Nullable;

public class DemonessPathway extends AbstractPathway {
    public DemonessPathway() {
        super(ResourceLocation.fromNamespaceAndPath(LordofMysteries.MODID, "demoness"));
    }

    @Override
    protected void registerSequences() {
        addSequence(new Seq9Assassin());
    }

    public static boolean isAssassin(String pathway, int sequence) {
        return "demoness".equals(pathway) && sequence >= 0 && sequence <= 9;
    }

    /** 双端使用同一条视线，实体与方块均会遮挡后方目标。 */
    @Nullable
    public static Mob getFocusedMob(Player player) {
        return getFocusedMob(player, 1);
    }

    @Nullable
    public static Mob getFocusedMob(Player player, float power) {
        if (power <= 0) return null;
        var eye = player.getEyePosition();
        var end = player.pick(16 * power, 1, false).getLocation();
        var hit = ProjectileUtil.getEntityHitResult(player, eye, end,
                player.getBoundingBox().expandTowards(end.subtract(eye)).inflate(1),
                e -> e.isPickable() && e.isAlive() && !e.isSpectator(), eye.distanceToSqr(end));
        return hit != null && hit.getEntity() instanceof Mob mob && !mob.isInvisibleTo(player) ? mob : null;
    }
}
