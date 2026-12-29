package com.strongerbeacon.beacon;

import net.minecraft.core.Holder;
import net.minecraft.world.effect.MobEffect;
import org.jspecify.annotations.Nullable;

/**
 * Duck interface implemented by the BeaconBlockEntity Mixin. It exposes the
 * extra per-beacon state without changing the vanilla class hierarchy.
 */
public interface StrongerBeaconBlockEntity {
    int strongerbeacon$getExtraQuarterLevels();

    void strongerbeacon$setExtraQuarterLevels(int extraQuarterLevels);

    int strongerbeacon$getBaseLevels();

    int strongerbeacon$getTotalQuarterLevels();

    RightMode strongerbeacon$getRightMode();

    @Nullable
    Holder<MobEffect> strongerbeacon$getPrimaryPower();

    /** Applies a value received through the beacon menu's primary data slot. */
    void strongerbeacon$applyPrimaryData(int encodedEffect);

    /** Applies a value received through the beacon menu's right-mode data slot. */
    void strongerbeacon$applyRightModeData(int modeId);
}
