package de.maxi.ultimate_apple_mod.client;

import net.minecraft.client.Minecraft;
import net.minecraft.world.InteractionHand;

/** Opens screens for items, so the items themselves never load a client class on a server. */
public final class ClientScreens {

    public static void openShakeBook(InteractionHand hand) {
        Minecraft.getInstance().setScreenAndShow(new ShakeBookScreen(hand));
    }

    private ClientScreens() {}
}
