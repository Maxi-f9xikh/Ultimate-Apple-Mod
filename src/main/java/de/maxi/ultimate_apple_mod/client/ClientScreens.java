package de.maxi.ultimate_apple_mod.client;

import de.maxi.ultimate_apple_mod.block.MixerContainer;
import de.maxi.ultimate_apple_mod.block.MixerTileEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.EnumHand;

/** Opens screens for items and blocks, so the common classes never load a client class on a server. */
public final class ClientScreens {
    public static void openShakeBook(EnumHand hand) {
        Minecraft.getMinecraft().displayGuiScreen(new ShakeBookScreen(hand));
    }

    public static Object mixer(EntityPlayer player, MixerTileEntity te) {
        return new MixerScreen(player.inventory, new MixerContainer(player.inventory, te));
    }

    private ClientScreens() {}
}
