package de.maxi.ultimate_apple_mod;

import de.maxi.ultimate_apple_mod.block.MixerRecipes;
import de.maxi.ultimate_apple_mod.config.ModOption;
import de.maxi.ultimate_apple_mod.util.Advancements;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.util.text.TextFormatting;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.BitSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The Shake Book. Every shake of two ingredients has a fixed number; the player's book stores
 * which numbers the player already had (as a bit set in the book).
 */
public final class ShakeBook {
    /** Key in the shake's tag: the two ingredients, sorted, joined with a plus. */
    public static final String INGREDIENTS = "ingredients";
    private static final String BOOK_TAG = "shakes";

    private static List<ResourceLocation> ingredients;
    private static Map<String, Integer> numbers;

    /** All ingredients, in registry order. */
    public static List<ResourceLocation> ingredients() {
        if (ingredients == null) ingredients = MixerRecipes.ingredientIds();
        return ingredients;
    }

    /** The two ingredients as text, always in the same order. */
    public static String pair(ResourceLocation a, ResourceLocation b) {
        String first = a.toString();
        String second = b.toString();
        return first.compareTo(second) <= 0 ? first + "+" + second : second + "+" + first;
    }

    /** The names of the two ingredients ("Apple + Banana"), or null if the shake has none. Client only. */
    @Nullable
    public static String names(NBTTagCompound shake) {
        String[] ids = shake.getString(INGREDIENTS).split("\\+");
        if (ids.length != 2) return null;
        StringBuilder names = new StringBuilder();
        for (int i = 0; i < 2; i++) {
            ItemStack stack = MixerRecipes.stackOf(new ResourceLocation(ids[i]));
            if (stack.isEmpty()) return null;
            names.append(i == 0 ? "" : " + ").append(stack.getDisplayName());
        }
        return names.toString();
    }

    /** Two different ingredients that do not forbid each other. */
    public static boolean canMix(ResourceLocation a, ResourceLocation b) {
        return !a.equals(b) && !MixerRecipes.areIncompatible(MixerRecipes.stackOf(a), MixerRecipes.stackOf(b));
    }

    private static Map<String, Integer> numbers() {
        if (numbers == null) {
            List<String> pairs = new ArrayList<>();
            List<ResourceLocation> all = ingredients();
            for (int i = 0; i < all.size(); i++) {
                for (int j = 0; j < i; j++) {
                    if (canMix(all.get(i), all.get(j))) pairs.add(pair(all.get(i), all.get(j)));
                }
            }
            pairs.sort(null);
            Map<String, Integer> result = new HashMap<>();
            for (String pair : pairs) result.put(pair, result.size());
            numbers = result;
        }
        return numbers;
    }

    /** The number of different shakes there are. */
    public static int total() {
        return numbers().size();
    }

    /** A player has a shake in the inventory: remember it, update the books, announce news. */
    public static void discover(EntityPlayerMP player, @Nullable NBTTagCompound shake) {
        if (shake == null || !shake.hasKey(INGREDIENTS)) return;
        String pair = shake.getString(INGREDIENTS);
        if (!numbers().containsKey(pair) || !PlayerAppleData.get().addShake(player.getUniqueID(), pair)) return;
        for (int slot = 0; slot < player.inventory.getSizeInventory(); slot++) {
            ItemStack stack = player.inventory.getStackInSlot(slot);
            if (stack.getItem() instanceof de.maxi.ultimate_apple_mod.item.ShakeBookItem) update(stack, player.getUniqueID());
        }
        int count = known(player.getUniqueID()).cardinality();
        player.sendStatusMessage(new TextComponentTranslation("message.ultimate_apple_mod.new_shake", count, total())
            .setStyle(new net.minecraft.util.text.Style().setColor(TextFormatting.GOLD)), true);
        if (count >= 25)  Advancements.grant(player, "shakes_25");
        if (count >= 100) Advancements.grant(player, "shakes_100");
    }

    private static BitSet known(UUID player) {
        BitSet known = new BitSet();
        for (String pair : PlayerAppleData.get().shakesOf(player)) {
            Integer number = numbers().get(pair);
            if (number != null) known.set(number);
        }
        return known;
    }

    /** A player comes into the world for the first time: gives the book, once per player and world. */
    public static void onJoin(EntityPlayerMP player) {
        if (!ModOption.START_BOOK.isOn() || !PlayerAppleData.get().markBookGiven(player.getUniqueID())) return;
        ItemStack book = new ItemStack(ModRegistries.SHAKE_BOOK.get());
        if (!player.inventory.addItemStackToInventory(book)) player.dropItem(book, false);
    }

    /** Writes the shakes of the player into the book. */
    public static void update(ItemStack book, UUID player) {
        long[] known = known(player).toLongArray();
        NBTTagCompound tag = book.getTagCompound();
        if (tag == null) tag = new NBTTagCompound();
        if (Arrays.equals(longs(tag), known)) return;
        tag.setTag(BOOK_TAG, longTag(known));
        book.setTagCompound(tag);
    }

    /** The shakes written in the book. */
    public static BitSet read(ItemStack book) {
        NBTTagCompound tag = book.getTagCompound();
        return tag == null ? new BitSet() : BitSet.valueOf(longs(tag));
    }

    /** Is this shake in the bit set? */
    public static boolean contains(BitSet known, ResourceLocation a, ResourceLocation b) {
        Integer number = numbers().get(pair(a, b));
        return number != null && known.get(number);
    }

    // 1.12.2 has no long array tag: the bits are saved as an int list (two ints per long).
    private static long[] longs(NBTTagCompound tag) {
        int[] ints = tag.getIntArray(BOOK_TAG);
        long[] result = new long[ints.length / 2];
        for (int i = 0; i < result.length; i++) {
            result[i] = ((long) ints[2 * i] & 0xFFFFFFFFL) | ((long) ints[2 * i + 1] << 32);
        }
        return result;
    }

    private static net.minecraft.nbt.NBTTagIntArray longTag(long[] longs) {
        int[] ints = new int[longs.length * 2];
        for (int i = 0; i < longs.length; i++) {
            ints[2 * i] = (int) longs[i];
            ints[2 * i + 1] = (int) (longs[i] >>> 32);
        }
        return new net.minecraft.nbt.NBTTagIntArray(ints);
    }

    private ShakeBook() {}
}
