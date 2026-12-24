package de.maxi.ultimate_apple_mod;

import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.NonNullList;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.Supplier;

/** The creative tab, with everything of the mod in a fixed order. */
public final class ModTab extends CreativeTabs {
    public static final ModTab TAB = new ModTab();

    private ModTab() {
        super(ultimate_apple_mod.MOD_ID + ".ultimate_tab");
    }

    @Override
    public ItemStack createIcon() {
        return new ItemStack(ModRegistries.DIAMOND_APPLE.get());
    }

    @Override
    public void displayAllRelevantItems(NonNullList<ItemStack> list) {
        list.addAll(items());
    }

    /** Everything in the tab, in this order. */
    public static List<ItemStack> items() {
        List<ItemStack> items = new ArrayList<>();
        List<Supplier<Item>> all = Arrays.asList(
            ModRegistries.LAPISLAZULI_APPLE, ModRegistries.COAL_APPLE, ModRegistries.COPPER_APPLE,
            ModRegistries.EXPOSED_COPPER_APPLE, ModRegistries.WEATHERED_COPPER_APPLE,
            ModRegistries.OXIDIZED_COPPER_APPLE, ModRegistries.WAXED_COPPER_APPLE,
            ModRegistries.WAXED_EXPOSED_COPPER_APPLE, ModRegistries.WAXED_WEATHERED_COPPER_APPLE,
            ModRegistries.WAXED_OXIDIZED_COPPER_APPLE, ModRegistries.REDSTONE_APPLE, ModRegistries.IRON_APPLE,
            ModRegistries.DIAMOND_APPLE, ModRegistries.NETHERITE_APPLE, ModRegistries.EMERALD_APPLE,
            ModRegistries.ROTTEN_APPLE, ModRegistries.ROASTED_APPLE, ModRegistries.BAKED_APPLE,
            ModRegistries.BURNT_APPLE, ModRegistries.BIRNE, ModRegistries.BLAZE_APPLE, ModRegistries.ENDER_PEARL_APPLE,
            ModRegistries.MOON_APPLE, ModRegistries.ORCHARD_APPLE, ModRegistries.ECHO_APPLE, ModRegistries.REWIND_APPLE,
            ModRegistries.APPLE_BOMB, ModRegistries.TNT_APPLE, ModRegistries.NUCLEAR_APPLE, ModRegistries.WITHER_APPLE,
            ModRegistries.HONEY_APPLE, ModRegistries.DRAGON_APPLE, ModRegistries.NETHER_STAR_APPLE,
            ModRegistries.DIRT_APPLE, ModRegistries.TOTEM_APPLE, ModRegistries.QUANTUM_APPLE, ModRegistries.VOID_APPLE,
            ModRegistries.TIME_FREEZE_APPLE, ModRegistries.MAGNET_APPLE, ModRegistries.LONGEVITY_APPLE, ModRegistries.PRISM_APPLE,
            ModRegistries.RAINBOW_APPLE, ModRegistries.ENCHANTED_RAINBOW_APPLE, ModRegistries.BLACK_HOLE_APPLE,
            ModRegistries.SPONGE_APPLE, ModRegistries.MAGMA_APPLE, ModRegistries.AMBER_APPLE, ModRegistries.COMPRESSED_APPLE,
            ModRegistries.BANANA, ModRegistries.BANANA_PEEL_ITEM, ModRegistries.CUP_ITEM, ModRegistries.SHAKE_ITEM,
            ModRegistries.MIXER_ITEM, ModRegistries.SHAKE_BOOK);
        for (Supplier<Item> item : all) items.add(new ItemStack(item.get()));
        return items;
    }
}
