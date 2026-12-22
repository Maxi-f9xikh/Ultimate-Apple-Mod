package de.maxi.ultimate_apple_mod.forge.block;

import de.maxi.ultimate_apple_mod.block.MixerBlockEntityBase;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;

public class MixerBlockEntity extends MixerBlockEntityBase {

    public MixerBlockEntity() {
        super();
    }

    /** Forge reicht jedes Block-Entity-Paket an die Block-Entity weiter; der Mixer liest daraus seine Anzeige-Daten. */
    @Override public void onDataPacket(Connection net, ClientboundBlockEntityDataPacket pkt) {
        handleUpdateTag(getBlockState(), pkt.getTag());
    }
}
