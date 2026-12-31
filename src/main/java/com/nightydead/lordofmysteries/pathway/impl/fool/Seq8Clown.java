package com.nightydead.lordofmysteries.pathway.impl.fool;

import com.nightydead.lordofmysteries.LordofMysteries;
import com.nightydead.lordofmysteries.data.ModAttachments;
import com.nightydead.lordofmysteries.pathway.abstracts.ISequence;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.EnderManAngerEvent;

import java.util.List;

import static net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL;
import static net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_VALUE;

/** 愚者途径序列 8。沿用旧存档的三个属性 ID，自动为已有小丑补齐身体控制能力。 */
@EventBusSubscriber(modid = LordofMysteries.MODID)
public class Seq8Clown implements ISequence {
    private record Bonus(Holder<Attribute> attribute, AttributeModifier modifier) {
        Bonus(Holder<Attribute> attribute, String name, double value, AttributeModifier.Operation operation) {
            this(attribute, new AttributeModifier(ResourceLocation.fromNamespaceAndPath(
                    LordofMysteries.MODID, "clown_" + name), value, operation));
        }
    }

    private static final List<Bonus> BONUSES = List.of(
            new Bonus(Attributes.MAX_HEALTH, "health", 2, ADD_VALUE),
            new Bonus(Attributes.MOVEMENT_SPEED, "speed", 0.10, ADD_MULTIPLIED_TOTAL),
            new Bonus(Attributes.ATTACK_DAMAGE, "attack", 1, ADD_VALUE),
            new Bonus(Attributes.SNEAKING_SPEED, "balance", 0.40, ADD_VALUE),
            new Bonus(Attributes.KNOCKBACK_RESISTANCE, "stability", 0.30, ADD_VALUE),
            new Bonus(Attributes.SAFE_FALL_DISTANCE, "landing", 3, ADD_VALUE),
            new Bonus(Attributes.FALL_DAMAGE_MULTIPLIER, "tumble", -0.40, ADD_MULTIPLIED_TOTAL)
    );

    @Override
    public int getSequenceNumber() { return 8; }

    @Override
    public String getTranslationKey() { return "sequence.lordofmysteries.fool.8"; }

    @Override
    public void onAbsorbed(Player player) {
        applyBonuses(player);
        var data = player.getData(ModAttachments.PLAYER_DATA.get());
        data.setMaxSpirituality(200);
        data.setSpirituality(200);
    }

    private static void applyBonuses(Player player) {
        float power = player.getData(ModAttachments.PLAYER_DATA).getAbilities().power("fool", 8);
        if (power <= 0) return;
        for (var bonus : BONUSES) {
            var attribute = player.getAttribute(bonus.attribute());
            if (attribute == null) continue;
            var base = bonus.modifier();
            var modifier = power == 1 ? base : new AttributeModifier(base.id(), base.amount() * power, base.operation());
            if (!modifier.equals(attribute.getModifier(base.id()))) attribute.addOrReplacePermanentModifier(modifier);
        }
        if (player.getHealth() > player.getMaxHealth()) player.setHealth(player.getMaxHealth());
    }

    @Override
    public void onRemoved(Player player) {
        removePassives(player);
        var data = player.getData(ModAttachments.PLAYER_DATA.get());
        data.setMaxSpirituality(100);
        data.setSpirituality(Math.min(100, data.getSpirituality()));
    }

    @Override
    public void removePassives(Player player) {
        for (var bonus : BONUSES) {
            var attribute = player.getAttribute(bonus.attribute());
            if (attribute != null) attribute.removeModifier(bonus.modifier().id());
        }
        if (player.getHealth() > player.getMaxHealth()) player.setHealth(player.getMaxHealth());
    }

    @Override
    public void tick(Player player) {
        if (player.tickCount % 20 == 0) applyBonuses(player);
    }

    /** 潜行时控制视线与表情。只阻止对视激怒，主动攻击仍会招致反击。 */
    @SubscribeEvent
    public static void onEndermanGaze(EnderManAngerEvent event) {
        Player player = event.getPlayer();
        if (!player.isShiftKeyDown() || player.isSpectator() || player.level().isClientSide()) return;
        var data = player.getData(ModAttachments.PLAYER_DATA.get());
        if (data.getAbilities().has("fool", 8)) {
            event.setCanceled(true);
        }
    }
}
