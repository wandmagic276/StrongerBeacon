package com.strongerbeacon.mixin;

import com.strongerbeacon.beacon.RightMode;
import com.strongerbeacon.beacon.StrongerBeaconMenu;
import com.strongerbeacon.beacon.StrongerBeaconRules;
import java.util.Optional;
import net.minecraft.core.Holder;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.BeaconMenu;
import net.minecraft.world.inventory.ContainerData;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Adapts the vanilla BeaconMenu to the extended selection model.
 *
 * <p>The menu still uses exactly three data slots and the vanilla payment
 * slot at index 0. Our server-side ContainerData bridge stores the
 * right-column mode in slot 2; these Mixins translate both the legacy
 * ServerboundSetBeaconPacket path and the accessors accordingly.</p>
 */
@Mixin(BeaconMenu.class)
public abstract class BeaconMenuMixin implements StrongerBeaconMenu {
    @Shadow
    private ContainerData beaconData;

    @Unique
    @Nullable
    private RightMode strongerbeacon$requestedMode;

    @Unique
    @Nullable
    private RightMode strongerbeacon$activeMode;

    @Override
    public int strongerbeacon$getRightMode() {
        return this.beaconData.get(2);
    }

    @Override
    public boolean strongerbeacon$setEffects(Optional<Holder<MobEffect>> primary, RightMode mode) {
        // Index 0 is the payment Slot in both the server and client menus. It
        // cannot be referenced by its private nested type from this package.
        AbstractContainerMenu self = (AbstractContainerMenu) (Object) this;
        if (!self.slots.get(0).hasItem()) {
            return false;
        }

        Holder<MobEffect> primaryEffect = primary.orElse(null);
        RightMode normalizedMode = StrongerBeaconRules.normalizeMode(primaryEffect, mode);
        // Route the commit through vanilla's updateEffects. This keeps the
        // original payment-slot removal call site alive for other mods (for
        // example AnvilCraft's cursed-gold beacon conversion) while our
        // redirects below keep the extended right-column mode in data slot 2.
        this.strongerbeacon$requestedMode = normalizedMode;
        try {
            Holder<MobEffect> secondary =
                    StrongerBeaconRules.secondaryPowerFor(primaryEffect, normalizedMode);
            return ((BeaconMenu) (Object) this).updateEffects(
                    primary, Optional.ofNullable(secondary));
        } finally {
            this.strongerbeacon$requestedMode = null;
        }
    }

    /**
     * Captures the semantic right-column mode for the duration of the vanilla
     * method. Our own confirmation path supplies it explicitly (including the
     * level-III mode, which vanilla cannot encode); direct callers of
     * BeaconMenu.updateEffects use its legacy secondary-effect convention.
     */
    @Inject(method = "updateEffects", at = @At("HEAD"))
    private void strongerbeacon$beginUpdateEffects(
            Optional<Holder<MobEffect>> primary,
            Optional<Holder<MobEffect>> secondary,
            CallbackInfoReturnable<Boolean> cir) {
        this.strongerbeacon$activeMode = this.strongerbeacon$requestedMode != null
                ? this.strongerbeacon$requestedMode
                : strongerbeacon$legacyMode(primary.orElse(null), secondary.orElse(null));
    }

    /**
     * The vanilla method validates against base levels (1..4). Our data bridge
     * stores total quarter-levels in slot 0 and the extended selection rules
     * must validate against that value, so replace only that predicate while
     * leaving every surrounding vanilla step intact.
     */
    @Redirect(
            method = "updateEffects",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/level/block/entity/BeaconBlockEntity;validateEffects(Lnet/minecraft/core/Holder;Lnet/minecraft/core/Holder;I)Z"))
    private boolean strongerbeacon$validateEffects(
            @Nullable Holder<MobEffect> primary,
            @Nullable Holder<MobEffect> secondary,
            int totalQuarterLevels) {
        RightMode mode = this.strongerbeacon$activeMode;
        return mode != null
                && StrongerBeaconRules.isValidSelection(primary, mode, totalQuarterLevels);
    }

    /**
     * Vanilla writes an encoded secondary effect to slot 2. In our three-value
     * bridge slot 2 is the right-column mode id, so translate only the value
     * passed to the second ContainerData.set call.
     */
    @ModifyArg(
            method = "updateEffects",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/inventory/ContainerData;set(II)V",
                    ordinal = 1),
            index = 1)
    private int strongerbeacon$writeRightMode(int encodedSecondary) {
        RightMode mode = this.strongerbeacon$activeMode;
        return mode == null ? encodedSecondary : mode.id();
    }

    @Inject(method = "updateEffects", at = @At("RETURN"))
    private void strongerbeacon$endUpdateEffects(
            Optional<Holder<MobEffect>> primary,
            Optional<Holder<MobEffect>> secondary,
            CallbackInfoReturnable<Boolean> cir) {
        this.strongerbeacon$activeMode = null;
    }

    /**
     * Returns a holder-based secondary effect for callers of the untouched
     * vanilla API, even though slot 2 now stores a mode id.
     */
    @Inject(method = "getSecondaryEffect", at = @At("HEAD"), cancellable = true)
    private void strongerbeacon$getSecondaryEffect(CallbackInfoReturnable<@Nullable Holder<MobEffect>> cir) {
        BeaconMenu self = (BeaconMenu) (Object) this;
        RightMode mode = RightMode.byId(this.beaconData.get(2));
        cir.setReturnValue(StrongerBeaconRules.secondaryPowerFor(self.getPrimaryEffect(), mode));
    }

    private static boolean sameEffect(Holder<MobEffect> first, Holder<MobEffect> second) {
        return first.equals(second) || first.value() == second.value();
    }

    @Unique
    @Nullable
    private static RightMode strongerbeacon$legacyMode(
            @Nullable Holder<MobEffect> primary, @Nullable Holder<MobEffect> secondary) {
        if (secondary == null) {
            return RightMode.NONE;
        }
        if (primary != null && sameEffect(primary, secondary)) {
            return RightMode.AMPLIFIER_II;
        }
        if (sameEffect(MobEffects.REGENERATION, secondary)) {
            return RightMode.REGENERATION;
        }
        if (sameEffect(MobEffects.SATURATION, secondary)) {
            return RightMode.SATURATION;
        }
        return null;
    }
}
