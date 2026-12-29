package com.strongerbeacon.effect;

import com.strongerbeacon.flight.FlightManager;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;

/**
 * Flight is a normal registered mob effect so beacons, commands, milk buckets,
 * effect synchronization and the HUD all understand it. Actual movement
 * permissions are managed by {@link FlightManager}.
 */
public final class FlightMobEffect extends MobEffect {
    public FlightMobEffect() {
        super(MobEffectCategory.BENEFICIAL, FlightManager.EFFECT_COLOR);
    }
}
