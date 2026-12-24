package de.maxi.ultimate_apple_mod.util;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.item.ItemStack;

/**
 * Puts things into a player's inventory without losing any. Vanilla's
 * {@code addItemStackToInventory} deletes what does not fit when the player is in creative mode.
 */
public final class Give {
    /** What does not fit stays in the stack. */
    public static void insert(EntityPlayer player, ItemStack stack) {
        InventoryPlayer inventory = player.inventory;
        while (!stack.isEmpty()) {
            int slot = stack.isStackable() ? inventory.storeItemStack(stack) : -1;
            if (slot >= 0) {
                ItemStack there = inventory.getStackInSlot(slot);
                int moved = Math.min(stack.getCount(), there.getMaxStackSize() - there.getCount());
                if (moved <= 0) return;
                there.grow(moved);
                there.setAnimationsToGo(5);
                stack.shrink(moved);
            } else {
                slot = inventory.getFirstEmptyStack();
                if (slot < 0) return;
                ItemStack part = stack.splitStack(stack.getMaxStackSize());
                part.setAnimationsToGo(5);
                inventory.setInventorySlotContents(slot, part);
            }
        }
    }

    /** What does not fit is dropped at the player. */
    public static void orDrop(EntityPlayer player, ItemStack stack) {
        insert(player, stack);
        if (!stack.isEmpty()) player.dropItem(stack, false);
    }

    private Give() {}
}
