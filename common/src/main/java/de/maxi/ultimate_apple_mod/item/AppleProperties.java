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

    public AppleProperties(Identifier id) {
        setId(ResourceKey.create(Registries.ITEM, id));
    }

    public Item.Properties food(AppleFood food) {
        return food(food.food(), food.consumable(Consumables.defaultFood()));
    }

    public Item.Properties drink(AppleFood food) {
        return food(food.food(), food.consumable(Consumables.defaultDrink()));
    }
}
