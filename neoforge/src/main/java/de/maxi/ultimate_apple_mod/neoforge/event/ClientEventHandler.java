package de.maxi.ultimate_apple_mod.neoforge.event;

import de.maxi.ultimate_apple_mod.client.AppleTooltips;
import de.maxi.ultimate_apple_mod.ultimate_apple_mod;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.Mod;


/** Client-only event handler: tooltips, see {@link AppleTooltips}. */
@Mod.EventBusSubscriber(modid = ultimate_apple_mod.MOD_ID,
                        bus   = Mod.EventBusSubscriber.Bus.FORGE,
                        value = Dist.CLIENT)
public class ClientEventHandler {

    @SubscribeEvent
    public static void onItemTooltip(ItemTooltipEvent event) {
        AppleTooltips.add(event.getItemStack(), event.getToolTip());
    }
}
