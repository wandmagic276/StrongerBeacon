package com.strongerbeacon.beacon;

import net.minecraft.world.inventory.BeaconMenu;
import net.minecraft.world.inventory.ContainerData;

/**
 * Three-value data bridge handed to the server-side BeaconMenu.
 *
 * <p>Slot 0 is the total level in quarter-levels, slot 1 is the primary effect
 * id and slot 2 is the right-column {@link RightMode} id. Slot 2 intentionally
 * differs from vanilla's encoded secondary effect; BeaconMenu's accessors are
 * taught about this layout by its Mixin so both the custom screen and any
 * legacy caller observe consistent results.</p>
 */
public final class StrongerBeaconDataAccess implements ContainerData {
    private final StrongerBeaconBlockEntity beacon;

    public StrongerBeaconDataAccess(StrongerBeaconBlockEntity beacon) {
        this.beacon = beacon;
    }

    @Override
    public int get(int dataId) {
        return switch (dataId) {
            case 0 -> this.beacon.strongerbeacon$getTotalQuarterLevels();
            case 1 -> BeaconMenu.encodeEffect(this.beacon.strongerbeacon$getPrimaryPower());
            case 2 -> this.beacon.strongerbeacon$getRightMode().id();
            default -> 0;
        };
    }

    @Override
    public void set(int dataId, int value) {
        switch (dataId) {
            case 0 -> {
                // Levels are recalculated from the world every 80 ticks; the UI
                // never writes this slot.
            }
            case 1 -> this.beacon.strongerbeacon$applyPrimaryData(value);
            case 2 -> this.beacon.strongerbeacon$applyRightModeData(value);
            default -> {
            }
        }
    }

    @Override
    public int getCount() {
        return 3;
    }
}
