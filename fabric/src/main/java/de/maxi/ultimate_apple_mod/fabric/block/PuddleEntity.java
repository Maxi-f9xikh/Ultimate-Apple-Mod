package de.maxi.ultimate_apple_mod.fabric.block;

import de.maxi.ultimate_apple_mod.block.PuddleBlockEntity;
import net.fabricmc.fabric.api.block.entity.BlockEntityClientSerializable;
import net.minecraft.core.Registry;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;

/** Sends the colour of the puddle to the client, for the same reason as {@link MixerBlockEntity}. */
public class PuddleEntity extends PuddleBlockEntity implements BlockEntityClientSerializable {

    @Override public void fromClientTag(CompoundTag tag) {
        load(getBlockState(), tag);
    }

    @Override public CompoundTag toClientTag(CompoundTag tag) {
        tag.merge(getUpdateTag());
        return tag;
    }

    @Override public ClientboundBlockEntityDataPacket getUpdatePacket() {
        CompoundTag tag = toClientTag(new CompoundTag());
        tag.putString("id", Registry.BLOCK_ENTITY_TYPE.getKey(getType()).toString());
        return new ClientboundBlockEntityDataPacket(getBlockPos(), 127, tag);
    }
}
