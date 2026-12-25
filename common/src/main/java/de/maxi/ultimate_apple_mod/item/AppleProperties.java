package de.maxi.ultimate_apple_mod.item;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.component.Consumables;
import net.minecraft.world.level.storage.loot.providers.number.ints.ContextIntProviders;
import java.util.Set;

/** Item properties with the item's id, which the game has required since 1.21.2. */
public class AppleProperties extends Item.Properties {

    /** Composter chance 30 % (26.3: the composter reads the item component "compostable"). */
    private static final Set<String> COMPOST_LOW = Set.of(
        "rotten_apple", "burnt_apple", "dirt_apple", "tnt_apple", "coal_apple", "banana_peel");

    /** Composter chance 65 %. */
    private static final Set<String> COMPOST_MEDIUM = Set.of(
        "amber_apple", "sponge_apple", "magma_apple", "compressed_apple",
        "baked_apple", "roasted_apple", "pear_apple", "banana", "blaze_apple", "honey_apple", "moon_apple",
        "iron_apple", "copper_apple", "exposed_copper_apple", "weathered_copper_apple", "oxidized_copper_apple",
        "waxed_copper_apple", "waxed_exposed_copper_apple", "waxed_weathered_copper_apple",
        "waxed_oxidized_copper_apple", "lapislazuli_apple", "redstone_apple", "emerald_apple", "diamond_apple",
        "netherite_apple", "prism_apple", "rainbow_apple", "enchanted_rainbow_apple", "magnet_apple", "time_freeze_apple", "void_apple", "ender_pearl_apple", "echo_apple",
        "rewind_apple", "longevity_apple", "quantum_apple", "wither_apple", "dragon_apple", "totem_apple");

    public AppleProperties(Identifier id) {
        setId(ResourceKey.create(Registries.ITEM, id));
        String name = id.getPath();
        if (COMPOST_LOW.contains(name)) compostable(ContextIntProviders.COMPOSTABLE_LOW);
        else if (COMPOST_MEDIUM.contains(name)) compostable(ContextIntProviders.COMPOSTABLE_MEDIUM);
        else if (name.equals("orchard_apple")) compostable(ContextIntProviders.COMPOSTABLE_MEDIUM_HIGH);
    }

    public Item.Properties food(AppleFood food) {
        return food(food.food(), food.consumable(Consumables.defaultFood()));
    }

    public Item.Properties drink(AppleFood food) {
        return food(food.food(), food.consumable(Consumables.defaultDrink()));
    }
}
