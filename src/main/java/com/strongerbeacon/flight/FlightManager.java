package com.strongerbeacon.flight;

import com.strongerbeacon.StrongerBeaconEffects;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.player.Abilities;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * Implements the custom Flight effect:
 *
 * <ul>
 *   <li>Survival/adventure players may double-jump to toggle creative-style
 *       flight, exactly like a creative player.</li>
 *   <li>Getting the effect grants the ability; losing it (expiry, milk, death,
 *       etc.) revokes the granted ability and stops flight.</li>
 *   <li>Creative and spectator players keep their own abilities.</li>
 *   <li>Flight II and III multiply both horizontal and vertical creative-flight
 *       speed by 1.5 and 2.0 respectively; levels above III are capped at 2.0.</li>
 * </ul>
 */
public final class FlightManager {
    public static final int EFFECT_COLOR = 0x8FE7FF;

    /** Players whose mayfly flag was granted by this mod in the current session. */
    private static final Set<UUID> GRANTED_FLIGHT = ConcurrentHashMap.newKeySet();

    private FlightManager() {
    }

    public static void register() {
        NeoForge.EVENT_BUS.addListener(FlightManager::onPlayerTick);
        NeoForge.EVENT_BUS.addListener(FlightManager::onLivingFall);
        NeoForge.EVENT_BUS.addListener(FlightManager::onPlayerLoggedOut);
    }

    private static void onPlayerTick(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            tick(player);
        }
    }

    @SuppressWarnings("deprecation")
    private static void tick(ServerPlayer player) {
        boolean active = player.hasEffect(StrongerBeaconEffects.flight());
        boolean nativeFlight = player.isCreative() || player.isSpectator();
        UUID id = player.getUUID();
        Abilities abilities = player.getAbilities();

        if (active && !nativeFlight) {
            // Re-grant every tick if needed. This also covers gamemode changes,
            // respawns and logging back in with an unexpired effect.
            if (!abilities.mayfly) {
                abilities.mayfly = true;
                GRANTED_FLIGHT.add(id);
                player.onUpdateAbilities();
            }
            return;
        }

        // active && nativeFlight: drop our bookkeeping without touching the
        // creative/spectator abilities. inactive: revoke only what we granted.
        if (GRANTED_FLIGHT.remove(id) && !nativeFlight) {
            abilities.flying = false;
            abilities.mayfly = false;
            player.onUpdateAbilities();
        }
    }

    private static void onLivingFall(LivingFallEvent event) {
        if (event.getEntity() instanceof Player player
                && player.hasEffect(StrongerBeaconEffects.flight())) {
            event.setCanceled(true);
        }
    }

    private static void onPlayerLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        GRANTED_FLIGHT.remove(event.getEntity().getUUID());
    }

    /**
     * Multiplier for creative-flight horizontal and vertical speed. Amplifier 0
     * is creative flight's normal speed; amplifiers 1 and 2 add 50% and 100%.
     * Anything above amplifier 2 is clamped to the level-III multiplier.
     */
    public static float flightSpeedMultiplier(Player player) {
        MobEffectInstance instance = player.getEffect(StrongerBeaconEffects.flight());
        if (instance == null) {
            return 1.0F;
        }
        int amplifier = Math.min(instance.getAmplifier(), 2);
        return amplifier <= 0 ? 1.0F : 1.0F + 0.5F * amplifier;
    }
}
