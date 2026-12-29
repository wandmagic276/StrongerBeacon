package com.strongerbeacon.network;

import com.strongerbeacon.StrongerBeacon;
import com.strongerbeacon.beacon.RightMode;
import com.strongerbeacon.beacon.StrongerBeaconMenu;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.BeaconMenu;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Registers the StrongerBeacon confirmation payload. Confirmation remains a
 * single atomic action: the beacon only changes and consumes payment after the
 * server has validated both column selections against the current level.
 */
public final class StrongerBeaconNetwork {
    private static final Logger LOGGER = LoggerFactory.getLogger(StrongerBeacon.MOD_ID);
    private static final String PROTOCOL_VERSION = "1";

    private StrongerBeaconNetwork() {
    }

    public static void register(IEventBus modBus) {
        modBus.addListener(StrongerBeaconNetwork::onRegisterPayloadHandlers);
    }

    private static void onRegisterPayloadHandlers(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar(PROTOCOL_VERSION);
        registrar.playToServer(
                SetBeaconEffectsPayload.TYPE,
                SetBeaconEffectsPayload.STREAM_CODEC,
                StrongerBeaconNetwork::handleSetBeaconEffects);
    }

    private static void handleSetBeaconEffects(
            SetBeaconEffectsPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)
                    || !(player.containerMenu instanceof BeaconMenu menu)
                    || !menu.stillValid(player)) {
                return;
            }

            StrongerBeaconMenu strongerMenu = (StrongerBeaconMenu) menu;
            RightMode mode = RightMode.byId(payload.rightMode());
            if (!strongerMenu.strongerbeacon$setEffects(payload.primary(), mode)) {
                LOGGER.warn(
                        "Ignored invalid StrongerBeacon selection from {} (mode={}, primary={})",
                        player.getName().getString(), mode, payload.primary());
                // Do not disconnect for a stale or forged selection. Re-sync the
                // authoritative values instead; the payment slot is untouched.
                menu.broadcastChanges();
            }
        });
    }
}
