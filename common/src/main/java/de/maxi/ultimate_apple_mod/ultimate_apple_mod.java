package de.maxi.ultimate_apple_mod;

import de.maxi.ultimate_apple_mod.config.ModConfig;
import dev.architectury.event.events.common.LifecycleEvent;

public final class ultimate_apple_mod {
    public static final String MOD_ID = "ultimate_apple_mod";

    public static void init() {
        ModConfig.load();
        // Dragon charges and Echo points are saved with the world
        LifecycleEvent.SERVER_STARTED.register(PlayerAppleData::onServerStarted);
        LifecycleEvent.SERVER_STOPPED.register(PlayerAppleData::onServerStopped);
    }
}
