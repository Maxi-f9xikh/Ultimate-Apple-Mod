package de.maxi.ultimate_apple_mod.item;

import de.maxi.ultimate_apple_mod.block.MixerRecipes;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.MathHelper;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.Map;

/**
 * The colours of a shake: every ingredient has a colour, the brighter one lies on top.
 * The two colours are stored in the shake and tint the item, the jar of the Mixer and the Mixer window.
 */
public final class ShakeColors {
    public static final String TOP    = "liquidTop";
    public static final String BOTTOM = "liquidBottom";
    public static final int DEFAULT_TOP    = 0xA0D737;
    public static final int DEFAULT_BOTTOM = 0x78B928;

    /** White with a mark above the 24 bits: this layer shows all colours of the rainbow. White is always on top. */
    private static final int RAINBOW           = 0x1FFFFFF;
    private static final int ENCHANTED_RAINBOW = 0x2FFFFFF;

    private static final Map<String, Integer> COLORS = new HashMap<>();

    static {
        // Vanilla apples
        COLORS.put("minecraft:apple",                  0xE8524A);
        COLORS.put("minecraft:golden_apple",           0xF4C430);
        COLORS.put("minecraft:enchanted_golden_apple", 0xF7A8E8);
        // Ores and metals
        put("coal_apple",        0x302927);
        put("iron_apple",        0xD5D8D9);
        put("lapislazuli_apple", 0x3A62DC);
        put("redstone_apple",    0xE31B0C);
        put("emerald_apple",     0x2FBF4E);
        put("diamond_apple",     0x62DFE8);
        put("netherite_apple",   0x54464C);
        put("copper_apple",           0xE08352);
        put("exposed_copper_apple",   0xCDA089);
        put("weathered_copper_apple", 0x78A878);
        put("oxidized_copper_apple",  0x4EB29C);
        put("waxed_copper_apple",           0xE08352);
        put("waxed_exposed_copper_apple",   0xCDA089);
        put("waxed_weathered_copper_apple", 0x78A878);
        put("waxed_oxidized_copper_apple",  0x4EB29C);
        // Food
        put("baked_apple",   0xF0A43A);
        put("roasted_apple", 0x9A5228);
        put("burnt_apple",   0x43271C);
        put("rotten_apple",  0x7D8748);
        put("dirt_apple",    0x8A6440);
        put("honey_apple",   0xEC9208);
        put("pear_apple",    0xC9D64C);
        put("banana",        0xF6DC6E);
        // Magic
        put("blaze_apple",       0xFF8C1A);
        put("ender_pearl_apple", 0x1F7D6A);
        put("moon_apple",        0xD3C8BF);
        put("orchard_apple",     0xF78FBD);
        put("rewind_apple",      0x5A5CE0);
        put("wither_apple",      0x55307C);
        put("dragon_apple",      0xA236DC);
        put("nether_star_apple", 0xFFF0A8);
        put("totem_apple",       0xD2AC34);
        put("quantum_apple",     0xE0509C);
        put("void_apple",        0x451068);
        put("time_freeze_apple", 0x9FD2F6);
        put("magnet_apple",      0xB8323E);
        put("longevity_apple",   0xA9C22C);
        put("prism_apple",       0x66CDB6);
        put("amber_apple",       0xE8920E);
        put("compressed_apple",  0xC98A8E);
        put("sponge_apple",      0xD6CE4C);
        put("magma_apple",       0xF2761E);
        put("rainbow_apple",           RAINBOW);
        put("enchanted_rainbow_apple", ENCHANTED_RAINBOW);
        // Explosives
        put("apple_bomb", 0x565656);
        put("tnt_apple",  0xD0302A);
    }

    private static void put(String apple, int color) {
        COLORS.put("ultimate_apple_mod:" + apple, color);
    }

    /** The colour of an ingredient, null if it has none. */
    @Nullable
    public static Integer of(ItemStack ingredient) {
        ResourceLocation key = MixerRecipes.key(ingredient);
        return key == null ? null : COLORS.get(key.toString());
    }

    /** Stores the two colours of the shake made of these two ingredients. */
    public static void store(NBTTagCompound shakeTag, ItemStack first, ItemStack second) {
        Integer a = of(first);
        Integer b = of(second);
        if (a == null || b == null) return;
        boolean firstOnTop = brightness(a) > brightness(b) || (brightness(a) == brightness(b) && a > b);
        shakeTag.setInteger(TOP,    firstOnTop ? a : b);
        shakeTag.setInteger(BOTTOM, firstOnTop ? b : a);
    }

    public static boolean isRainbow(int color) {
        return color >>> 24 != 0;
    }

    /** The colour to tint a layer with. A rainbow has all colours in its texture, white leaves them as they are. */
    public static int plain(int color) {
        return color & 0xFFFFFF;
    }

    /** Colour of a rainbow at a place, 0 to 1 is once through all colours. */
    public static int rainbow(float place) {
        return MathHelper.hsvToRGB(place - MathHelper.floor(place), 0.62f, 1) & 0xFFFFFF;
    }

    /** For the item model: 0 = normal shake, 0.5 = the upper layer is a rainbow, 1 = both are. */
    public static float rainbowLayers(ItemStack shake) {
        NBTTagCompound tag = shake.getTagCompound();
        return !isRainbow(top(tag)) ? 0 : isRainbow(bottom(tag)) ? 1 : 0.5f;
    }

    public static int top(@Nullable NBTTagCompound shakeTag) {
        return shakeTag != null && shakeTag.hasKey(TOP) ? shakeTag.getInteger(TOP) : DEFAULT_TOP;
    }

    public static int bottom(@Nullable NBTTagCompound shakeTag) {
        return shakeTag != null && shakeTag.hasKey(BOTTOM) ? shakeTag.getInteger(BOTTOM) : DEFAULT_BOTTOM;
    }

    /** Tint of the shake item: layer 1 = foam, 2 = upper colour, 3 = lower colour. */
    public static int itemTint(ItemStack shake, int layer) {
        if (layer < 1 || layer > 3) return -1;
        NBTTagCompound tag = shake.getTagCompound();
        int top = plain(top(tag));
        int bottom = plain(bottom(tag));
        int color;
        switch (layer) {
            case 1:  color = foam(top, bottom); break;
            case 2:  color = top; break;
            default: color = bottom;
        }
        return 0xFF000000 | color;
    }

    /** Foam: the mix of both colours, much lighter. */
    public static int foam(int top, int bottom) {
        return mix(mix(top, bottom, 0.5f), 0xFFFFFF, 0.62f);
    }

    private static int brightness(int color) {
        return (color >> 16 & 255) * 3 + (color >> 8 & 255) * 6 + (color & 255);
    }

    private static int mix(int a, int b, float part) {
        int result = 0;
        for (int shift = 0; shift <= 16; shift += 8) {
            int from = a >> shift & 255;
            int to   = b >> shift & 255;
            result |= Math.round(from + (to - from) * part) << shift;
        }
        return result;
    }

    private ShakeColors() {}
}
