package de.maxi.ultimate_apple_mod.client;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.world.InteractionHand;

/** Opens screens for items, so the items themselves never load a client class on a server. */
@Environment(EnvType.CLIENT)
public final class ClientScreens {

    public static void openShakeBook(InteractionHand hand) {
        Minecraft.getInstance().setScreen(new ShakeBookScreen(hand));
    }

    private ClientScreens() {}
}
