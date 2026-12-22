package de.maxi.ultimate_apple_mod;

import de.maxi.ultimate_apple_mod.block.MixerRecipes;
import de.maxi.ultimate_apple_mod.config.ModOption;
import de.maxi.ultimate_apple_mod.item.ShakeBookItem;
import de.maxi.ultimate_apple_mod.item.TntAppleItem;
import de.maxi.ultimate_apple_mod.util.NbtCompat;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.BitSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Which shakes a player already had, one entry per pair of ingredients. The list
 * belongs to the player ({@link PlayerAppleData}); opening a Shake Book copies it
 * into the book's tag, which the game sends to the client by itself.
 */
public final class ShakeBook {

    /** Tag of a shake with both ingredients, see {@link #pair}. */
    public static final String INGREDIENTS = "ingredients";

    private static final String BOOK_TAG = "shakes";

    private static List<Item> ingredients;
    private static Map<String, Integer> numbers;

    // ── Pairs ──────────────────────────────────────────────────────────────

    /** Every item the Mixer accepts, in the order of the registry. */
    public static List<Item> ingredients() {
        if (ingredients == null) {
            List<Item> found = new ArrayList<>();
            for (Item item : BuiltInRegistries.ITEM) {
                if (MixerRecipes.getContribution(item).isPresent()) found.add(item);
            }
            ingredients = List.copyOf(found);
        }
        return ingredients;
    }

    /** "id+id" in alphabetical order, so both orders in the Mixer are the same shake. */
    public static String pair(Item a, Item b) {
        String first  = BuiltInRegistries.ITEM.getKey(a).toString();
        String second = BuiltInRegistries.ITEM.getKey(b).toString();
        return first.compareTo(second) <= 0 ? first + "+" + second : second + "+" + first;
    }

    /** "Diamond Apple + Banana" for the tooltip of a shake; empty for shakes from older versions. */
    public static Optional<MutableComponent> names(CompoundTag shake) {
        String[] ids = shake.getStringOr(INGREDIENTS, "").split("\\+");
        if (ids.length != 2) return Optional.empty();
        MutableComponent names = Component.empty();
        for (int i = 0; i < 2; i++) {
            Identifier id = Identifier.tryParse(ids[i]);
            if (id == null) return Optional.empty();
            names.append(i == 0 ? "" : " + ").append(new ItemStack(BuiltInRegistries.ITEM.getValue(id)).getHoverName());
        }
        return Optional.of(names);
    }

    public static boolean canMix(Item a, Item b) {
        return a != b && !MixerRecipes.areIncompatible(new ItemStack(a), new ItemStack(b));
    }

    /** A number for every possible shake; client and server count in the same order. */
    private static Map<String, Integer> numbers() {
        if (numbers == null) {
            List<String> pairs = new ArrayList<>();
            List<Item> all = ingredients();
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

    /** How many different shakes exist. */
    public static int total() {
        return numbers().size();
    }

    // ── Player ─────────────────────────────────────────────────────────────

    /** Called for every shake in a player's inventory; new ones are written down. */
    public static void discover(ServerPlayer player, @Nullable CompoundTag shake) {
        if (shake == null || !shake.contains(INGREDIENTS)) return;
        String pair = shake.getStringOr(INGREDIENTS, "");
        if (!numbers().containsKey(pair) || !PlayerAppleData.get().addShake(player.getUUID(), pair)) return;

        for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
            ItemStack stack = player.getInventory().getItem(slot);
            if (stack.getItem() instanceof ShakeBookItem) update(stack, player.getUUID());
        }
        int count = known(player.getUUID()).cardinality();
        player.sendOverlayMessage(Component.translatable("message.ultimate_apple_mod.new_shake", count, total())
            .withStyle(ChatFormatting.GOLD));
        if (count >= 25)  TntAppleItem.grantAdvancement(player, "shakes_25");
        if (count >= 100) TntAppleItem.grantAdvancement(player, "shakes_100");
    }

    private static BitSet known(UUID player) {
        BitSet known = new BitSet();
        for (String pair : PlayerAppleData.get().shakesOf(player)) {
            Integer number = numbers().get(pair);
            if (number != null) known.set(number);
        }
        return known;
    }

    /** Every player gets one book, the first time they join a world. */
    public static void onJoin(ServerPlayer player) {
        if (!ModOption.START_BOOK.isOn() || !PlayerAppleData.get().markBookGiven(player.getUUID())) return;
        ItemStack book = new ItemStack(ModRegistries.SHAKE_BOOK.get());
        if (!player.getInventory().add(book)) player.drop(book, false, net.minecraft.util.Prediction.SERVER_ONLY);
    }

    // ── Book ───────────────────────────────────────────────────────────────

    /** Copies the shakes of the player into the book. */
    public static void update(ItemStack book, UUID player) {
        long[] known = known(player).toLongArray();
        CompoundTag tag = NbtCompat.getTag(book);
        if (tag == null) tag = new CompoundTag();
        if (Arrays.equals(tag.getLongArray(BOOK_TAG).orElse(new long[0]), known)) return;
        tag.putLongArray(BOOK_TAG, known);
        NbtCompat.setTag(book, tag);
    }

    /** The shakes written in a book. */
    public static BitSet read(ItemStack book) {
        CompoundTag tag = NbtCompat.getTag(book);
        return tag == null ? new BitSet() : BitSet.valueOf(tag.getLongArray(BOOK_TAG).orElse(new long[0]));
    }

    public static boolean contains(BitSet known, Item a, Item b) {
        Integer number = numbers().get(pair(a, b));
        return number != null && known.get(number);
    }

    private ShakeBook() {}
}
