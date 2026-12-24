package de.maxi.ultimate_apple_mod.item;

import de.maxi.ultimate_apple_mod.util.NbtCompat;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;

/**
 * Colours of the two layers in a shake. The glass always looks the same; the
 * Mixer stores one colour per ingredient in the shake's tag, the lighter one on
 * top. Item model layers: 0 glass, 1 foam, 2 upper liquid, 3 lower liquid.
 */
public final class ShakeColors {

    public static final String TOP    = "liquidTop";
    public static final String BOTTOM = "liquidBottom";

    /** Classic green for shakes without stored colours (creative tab, older worlds). */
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
        put("amber_apple",       0xE8920E);
        put("compressed_apple",  0xC98A8E);
        put("time_freeze_apple", 0x9FD2F6);
        put("magnet_apple",      0xB8323E);
        put("sponge_apple",      0xD6CE4C);
        put("magma_apple",       0xF2761E);
        put("longevity_apple",   0xA9C22C);
        put("prism_apple",       0x66CDB6);
        put("rainbow_apple",           RAINBOW);
        put("enchanted_rainbow_apple", ENCHANTED_RAINBOW);
        // Explosives
        put("apple_bomb", 0x565656);
        put("tnt_apple",  0xD0302A);
    }

    private static void put(String apple, int color) {
        COLORS.put("ultimate_apple_mod:" + apple, color);
    }

    /** Colour of one ingredient, or null if none is defined. */
    @Nullable
    public static Integer of(ItemStack ingredient) {
        return COLORS.get(BuiltInRegistries.ITEM.getKey(ingredient.getItem()).toString());
    }

    /** Stores the colours of both ingredients; their order in the Mixer does not matter. */
    public static void store(CompoundTag shakeTag, ItemStack first, ItemStack second) {
        Integer a = of(first);
        Integer b = of(second);
        if (a == null || b == null) return;
        boolean firstOnTop = brightness(a) > brightness(b) || (brightness(a) == brightness(b) && a > b);
        shakeTag.putInt(TOP,    firstOnTop ? a : b);
        shakeTag.putInt(BOTTOM, firstOnTop ? b : a);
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
        return Mth.hsvToRgb(Mth.frac(place), 0.62f, 1) & 0xFFFFFF;
    }

    /** For the item model: 0 = normal shake, 0.5 = the upper layer is a rainbow, 1 = both are. */
    public static float rainbowLayers(ItemStack shake) {
        CompoundTag tag = NbtCompat.getTag(shake);
        return !isRainbow(top(tag)) ? 0 : isRainbow(bottom(tag)) ? 1 : 0.5f;
    }

    public static int top(@Nullable CompoundTag shakeTag) {
        return shakeTag != null && shakeTag.contains(TOP) ? shakeTag.getInt(TOP) : DEFAULT_TOP;
    }

    public static int bottom(@Nullable CompoundTag shakeTag) {
        return shakeTag != null && shakeTag.contains(BOTTOM) ? shakeTag.getInt(BOTTOM) : DEFAULT_BOTTOM;
    }

    /** Tint (ARGB) for a layer of the shake item model, -1 = leave the texture as it is. */
    public static int itemTint(ItemStack shake, int layer) {
        if (layer < 1 || layer > 3) return -1;
        CompoundTag tag = NbtCompat.getTag(shake);
        int top = plain(top(tag));
        int bottom = plain(bottom(tag));
        int color = switch (layer) {
            case 1  -> foam(top, bottom);
            case 2  -> top;
            default -> bottom;
        };
        return 0xFF000000 | color;
    }

    /** Both colours, whipped up. */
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
