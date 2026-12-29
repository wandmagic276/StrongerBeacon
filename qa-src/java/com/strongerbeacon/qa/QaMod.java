package com.strongerbeacon.qa;

import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * Test-only mod used by the isolated QA runtime. It is never shipped in the
 * StrongerBeacon jar.
 */
@Mod(QaMod.MOD_ID)
public final class QaMod {
    public static final String MOD_ID = "strongerbeacon_qa";
    private static final String MODE = System.getProperty("strongerbeacon.qa", "");
    private static final AtomicBoolean STARTED = new AtomicBoolean();
    private static final AtomicLong SERVER_TICKS = new AtomicLong();

    public QaMod(IEventBus modBus, ModContainer container) {
        if (!MODE.isEmpty()) {
            NeoForge.EVENT_BUS.addListener(QaMod::onPlayerLoggedIn);
            NeoForge.EVENT_BUS.addListener(QaMod::onServerTick);
        }
    }

    static long serverTicks() {
        return SERVER_TICKS.get();
    }

    private static void onPlayerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof net.minecraft.server.level.ServerPlayer)) {
            return;
        }
        if (!STARTED.compareAndSet(false, true)) {
            return;
        }
        new QaTests(MODE).start();
    }

    private static void onServerTick(ServerTickEvent.Post event) {
        SERVER_TICKS.incrementAndGet();
    }
}
