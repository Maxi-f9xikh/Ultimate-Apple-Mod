package de.maxi.ultimate_apple_mod;

import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;

/** Vanilla apples rot in the inventory: apple to Rotten Apple, golden to apple, enchanted to golden. */
public class DecayHelper {
    public static final String DECAY_TAG = "uam:decay_start";
    public static final long APPLE_DECAY_TICKS = 20L * 60 * 30;
    public static final long GOLDEN_APPLE_DECAY_TICKS = 20L * 60 * 45;
    public static final long ENCHANTED_APPLE_DECAY_TICKS = 20L * 60 * 60;

    /** The time an item needs to rot, 0 for items that do not rot. */
    public static long getDecayThreshold(ItemStack stack) {
        if (stack.getItem() == Items.APPLE) return APPLE_DECAY_TICKS;
        if (stack.getItem() == Items.GOLDEN_APPLE) return stack.getMetadata() == 1 ? ENCHANTED_APPLE_DECAY_TICKS : GOLDEN_APPLE_DECAY_TICKS;
        return 0;
    }

    public static ItemStack getDecayReplacement(ItemStack original) {
        int count = original.getCount();
        if (original.getItem() == Items.APPLE) return new ItemStack(ModRegistries.ROTTEN_APPLE.get(), count);
        if (original.getItem() == Items.GOLDEN_APPLE) {
            return original.getMetadata() == 1 ? new ItemStack(Items.GOLDEN_APPLE, count, 0) : new ItemStack(Items.APPLE, count);
        }
        return ItemStack.EMPTY;
    }

    public static void removeTimer(ItemStack stack) {
        if (stack.hasTagCompound()) {
            stack.getTagCompound().removeTag(DECAY_TAG);
            if (stack.getTagCompound().isEmpty()) stack.setTagCompound(null);
        }
    }

    private DecayHelper() {}
}
