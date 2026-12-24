package de.maxi.ultimate_apple_mod;

import net.minecraft.block.Block;
import net.minecraft.item.Item;
import net.minecraft.potion.Potion;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.common.registry.ForgeRegistries;
import net.minecraftforge.registries.IForgeRegistry;
import net.minecraftforge.registries.IForgeRegistryEntry;

import java.util.function.Supplier;

/**
 * Lazy access to everything this mod registers, so the other classes never have to
 * care when the registries are filled.
 */
public class ModRegistries {

    // -- Effects ----------------------------------------------------------------
    public static Supplier<Potion> CURSE_OF_ROTTEN  = lazy(ForgeRegistries.POTIONS, "curse_of_rotten");
    public static Supplier<Potion> MOON_GRAVITY     = lazy(ForgeRegistries.POTIONS, "moon_gravity");
    public static Supplier<Potion> LIFESTEAL        = lazy(ForgeRegistries.POTIONS, "lifesteal");
    public static Supplier<Potion> TOTEM_PROTECTION = lazy(ForgeRegistries.POTIONS, "totem_protection");
    public static Supplier<Potion> TIME_FREEZE      = lazy(ForgeRegistries.POTIONS, "time_freeze");
    public static Supplier<Potion> MAGNET           = lazy(ForgeRegistries.POTIONS, "magnet");
    /** Replacement: Slow Falling does not exist in 1.12.2. */
    public static Supplier<Potion> SLOW_FALLING     = lazy(ForgeRegistries.POTIONS, "slow_falling");
    /** Replacement: Dolphin's Grace does not exist in 1.12.2. */
    public static Supplier<Potion> DOLPHINS_GRACE   = lazy(ForgeRegistries.POTIONS, "dolphins_grace");
    public static Supplier<Potion> AIR_BUBBLE = lazy(ForgeRegistries.POTIONS, "air_bubble");
    public static Supplier<Potion> AMBER_PROTECTION = lazy(ForgeRegistries.POTIONS, "amber_protection");
    public static Supplier<Potion> MAGMA_WALKER = lazy(ForgeRegistries.POTIONS, "magma_walker");

    // -- Items ------------------------------------------------------------------
    public static Supplier<Item> DIAMOND_APPLE = lazy(ForgeRegistries.ITEMS, "diamond_apple");
    public static Supplier<Item> LAPISLAZULI_APPLE = lazy(ForgeRegistries.ITEMS, "lapislazuli_apple");
    public static Supplier<Item> EMERALD_APPLE = lazy(ForgeRegistries.ITEMS, "emerald_apple");
    public static Supplier<Item> REDSTONE_APPLE = lazy(ForgeRegistries.ITEMS, "redstone_apple");
    public static Supplier<Item> NETHERITE_APPLE = lazy(ForgeRegistries.ITEMS, "netherite_apple");
    public static Supplier<Item> IRON_APPLE = lazy(ForgeRegistries.ITEMS, "iron_apple");
    public static Supplier<Item> ROTTEN_APPLE = lazy(ForgeRegistries.ITEMS, "rotten_apple");
    public static Supplier<Item> ROASTED_APPLE = lazy(ForgeRegistries.ITEMS, "roasted_apple");
    public static Supplier<Item> BAKED_APPLE = lazy(ForgeRegistries.ITEMS, "baked_apple");
    public static Supplier<Item> BURNT_APPLE = lazy(ForgeRegistries.ITEMS, "burnt_apple");
    public static Supplier<Item> BLAZE_APPLE = lazy(ForgeRegistries.ITEMS, "blaze_apple");
    public static Supplier<Item> BIRNE = lazy(ForgeRegistries.ITEMS, "pear_apple");
    public static Supplier<Item> COPPER_APPLE = lazy(ForgeRegistries.ITEMS, "copper_apple");
    public static Supplier<Item> EXPOSED_COPPER_APPLE = lazy(ForgeRegistries.ITEMS, "exposed_copper_apple");
    public static Supplier<Item> WEATHERED_COPPER_APPLE = lazy(ForgeRegistries.ITEMS, "weathered_copper_apple");
    public static Supplier<Item> OXIDIZED_COPPER_APPLE = lazy(ForgeRegistries.ITEMS, "oxidized_copper_apple");
    public static Supplier<Item> WAXED_COPPER_APPLE = lazy(ForgeRegistries.ITEMS, "waxed_copper_apple");
    public static Supplier<Item> WAXED_EXPOSED_COPPER_APPLE = lazy(ForgeRegistries.ITEMS, "waxed_exposed_copper_apple");
    public static Supplier<Item> WAXED_WEATHERED_COPPER_APPLE = lazy(ForgeRegistries.ITEMS, "waxed_weathered_copper_apple");
    public static Supplier<Item> WAXED_OXIDIZED_COPPER_APPLE = lazy(ForgeRegistries.ITEMS, "waxed_oxidized_copper_apple");
    public static Supplier<Item> ENDER_PEARL_APPLE = lazy(ForgeRegistries.ITEMS, "ender_pearl_apple");
    public static Supplier<Item> MOON_APPLE = lazy(ForgeRegistries.ITEMS, "moon_apple");
    public static Supplier<Item> ORCHARD_APPLE = lazy(ForgeRegistries.ITEMS, "orchard_apple");
    public static Supplier<Item> ECHO_APPLE = lazy(ForgeRegistries.ITEMS, "echo_apple");
    public static Supplier<Item> REWIND_APPLE = lazy(ForgeRegistries.ITEMS, "rewind_apple");
    public static Supplier<Item> APPLE_BOMB = lazy(ForgeRegistries.ITEMS, "apple_bomb");
    public static Supplier<Item> COAL_APPLE = lazy(ForgeRegistries.ITEMS, "coal_apple");
    public static Supplier<Item> TNT_APPLE = lazy(ForgeRegistries.ITEMS, "tnt_apple");
    public static Supplier<Item> NUCLEAR_APPLE = lazy(ForgeRegistries.ITEMS, "nuclear_apple");
    public static Supplier<Item> WITHER_APPLE = lazy(ForgeRegistries.ITEMS, "wither_apple");
    public static Supplier<Item> HONEY_APPLE = lazy(ForgeRegistries.ITEMS, "honey_apple");
    public static Supplier<Item> DRAGON_APPLE = lazy(ForgeRegistries.ITEMS, "dragon_apple");
    public static Supplier<Item> NETHER_STAR_APPLE = lazy(ForgeRegistries.ITEMS, "nether_star_apple");
    public static Supplier<Item> DIRT_APPLE = lazy(ForgeRegistries.ITEMS, "dirt_apple");
    public static Supplier<Item> TOTEM_APPLE = lazy(ForgeRegistries.ITEMS, "totem_apple");
    public static Supplier<Item> QUANTUM_APPLE = lazy(ForgeRegistries.ITEMS, "quantum_apple");
    public static Supplier<Item> VOID_APPLE = lazy(ForgeRegistries.ITEMS, "void_apple");
    public static Supplier<Item> TIME_FREEZE_APPLE = lazy(ForgeRegistries.ITEMS, "time_freeze_apple");
    public static Supplier<Item> MAGNET_APPLE = lazy(ForgeRegistries.ITEMS, "magnet_apple");
    public static Supplier<Item> LONGEVITY_APPLE = lazy(ForgeRegistries.ITEMS, "longevity_apple");
    public static Supplier<Item> PRISM_APPLE = lazy(ForgeRegistries.ITEMS, "prism_apple");
    public static Supplier<Item> RAINBOW_APPLE = lazy(ForgeRegistries.ITEMS, "rainbow_apple");
    public static Supplier<Item> ENCHANTED_RAINBOW_APPLE = lazy(ForgeRegistries.ITEMS, "enchanted_rainbow_apple");
    public static Supplier<Item> BLACK_HOLE_APPLE = lazy(ForgeRegistries.ITEMS, "black_hole_apple");
    public static Supplier<Item> SPONGE_APPLE = lazy(ForgeRegistries.ITEMS, "sponge_apple");
    public static Supplier<Item> MAGMA_APPLE = lazy(ForgeRegistries.ITEMS, "magma_apple");
    public static Supplier<Item> AMBER_APPLE = lazy(ForgeRegistries.ITEMS, "amber_apple");
    public static Supplier<Item> COMPRESSED_APPLE = lazy(ForgeRegistries.ITEMS, "compressed_apple");
    public static Supplier<Item> APPLE_CORE = lazy(ForgeRegistries.ITEMS, "apple_core");
    public static Supplier<Item> BANANA = lazy(ForgeRegistries.ITEMS, "banana");
    public static Supplier<Item> CUP_ITEM = lazy(ForgeRegistries.ITEMS, "cup");
    public static Supplier<Item> SHAKE_ITEM = lazy(ForgeRegistries.ITEMS, "shake");
    public static Supplier<Item> SHAKE_BOOK = lazy(ForgeRegistries.ITEMS, "shake_book");

    // -- Blocks -----------------------------------------------------------------
    public static Supplier<Block> MIXER             = lazy(ForgeRegistries.BLOCKS, "mixer");
    public static Supplier<Item>  MIXER_ITEM        = lazy(ForgeRegistries.ITEMS, "mixer");
    public static Supplier<Block> PUDDLE            = lazy(ForgeRegistries.BLOCKS, "puddle");
    public static Supplier<Block> BANANA_PEEL       = lazy(ForgeRegistries.BLOCKS, "banana_peel");
    public static Supplier<Block> COOLED_LAVA = lazy(ForgeRegistries.BLOCKS, "cooled_lava");
    public static Supplier<Item>  BANANA_PEEL_ITEM  = lazy(ForgeRegistries.ITEMS, "banana_peel");

    private static <T extends IForgeRegistryEntry<T>> Supplier<T> lazy(IForgeRegistry<T> registry, String name) {
        return new Supplier<T>() {
            private T cached;

            @Override
            public T get() {
                if (cached == null) cached = registry.getValue(new ResourceLocation(ultimate_apple_mod.MOD_ID, name));
                return cached;
            }
        };
    }

    private ModRegistries() {}
}
