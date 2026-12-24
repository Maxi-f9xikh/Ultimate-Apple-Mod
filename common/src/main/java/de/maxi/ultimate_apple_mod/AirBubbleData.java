package de.maxi.ultimate_apple_mod;

import it.unimi.dsi.fastutil.longs.Long2ObjectLinkedOpenHashMap;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.ArrayList;
import java.util.List;

/**
 * The water that {@link AirBubble} took away in one dimension, saved with the world
 * ({@code data/ultimate_apple_mod_air_bubbles.dat}).
 *
 * The game saves chunks and this file at different times. So water that is back stays in the
 * file until its chunk was saved, too: after a crash the chunk may still be the dry one.
 */
public class AirBubbleData extends SavedData {

    private static final String FILE = "ultimate_apple_mod_air_bubbles";
    private static final int MAX_RETURNED = 8192;

    /** Position → what was there before the bubble. */
    final Long2ObjectLinkedOpenHashMap<BlockState> removed = new Long2ObjectLinkedOpenHashMap<>();
    /** Water that is back, but maybe not saved yet. Only read after a crash. */
    final Long2ObjectLinkedOpenHashMap<BlockState> returned = new Long2ObjectLinkedOpenHashMap<>();

    static AirBubbleData get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(new SavedData.Factory<>(AirBubbleData::new,
            (tag, registries) -> load(tag), DataFixTypes.SAVED_DATA_COMMAND_STORAGE), FILE);
    }

    void remember(long pos, BlockState state) {
        returned.remove(pos);
        removed.put(pos, state);
        setDirty();
    }

    void giveBack(long pos) {
        BlockState state = removed.remove(pos);
        if (state == null) return;
        returned.put(pos, state);
        if (returned.size() > MAX_RETURNED) returned.removeFirst();
        setDirty();
    }

    public static AirBubbleData load(CompoundTag tag) {
        AirBubbleData data = new AirBubbleData();
        List<BlockState> states = new ArrayList<>();
        for (Tag state : tag.getList("states", Tag.TAG_COMPOUND)) {
            states.add(NbtUtils.readBlockState(BuiltInRegistries.BLOCK.asLookup(), (CompoundTag) state));
        }
        long[] places = tag.getLongArray("places");
        int[] which = tag.getIntArray("which");
        for (int i = 0; i < Math.min(places.length, which.length); i++) {
            if (which[i] >= 0 && which[i] < states.size()) data.removed.put(places[i], states.get(which[i]));
        }
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        List<BlockState> states = new ArrayList<>();
        long[] places = new long[removed.size() + returned.size()];
        int[] which = new int[places.length];
        int n = 0;
        for (Long2ObjectLinkedOpenHashMap<BlockState> map : List.of(returned, removed)) {
            for (var entry : map.long2ObjectEntrySet()) {
                int index = states.indexOf(entry.getValue());
                if (index < 0) {
                    index = states.size();
                    states.add(entry.getValue());
                }
                places[n] = entry.getLongKey();
                which[n++] = index;
            }
        }
        ListTag list = new ListTag();
        for (BlockState state : states) list.add(NbtUtils.writeBlockState(state));
        tag.put("states", list);
        tag.putLongArray("places", places);
        tag.putIntArray("which", which);
        return tag;
    }
}
