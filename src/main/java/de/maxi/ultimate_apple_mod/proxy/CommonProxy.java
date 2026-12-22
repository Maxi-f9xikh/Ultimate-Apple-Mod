package de.maxi.ultimate_apple_mod.proxy;

import de.maxi.ultimate_apple_mod.event.ModEvents;
import net.minecraftforge.common.MinecraftForge;

public class CommonProxy {
    public void preInit() {
        MinecraftForge.EVENT_BUS.register(new ModEvents());
    }

    public void init() {}
}
