package de.maxi.ultimate_apple_mod.item;

import de.maxi.ultimate_apple_mod.ModTab;
import net.minecraft.client.resources.I18n;
import net.minecraft.item.Item;
import net.minecraft.util.text.TextFormatting;

/** Small helpers for the plain items of the mod. */
public final class UamItem {
    public static <T extends Item> T setup(T item, String name, int stack) {
        item.setRegistryName(name);
        item.setTranslationKey("ultimate_apple_mod." + name);
        item.setCreativeTab(ModTab.TAB);
        item.setMaxStackSize(stack);
        return item;
    }

    /** A translated line for a tooltip, optionally coloured. Client only. */
    public static String tr(TextFormatting color, String key, Object... args) {
        return (color == null ? "" : color.toString()) + I18n.format(key, args);
    }

    private UamItem() {}
}
