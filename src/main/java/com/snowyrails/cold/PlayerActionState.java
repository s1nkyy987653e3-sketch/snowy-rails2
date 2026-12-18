package com.snowyrails.cold;

import com.snowyrails.entity.YetiFreeze;
import com.snowyrails.registry.ModEffects;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

/** Shared incapacitation rule for custom server actions, which bypass vanilla item-use events. */
public final class PlayerActionState {
    private PlayerActionState() {}
    public static boolean isIncapacitated(Player player) {
        return player.getCapability(PlayerColdProvider.PLAYER_COLD).map(PlayerColdData::isKnockedDown).orElse(false)
                || player.hasEffect(ModEffects.YETI_FREEZE.get())
                || (player instanceof ServerPlayer serverPlayer && YetiFreeze.isFrozen(serverPlayer));
    }
}
