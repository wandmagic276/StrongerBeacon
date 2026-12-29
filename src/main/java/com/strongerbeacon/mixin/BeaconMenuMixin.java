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
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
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

    @Shadow
    private ContainerLevelAccess access;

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
        int totalQuarterLevels = this.beaconData.get(0);
        RightMode normalizedMode = StrongerBeaconRules.normalizeMode(primaryEffect, mode);
        if (!StrongerBeaconRules.isValidSelection(primaryEffect, normalizedMode, totalQuarterLevels)) {
            return false;
        }

        // Setting slot 1 while slot 2 still holds the old mode briefly derives
        // an intermediate secondaryPower, then setting slot 2 settles the final
        // state. Both writes go through the server-side ContainerData bridge.
        this.beaconData.set(1, BeaconMenu.encodeEffect(primaryEffect));
        this.beaconData.set(2, normalizedMode.id());
        self.slots.get(0).remove(1);
        this.access.execute(Level::blockEntityChanged);
        return true;
    }

    /**
     * Keeps the vanilla packet path working: secondary == primary means the
     * Level II amplifier toggle, and Regeneration / Saturation are independent
     * auxiliary effects.
     */
    @Inject(method = "updateEffects", at = @At("HEAD"), cancellable = true)
    private void strongerbeacon$updateEffects(
            Optional<Holder<MobEffect>> primary,
            Optional<Holder<MobEffect>> secondary,
            CallbackInfoReturnable<Boolean> cir) {
        RightMode mode = RightMode.NONE;
        if (secondary.isPresent()) {
            Holder<MobEffect> secondaryEffect = secondary.get();
            if (primary.isPresent() && sameEffect(primary.get(), secondaryEffect)) {
                mode = RightMode.AMPLIFIER_II;
            } else if (sameEffect(MobEffects.REGENERATION, secondaryEffect)) {
                mode = RightMode.REGENERATION;
            } else if (sameEffect(MobEffects.SATURATION, secondaryEffect)) {
                mode = RightMode.SATURATION;
            } else {
                cir.setReturnValue(false);
                return;
            }
        }
        cir.setReturnValue(((StrongerBeaconMenu) this).strongerbeacon$setEffects(primary, mode));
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
}
