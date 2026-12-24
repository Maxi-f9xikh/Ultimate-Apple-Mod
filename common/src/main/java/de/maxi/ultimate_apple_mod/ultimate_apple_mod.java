package de.maxi.ultimate_apple_mod;

import de.maxi.ultimate_apple_mod.config.ModConfig;
import me.shedaniel.architectury.event.events.LifecycleEvent;
import me.shedaniel.architectury.event.events.PlayerEvent;

public final class ultimate_apple_mod {
    public static final String MOD_ID = "ultimate_apple_mod";

    public static void init() {
        ModConfig.load();
        // Dragon charges, Echo points and known shakes are saved with the world
        LifecycleEvent.SERVER_STARTED.register(PlayerAppleData::onServerStarted);
        LifecycleEvent.SERVER_STOPPED.register(PlayerAppleData::onServerStopped);
        // Water around players with a Sponge Apple
        LifecycleEvent.SERVER_STARTED.register(AirBubble::onServerStarted);
        LifecycleEvent.SERVER_STOPPING.register(AirBubble::onServerStopping);
        PlayerEvent.PLAYER_JOIN.register(ShakeBook::onJoin);
    }
}
