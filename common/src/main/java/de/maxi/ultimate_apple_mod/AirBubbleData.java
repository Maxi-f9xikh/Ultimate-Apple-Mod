package de.maxi.ultimate_apple_mod;

import it.unimi.dsi.fastutil.longs.Long2ObjectLinkedOpenHashMap;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

import java.util.ArrayList;
import java.util.List;

/**
 * The water that {@link AirBubble} took away in one dimension, saved with the world
 * ({@code data/ultimate_apple_mod/air_bubbles.dat}).
 *
 * The game saves chunks and this file at different times. So water that is back stays in the
 * file until its chunk was saved, too: after a crash the chunk may still be the dry one.
 */
public class AirBubbleData extends SavedData {

    private static final SavedDataType<AirBubbleData> TYPE = new SavedDataType<>(
        Identifier.fromNamespaceAndPath("ultimate_apple_mod", "air_bubbles"), AirBubbleData::new,
        CompoundTag.CODEC.xmap(AirBubbleData::load, AirBubbleData::save), DataFixTypes.SAVED_DATA_COMMAND_STORAGE);
    private static final int MAX_RETURNED = 8192;

    /** Position → what was there before the bubble. */
    final Long2ObjectLinkedOpenHashMap<BlockState> removed = new Long2ObjectLinkedOpenHashMap<>();
    /** Water that is back, but maybe not saved yet. Only read after a crash. */
    final Long2ObjectLinkedOpenHashMap<BlockState> returned = new Long2ObjectLinkedOpenHashMap<>();

    static AirBubbleData get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(TYPE);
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
        for (Tag state : tag.getListOrEmpty("states")) {
            states.add(NbtUtils.readBlockState(BuiltInRegistries.BLOCK, (CompoundTag) state));
        }
        long[] places = tag.getLongArray("places").orElse(new long[0]);
        int[] which = tag.getIntArray("which").orElse(new int[0]);
        for (int i = 0; i < Math.min(places.length, which.length); i++) {
            if (which[i] >= 0 && which[i] < states.size()) data.removed.put(places[i], states.get(which[i]));
        }
        return data;
    }

    private CompoundTag save() {
        CompoundTag tag = new CompoundTag();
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
