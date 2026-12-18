package de.maxi.ultimate_apple_mod.neoforge.network;

import de.maxi.ultimate_apple_mod.ultimate_apple_mod;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlerEvent;

public class NetworkHandler {

    public static void register(RegisterPayloadHandlerEvent event) {
        event.registrar(ultimate_apple_mod.MOD_ID)
            .versioned("1")
            .play(FireDragonBreathPacket.ID, FireDragonBreathPacket::new,
                builder -> builder.server(FireDragonBreathPacket::handle));
    }
}
