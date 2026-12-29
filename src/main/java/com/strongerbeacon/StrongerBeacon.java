package com.strongerbeacon;

import com.strongerbeacon.flight.FlightManager;
import com.strongerbeacon.network.StrongerBeaconNetwork;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLEnvironment;

/**
 * Entry point for StrongerBeacon.
 *
 * <p>The mod extends vanilla beacons through a small set of Mixins and
 * NeoForge events. It never replaces the beacon block, block entity type or
 * menu type, so existing worlds and beacons remain valid.</p>
 */
@Mod(StrongerBeacon.MOD_ID)
public final class StrongerBeacon {
    public static final String MOD_ID = "strongerbeacon";

    public StrongerBeacon(IEventBus modBus, ModContainer container) {
        StrongerBeaconEffects.REGISTRY.register(modBus);
        StrongerBeaconNetwork.register(modBus);
        FlightManager.register();
        if (FMLEnvironment.getDist().isClient()) {
            com.strongerbeacon.client.StrongerBeaconClient.register();
        }
    }
}
