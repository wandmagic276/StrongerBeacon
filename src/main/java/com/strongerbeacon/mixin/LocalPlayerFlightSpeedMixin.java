package com.strongerbeacon.mixin;

import com.strongerbeacon.flight.FlightManager;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Scales the local player's vertical flight input (jump to rise, shift to
 * descend). Vanilla handles those keys directly in LocalPlayer.aiStep rather
 * than through Player#getFlyingSpeed, so this is a client-only Mixin.
 */
@Mixin(LocalPlayer.class)
public abstract class LocalPlayerFlightSpeedMixin {
    @Redirect(
            method = "aiStep",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/player/LocalPlayer;addDeltaMovement(DDD)V"))
    private void strongerbeacon$boostVerticalFlightSpeed(
            LocalPlayer self, double x, double y, double z) {
        if (self.getAbilities().flying && y != 0.0) {
            y *= FlightManager.flightSpeedMultiplier(self);
        }
        self.addDeltaMovement(x, y, z);
    }
}
