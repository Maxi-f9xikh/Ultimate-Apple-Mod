package de.maxi.ultimate_apple_mod;

import it.unimi.dsi.fastutil.longs.Long2ObjectLinkedOpenHashMap;
import net.minecraft.block.state.IBlockState;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.nbt.NBTUtil;
import net.minecraft.world.World;
import net.minecraft.world.storage.MapStorage;
import net.minecraft.world.storage.WorldSavedData;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * The water that {@link AirBubble} took away in one dimension, saved with the world
 * ({@code data/ultimate_apple_mod_air_bubbles.dat}).
 *
 * The game saves chunks and this file at different times. So water that is back stays in the
 * file until its chunk was saved, too: after a crash the chunk may still be the dry one.
 */
public class AirBubbleData extends WorldSavedData {
    private static final String FILE = "ultimate_apple_mod_air_bubbles";
    private static final int MAX_RETURNED = 8192;

    /** Position -> what was there before the bubble. */
    final Long2ObjectLinkedOpenHashMap<IBlockState> removed = new Long2ObjectLinkedOpenHashMap<>();
    /** Water that is back, but maybe not saved yet. Only read after a crash. */
    final Long2ObjectLinkedOpenHashMap<IBlockState> returned = new Long2ObjectLinkedOpenHashMap<>();

    /** The game needs this constructor. */
    public AirBubbleData(String name) {
        super(name);
    }

    static AirBubbleData get(World world) {
        MapStorage storage = world.getPerWorldStorage();
        AirBubbleData data = (AirBubbleData) storage.getOrLoadData(AirBubbleData.class, FILE);
        if (data == null) {
            data = new AirBubbleData(FILE);
            storage.setData(FILE, data);
        }
        return data;
    }

    void remember(long pos, IBlockState state) {
        returned.remove(pos);
        removed.put(pos, state);
        markDirty();
    }

    void giveBack(long pos) {
        IBlockState state = removed.remove(pos);
        if (state == null) return;
        returned.put(pos, state);
        if (returned.size() > MAX_RETURNED) returned.removeFirst();
        markDirty();
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        removed.clear();
        returned.clear();
        List<IBlockState> states = new ArrayList<>();
        NBTTagList list = tag.getTagList("states", 10);
        for (int i = 0; i < list.tagCount(); i++) states.add(NBTUtil.readBlockState(list.getCompoundTagAt(i)));
        // 1.12.2 has no lists of longs: every place is two numbers
        int[] places = tag.getIntArray("places"), which = tag.getIntArray("which");
        for (int i = 0; i < Math.min(places.length / 2, which.length); i++) {
            if (which[i] < 0 || which[i] >= states.size()) continue;
            removed.put((long) places[2 * i] << 32 | places[2 * i + 1] & 0xFFFFFFFFL, states.get(which[i]));
        }
    }

    @Override
    public NBTTagCompound writeToNBT(NBTTagCompound tag) {
        List<IBlockState> states = new ArrayList<>();
        int size = removed.size() + returned.size(), n = 0;
        int[] places = new int[2 * size], which = new int[size];
        for (Long2ObjectLinkedOpenHashMap<IBlockState> map : Arrays.asList(returned, removed)) {
            for (long place : map.keySet()) {
                IBlockState state = map.get(place);
                int index = states.indexOf(state);
                if (index < 0) {
                    index = states.size();
                    states.add(state);
                }
                places[2 * n] = (int) (place >> 32);
                places[2 * n + 1] = (int) place;
                which[n++] = index;
            }
        }
        NBTTagList list = new NBTTagList();
        for (IBlockState state : states) list.appendTag(NBTUtil.writeBlockState(new NBTTagCompound(), state));
        tag.setTag("states", list);
        tag.setIntArray("places", places);
        tag.setIntArray("which", which);
        return tag;
    }
}
