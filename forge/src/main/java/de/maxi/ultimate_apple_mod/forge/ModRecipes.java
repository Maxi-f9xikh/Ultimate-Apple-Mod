package de.maxi.ultimate_apple_mod.forge;

import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.SimpleCraftingRecipeSerializer;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import de.maxi.ultimate_apple_mod.item.RainbowAppleRecipe;
import de.maxi.ultimate_apple_mod.ultimate_apple_mod;

import java.util.function.Supplier;

public class ModRecipes {
    public static final DeferredRegister<RecipeSerializer<?>> SERIALIZERS =
            DeferredRegister.create(ForgeRegistries.RECIPE_SERIALIZERS, ultimate_apple_mod.MOD_ID);

    public static final Supplier<RecipeSerializer<RainbowAppleRecipe>> RAINBOW_APPLE =
            SERIALIZERS.register("rainbow_apple", () -> new SimpleCraftingRecipeSerializer<>(RainbowAppleRecipe::normal));
    public static final Supplier<RecipeSerializer<RainbowAppleRecipe>> ENCHANTED_RAINBOW_APPLE =
            SERIALIZERS.register("enchanted_rainbow_apple", () -> new SimpleCraftingRecipeSerializer<>(RainbowAppleRecipe::enchanted));

    public static void register(IEventBus eventBus) {
        SERIALIZERS.register(eventBus);
    }
}
