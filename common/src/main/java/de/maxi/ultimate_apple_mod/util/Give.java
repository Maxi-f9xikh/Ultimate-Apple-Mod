package de.maxi.ultimate_apple_mod.util;

import net.minecraft.util.Prediction;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * Puts things into a player's inventory without losing any. Vanilla's {@code Inventory.add}
 * deletes what does not fit when the player is in creative mode.
 */
public final class Give {

    /** What does not fit stays in the stack. */
    public static void insert(Player player, ItemStack stack) {
        Inventory inventory = player.getInventory();
        while (!stack.isEmpty()) {
            int slot = inventory.getSlotWithRemainingSpace(stack);
            if (slot >= 0) {
                ItemStack there = inventory.getItem(slot);
                int moved = Math.min(stack.getCount(), inventory.getMaxStackSize(there) - there.getCount());
                if (moved <= 0) return;
                there.grow(moved);
                there.setPopTime(5);
                stack.shrink(moved);
            } else {
                slot = inventory.getFreeSlot();
                if (slot < 0) return;
                ItemStack part = stack.split(inventory.getMaxStackSize(stack));
                part.setPopTime(5);
                inventory.setItem(slot, part);
            }
        }
    }

    /** What does not fit is dropped at the player. */
    public static void orDrop(Player player, ItemStack stack) {
        insert(player, stack);
        if (!stack.isEmpty()) player.drop(stack, false, Prediction.SERVER_ONLY);
    }

    private Give() {}
}
