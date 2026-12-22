package de.maxi.ultimate_apple_mod.proxy;

import de.maxi.ultimate_apple_mod.client.ClientEvents;
import net.minecraftforge.common.MinecraftForge;

public class ClientProxy extends CommonProxy {
    @Override
    public void preInit() {
        super.preInit();
        ClientEvents.preInit();
        MinecraftForge.EVENT_BUS.register(new ClientEvents());
    }

    @Override
    public void init() {
        super.init();
        ClientEvents.init();
    }
}
