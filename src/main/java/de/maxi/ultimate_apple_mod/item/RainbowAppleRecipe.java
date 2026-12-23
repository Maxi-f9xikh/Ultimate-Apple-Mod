package de.maxi.ultimate_apple_mod.item;

import de.maxi.ultimate_apple_mod.ModRegistries;
import net.minecraft.inventory.InventoryCrafting;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.IRecipe;
import net.minecraft.world.World;
import net.minecraftforge.registries.IForgeRegistryEntry;

import java.util.ArrayList;
import java.util.List;

/**
 * The recipe of the Rainbow Apple or of the enchanted one, see {@link RainbowAppleItem#craft}
 * and {@link RainbowAppleItem#enchant}. It stays a special recipe, so the recipe
 * book does not show it: that would fill the grid with nine equal apples.
 */
public class RainbowAppleRecipe extends IForgeRegistryEntry.Impl<IRecipe> implements IRecipe {
    private final boolean enchanted;

    public RainbowAppleRecipe(boolean enchanted) {
        this.enchanted = enchanted;
        setRegistryName(enchanted ? "enchanted_rainbow_apple" : "rainbow_apple");
    }

    @Override
    public ItemStack getCraftingResult(InventoryCrafting input) {
        List<ItemStack> grid = new ArrayList<>();
        for (int slot = 0; slot < input.getSizeInventory(); slot++) grid.add(input.getStackInSlot(slot));
        return enchanted ? RainbowAppleItem.enchant(grid) : RainbowAppleItem.craft(grid);
    }

    @Override
    public boolean matches(InventoryCrafting input, World world) {
        return !getCraftingResult(input).isEmpty();
    }

    @Override
    public boolean canFit(int width, int height) {
        return width >= 3 && height >= 3;
    }

    @Override
    public ItemStack getRecipeOutput() {
        return new ItemStack((enchanted ? ModRegistries.ENCHANTED_RAINBOW_APPLE : ModRegistries.RAINBOW_APPLE).get());
    }

    @Override
    public boolean isDynamic() {
        return true;
    }
}
