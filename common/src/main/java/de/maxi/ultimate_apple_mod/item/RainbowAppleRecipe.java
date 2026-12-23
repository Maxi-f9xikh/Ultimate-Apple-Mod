package de.maxi.ultimate_apple_mod.item;

import de.maxi.ultimate_apple_mod.ModRegistries;
import net.minecraft.core.NonNullList;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;

/**
 * The recipe of the Rainbow Apple or of the enchanted one, see {@link RainbowAppleItem#craft}
 * and {@link RainbowAppleItem#enchant}. Recipe viewers such as JEI can show both; the recipe
 * book cannot, because it would fill the grid with nine equal apples.
 */
public class RainbowAppleRecipe extends CustomRecipe {

    private final boolean enchanted;

    private RainbowAppleRecipe(ResourceLocation id, CraftingBookCategory category, boolean enchanted) {
        super(id, category);
        this.enchanted = enchanted;
    }

    public static RainbowAppleRecipe normal(ResourceLocation id, CraftingBookCategory category) {
        return new RainbowAppleRecipe(id, category, false);
    }

    public static RainbowAppleRecipe enchanted(ResourceLocation id, CraftingBookCategory category) {
        return new RainbowAppleRecipe(id, category, true);
    }

    private ItemStack craft(CraftingContainer input) {
        NonNullList<ItemStack> grid = NonNullList.withSize(input.getContainerSize(), ItemStack.EMPTY);
        for (int slot = 0; slot < grid.size(); slot++) grid.set(slot, input.getItem(slot));
        return enchanted ? RainbowAppleItem.enchant(grid) : RainbowAppleItem.craft(grid);
    }

    @Override
    public boolean matches(CraftingContainer input, Level level) {
        return !craft(input).isEmpty();
    }

    @Override
    public ItemStack assemble(CraftingContainer input, RegistryAccess registries) {
        return craft(input);
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return width >= 3 && height >= 3;
    }

    // ── What recipe viewers show ─────────────────────────────────────────────

    @Override
    public boolean isSpecial() {
        return false;
    }

    /** Keeps it out of the recipe book. */
    @Override
    public boolean isIncomplete() {
        return true;
    }

    @Override
    public NonNullList<Ingredient> getIngredients() {
        NonNullList<Ingredient> grid = NonNullList.withSize(9, Ingredient.EMPTY);
        for (int slot = 0; slot < 9; slot++) {
            grid.set(slot, Ingredient.of(RainbowAppleItem.shownIn(slot, enchanted).stream()));
        }
        return grid;
    }

    @Override
    public ItemStack getResultItem(RegistryAccess registries) {
        return new ItemStack((enchanted ? ModRegistries.ENCHANTED_RAINBOW_APPLE : ModRegistries.RAINBOW_APPLE).get());
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return (enchanted ? ModRegistries.ENCHANTED_RAINBOW_APPLE_RECIPE : ModRegistries.RAINBOW_APPLE_RECIPE).get();
    }
}
