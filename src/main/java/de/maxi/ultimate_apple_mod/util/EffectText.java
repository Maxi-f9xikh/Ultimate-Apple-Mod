package de.maxi.ultimate_apple_mod.util;

import net.minecraft.client.resources.I18n;
import net.minecraft.potion.Potion;
import net.minecraft.util.text.TextFormatting;

/** One line of a tooltip for an effect: name, level and duration. Client only. */
public final class EffectText {
    public static String line(Potion effect, int amplifier, int ticks) {
        String line = TextFormatting.GRAY + "  " + I18n.format(effect.getName());
        if (amplifier > 0) line += " " + roman(amplifier + 1);
        return line + TextFormatting.DARK_GRAY + " (" + time(ticks) + ")";
    }

    public static String time(long ticks) {
        long seconds = ticks / 20;
        return String.format("%d:%02d", seconds / 60, seconds % 60);
    }

    private static String roman(int n) {
        switch (n) {
            case 2:  return "II";
            case 3:  return "III";
            case 4:  return "IV";
            case 5:  return "V";
            case 6:  return "VI";
            case 7:  return "VII";
            case 8:  return "VIII";
            case 9:  return "IX";
            case 10: return "X";
            default: return String.valueOf(n);
        }
    }

    private EffectText() {}
}
