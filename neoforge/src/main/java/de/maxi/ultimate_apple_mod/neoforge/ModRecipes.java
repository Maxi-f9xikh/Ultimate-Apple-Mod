package de.maxi.ultimate_apple_mod.neoforge;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.SimpleCraftingRecipeSerializer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;
import de.maxi.ultimate_apple_mod.item.RainbowAppleRecipe;
import de.maxi.ultimate_apple_mod.ultimate_apple_mod;

import java.util.function.Supplier;

public class ModRecipes {
    public static final DeferredRegister<RecipeSerializer<?>> SERIALIZERS =
            DeferredRegister.create(Registries.RECIPE_SERIALIZER, ultimate_apple_mod.MOD_ID);

    public static final Supplier<RecipeSerializer<RainbowAppleRecipe>> RAINBOW_APPLE =
            SERIALIZERS.register("rainbow_apple", () -> new SimpleCraftingRecipeSerializer<>(RainbowAppleRecipe::normal));
    public static final Supplier<RecipeSerializer<RainbowAppleRecipe>> ENCHANTED_RAINBOW_APPLE =
            SERIALIZERS.register("enchanted_rainbow_apple", () -> new SimpleCraftingRecipeSerializer<>(RainbowAppleRecipe::enchanted));

    public static void register(IEventBus eventBus) {
        SERIALIZERS.register(eventBus);
    }
}
