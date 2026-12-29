package com.strongerbeacon.mixin;

import com.strongerbeacon.flight.FlightManager;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Scales horizontal creative-flight speed while an amplified Flight effect is
 * active. Vanilla's travel code reads this method's return value.
 */
@Mixin(Player.class)
public abstract class PlayerFlightSpeedMixin {
    @Inject(method = "getFlyingSpeed", at = @At("RETURN"), cancellable = true)
    private void strongerbeacon$boostHorizontalFlightSpeed(CallbackInfoReturnable<Float> cir) {
        Player self = (Player) (Object) this;
        if (!self.getAbilities().flying || self.isPassenger()) {
            return;
        }
        float multiplier = FlightManager.flightSpeedMultiplier(self);
        if (multiplier > 1.0F) {
            cir.setReturnValue(cir.getReturnValueF() * multiplier);
        }
    }
}
