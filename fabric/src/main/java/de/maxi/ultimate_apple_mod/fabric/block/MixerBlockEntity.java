package de.maxi.ultimate_apple_mod.fabric.block;

import de.maxi.ultimate_apple_mod.block.MixerBlockEntityBase;
import net.fabricmc.fabric.api.block.entity.BlockEntityClientSerializable;
import net.minecraft.core.Registry;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;

/**
 * In 1.16.5 nimmt der Fabric-Client nur Block-Entity-Pakete bekannter Arten an. Der Typ 127 von
 * Fabric API (BlockEntityClientSerializable) sorgt dafuer, dass der Mixer seine Anzeige-Daten bekommt.
 */
public class MixerBlockEntity extends MixerBlockEntityBase implements BlockEntityClientSerializable {

    public MixerBlockEntity() {
        super();
    }

    @Override public void fromClientTag(CompoundTag tag) {
        load(getBlockState(), tag);
    }

    @Override public CompoundTag toClientTag(CompoundTag tag) {
        tag.merge(getUpdateTag());
        return tag;
    }

    @Override public ClientboundBlockEntityDataPacket getUpdatePacket() {
        CompoundTag tag = toClientTag(new CompoundTag());
        // Fabric API prueft auf dem Client, ob "id" zur Block-Entity-Art passt
        tag.putString("id", Registry.BLOCK_ENTITY_TYPE.getKey(getType()).toString());
        return new ClientboundBlockEntityDataPacket(getBlockPos(), 127, tag);
    }
}
