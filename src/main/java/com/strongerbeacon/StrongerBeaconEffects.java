package com.strongerbeacon;

import com.strongerbeacon.effect.FlightMobEffect;
import com.strongerbeacon.effect.TrueStrengthMobEffect;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.effect.MobEffect;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Registry entries added by StrongerBeacon.
 */
public final class StrongerBeaconEffects {
    public static final DeferredRegister<MobEffect> REGISTRY =
            DeferredRegister.create(Registries.MOB_EFFECT, StrongerBeacon.MOD_ID);

    /** The custom, three-level Flight effect unlocked by a 7-level beacon. */
    public static final DeferredHolder<MobEffect, FlightMobEffect> FLIGHT =
            REGISTRY.register("flight", FlightMobEffect::new);

    /** The custom level-8 primary effect; shares the red-tinted Strength icon. */
    public static final DeferredHolder<MobEffect, TrueStrengthMobEffect> TRUE_STRENGTH =
            REGISTRY.register("true_strength", TrueStrengthMobEffect::new);

    public static final ResourceKey<MobEffect> FLIGHT_KEY =
            ResourceKey.create(Registries.MOB_EFFECT, Identifier.fromNamespaceAndPath(StrongerBeacon.MOD_ID, "flight"));

    public static final ResourceKey<MobEffect> TRUE_STRENGTH_KEY =
            ResourceKey.create(
                    Registries.MOB_EFFECT,
                    Identifier.fromNamespaceAndPath(StrongerBeacon.MOD_ID, "true_strength"));

    private static volatile Holder<MobEffect> canonicalFlight;
    private static volatile Holder<MobEffect> canonicalTrueStrength;

    /**
     * Returns the canonical registry holder rather than the DeferredHolder
     * wrapper. Old NBT and menu packets decode effects back to canonical
     * holders, and MobEffectInstance maps are keyed by that exact holder.
     * Using the canonical holder for every lookup avoids missed Flight effects
     * (and therefore missed flight permissions and speed bonuses).
     */
    public static Holder<MobEffect> flight() {
        Holder<MobEffect> holder = canonicalFlight;
        if (holder == null) {
            holder = BuiltInRegistries.MOB_EFFECT.getOrThrow(FLIGHT_KEY);
            canonicalFlight = holder;
        }
        return holder;
    }

    /**
     * Same canonical-holder rule as {@link #flight()}: beacon menus, network
     * packets and saved NBT all round-trip through canonical registry holders.
     */
    public static Holder<MobEffect> trueStrength() {
        Holder<MobEffect> holder = canonicalTrueStrength;
        if (holder == null) {
            holder = BuiltInRegistries.MOB_EFFECT.getOrThrow(TRUE_STRENGTH_KEY);
            canonicalTrueStrength = holder;
        }
        return holder;
    }

    private StrongerBeaconEffects() {
    }
}
