package de.maxi.ultimate_apple_mod.item;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;

/**
 * Empty cup — placed in the Mixer's cup slot to start mixing.
 * Crafted from 5 glass in a U-shape.
 */
public class CupItem extends Item {

    public CupItem(ResourceLocation id) {
        super(new AppleProperties(id).stacksTo(16));
    }
}
