package de.maxi.ultimate_apple_mod.forge.block;

import de.maxi.ultimate_apple_mod.block.PuddleBlockEntity;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;

/** Reads the colour of the puddle on the client, like {@link MixerBlockEntity}. */
public class PuddleEntity extends PuddleBlockEntity {

    @Override public void onDataPacket(Connection net, ClientboundBlockEntityDataPacket pkt) {
        handleUpdateTag(getBlockState(), pkt.getTag());
    }
}
