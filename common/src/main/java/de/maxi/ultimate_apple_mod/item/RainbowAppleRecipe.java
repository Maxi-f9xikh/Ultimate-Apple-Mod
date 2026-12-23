package de.maxi.ultimate_apple_mod.item;

import de.maxi.ultimate_apple_mod.ModRegistries;
import net.minecraft.core.HolderLookup;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.display.RecipeDisplay;
import net.minecraft.world.item.crafting.display.ShapedCraftingRecipeDisplay;
import net.minecraft.world.item.crafting.display.SlotDisplay;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.List;

/**
 * The recipe of the Rainbow Apple or of the enchanted one, see {@link RainbowAppleItem#craft}
 * and {@link RainbowAppleItem#enchant}. Recipe viewers such as JEI can show both; the recipe
 * book cannot, because it would fill the grid with nine equal apples.
 */
public class RainbowAppleRecipe extends CustomRecipe {

    private final boolean enchanted;

    private RainbowAppleRecipe(CraftingBookCategory category, boolean enchanted) {
        super(category);
        this.enchanted = enchanted;
    }

    public static RainbowAppleRecipe normal(CraftingBookCategory category) {
        return new RainbowAppleRecipe(category, false);
    }

    public static RainbowAppleRecipe enchanted(CraftingBookCategory category) {
        return new RainbowAppleRecipe(category, true);
    }

    private ItemStack craft(CraftingInput input) {
        return enchanted ? RainbowAppleItem.enchant(input.items()) : RainbowAppleItem.craft(input.items());
    }

    @Override
    public boolean matches(CraftingInput input, Level level) {
        return !craft(input).isEmpty();
    }

    @Override
    public ItemStack assemble(CraftingInput input, HolderLookup.Provider registries) {
        return craft(input);
    }

    // ── What recipe viewers show ─────────────────────────────────────────────

    /** Special recipes stay out of the recipe book, but this one can still be shown. */
    @Override
    public List<RecipeDisplay> display() {
        List<SlotDisplay> grid = new ArrayList<>();
        for (int slot = 0; slot < 9; slot++) {
            List<ItemStack> shown = RainbowAppleItem.shownIn(slot, enchanted);
            grid.add(shown.isEmpty() ? SlotDisplay.Empty.INSTANCE : new SlotDisplay.Composite(
                shown.stream().<SlotDisplay>map(SlotDisplay.ItemStackSlotDisplay::new).toList()));
        }
        return List.of(new ShapedCraftingRecipeDisplay(3, 3, grid,
            new SlotDisplay.ItemSlotDisplay((enchanted ? ModRegistries.ENCHANTED_RAINBOW_APPLE : ModRegistries.RAINBOW_APPLE).get()),
            new SlotDisplay.ItemSlotDisplay(Items.CRAFTING_TABLE)));
    }

    @Override
    public RecipeSerializer<? extends CustomRecipe> getSerializer() {
        return (enchanted ? ModRegistries.ENCHANTED_RAINBOW_APPLE_RECIPE : ModRegistries.RAINBOW_APPLE_RECIPE).get();
    }
}
