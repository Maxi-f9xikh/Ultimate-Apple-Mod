package de.maxi.ultimate_apple_mod.forge.event;

import de.maxi.ultimate_apple_mod.client.AppleTooltips;
import de.maxi.ultimate_apple_mod.ultimate_apple_mod;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;


/** Client-only event handler: tooltips, see {@link AppleTooltips}. */
@EventBusSubscriber(modid = ultimate_apple_mod.MOD_ID,
                        bus   = EventBusSubscriber.Bus.GAME,
                        value = Dist.CLIENT)
public class ClientEventHandler {

    @SubscribeEvent
    public static void onItemTooltip(ItemTooltipEvent event) {
        AppleTooltips.add(event.getItemStack(), event.getToolTip());
    }
}
