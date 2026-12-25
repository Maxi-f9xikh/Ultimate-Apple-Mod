package de.maxi.ultimate_apple_mod;

import net.minecraftforge.fml.common.FMLCommonHandler;
import net.minecraftforge.fml.common.event.FMLServerStoppingEvent;
import de.maxi.ultimate_apple_mod.config.ModConfig;
import de.maxi.ultimate_apple_mod.network.NetworkHandler;
import de.maxi.ultimate_apple_mod.proxy.CommonProxy;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.SidedProxy;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;
import net.minecraftforge.fml.common.event.FMLServerStartedEvent;
import net.minecraftforge.fml.common.event.FMLServerStoppedEvent;
import net.minecraftforge.fml.common.network.NetworkRegistry;

@Mod(modid = ultimate_apple_mod.MOD_ID, name = "Ultimate Apples (UAM)", version = "1.12.2-1.2.2",
    acceptedMinecraftVersions = "[1.12.2]", guiFactory = "de.maxi.ultimate_apple_mod.client.ModGuiFactory")
public final class ultimate_apple_mod {
    public static final String MOD_ID = "ultimate_apple_mod";

    @Mod.Instance(MOD_ID)
    public static ultimate_apple_mod instance;

    @SidedProxy(clientSide = "de.maxi.ultimate_apple_mod.proxy.ClientProxy",
        serverSide = "de.maxi.ultimate_apple_mod.proxy.CommonProxy")
    public static CommonProxy proxy;

    @Mod.EventHandler
    public void preInit(FMLPreInitializationEvent event) {
        ModConfig.load(event.getModConfigurationDirectory());
        NetworkHandler.register();
        ModContent.createAll();
        ModContent.registerTile();
        proxy.preInit();
    }

    @Mod.EventHandler
    public void init(FMLInitializationEvent event) {
        ModContent.registerSmelting();
        NetworkRegistry.INSTANCE.registerGuiHandler(this, new GuiHandler());
        proxy.init();
    }

    @Mod.EventHandler
    public void serverStarted(FMLServerStartedEvent event) {
        PlayerAppleData.onServerStarted();
        AirBubble.onServerStarted();
    }

    @Mod.EventHandler
    public void serverStopping(FMLServerStoppingEvent event) {
        AirBubble.onServerStopping(FMLCommonHandler.instance().getMinecraftServerInstance());
    }

    @Mod.EventHandler
    public void serverStopped(FMLServerStoppedEvent event) {
        PlayerAppleData.onServerStopped();
    }
}
