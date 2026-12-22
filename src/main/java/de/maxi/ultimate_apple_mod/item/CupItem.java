package de.maxi.ultimate_apple_mod.item;

import net.minecraft.item.Item;

/** Empty cup, placed in the cup slot of the Mixer. Crafted from 5 glass in a U-shape. */
public class CupItem extends Item {
    public CupItem() {
        UamItem.setup(this, "cup", 16);
    }
}
