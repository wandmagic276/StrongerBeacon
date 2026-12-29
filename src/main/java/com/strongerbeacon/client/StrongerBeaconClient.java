package com.strongerbeacon.client;

import com.strongerbeacon.StrongerBeacon;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.BeaconScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.BeaconMenu;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.common.NeoForge;

/**
 * Client-only wiring. Replaces the vanilla BeaconScreen while it is being
 * opened, without touching the menu type or any other screen.
 */
public final class StrongerBeaconClient {
    private StrongerBeaconClient() {
    }

    public static void register() {
        NeoForge.EVENT_BUS.addListener(StrongerBeaconClient::onScreenOpening);
    }

    private static void onScreenOpening(ScreenEvent.Opening event) {
        if (event.isCanceled() || !(event.getNewScreen() instanceof BeaconScreen vanillaScreen)) {
            return;
        }
        if (!(vanillaScreen.getMenu() instanceof BeaconMenu menu)) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null) {
            return;
        }
        event.setNewScreen(new StrongerBeaconScreen(
                menu,
                minecraft.player.getInventory(),
                Component.translatable("container.beacon")));
    }
}
