package de.maxi.ultimate_apple_mod.item;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.component.Consumables;

/** Item properties with the item's id, which the game has required since 1.21.2. */
public class AppleProperties extends Item.Properties {

    public AppleProperties(ResourceLocation id) {
        setId(ResourceKey.create(Registries.ITEM, id));
    }

    public Item.Properties food(AppleFood food) {
        return food(food.food(), food.consumable(Consumables.defaultFood()));
    }

    public Item.Properties drink(AppleFood food) {
        return food(food.food(), food.consumable(Consumables.defaultDrink()));
    }
}
