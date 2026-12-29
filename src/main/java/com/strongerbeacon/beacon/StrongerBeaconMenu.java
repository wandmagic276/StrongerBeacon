package com.strongerbeacon.beacon;

import java.util.Optional;
import net.minecraft.core.Holder;
import net.minecraft.world.effect.MobEffect;

/**
 * Duck interface implemented by the BeaconMenu Mixin.
 */
public interface StrongerBeaconMenu {
    /** @return the right-column selection mode, stored in beacon data slot 2. */
    int strongerbeacon$getRightMode();

    /**
     * Validates and commits a complete left/right selection using the beacon's
     * payment item, exactly like the vanilla menu's updateEffects method.
     */
    boolean strongerbeacon$setEffects(Optional<Holder<MobEffect>> primary, RightMode mode);
}
