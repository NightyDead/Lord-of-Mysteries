package com.nightydead.lordofmysteries;

import com.mojang.authlib.GameProfile;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.GameType;
import net.neoforged.neoforge.common.util.FakePlayer;

import java.util.UUID;

import static net.minecraft.world.InteractionHand.MAIN_HAND;

final class SurvivalPlayer extends FakePlayer {
    SurvivalPlayer(GameTestHelper test) {
        super(test.getLevel(), new GameProfile(UUID.randomUUID(), "Explorer"));
        gameMode.changeGameModeForPlayer(GameType.SURVIVAL);
        setPos(test.absolutePos(new BlockPos(1, 1, 1)).getBottomCenter());
    }

    void consumeHeld() {
        getMainHandItem().use(level(), this, MAIN_HAND);
        if (isUsingItem()) completeUsingItem();
    }
}
