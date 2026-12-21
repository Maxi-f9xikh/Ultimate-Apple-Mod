package de.maxi.ultimate_apple_mod.util;

import net.minecraft.network.chat.TextComponent;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.effect.MobEffect;

/** Tooltip line for one effect, e.g. "  Speed II (1:30)". */
public final class EffectText {

    public static Component line(MobEffect effect, int amplifier, int ticks) {
        MutableComponent line = new TextComponent("  ").withStyle(ChatFormatting.GRAY)
            .append(effect.getDisplayName());
        if (amplifier > 0) line.append(" " + roman(amplifier + 1));
        return line.append(new TextComponent(" (" + time(ticks) + ")").withStyle(ChatFormatting.DARK_GRAY));
    }

    /** Minutes and seconds like on vanilla potions, e.g. "1:30". */
    public static String time(long ticks) {
        long seconds = ticks / 20;
        return String.format("%d:%02d", seconds / 60, seconds % 60);
    }

    private static String roman(int n) {
        switch (n) {
            case 2:  return "II";   case 3: return "III"; case 4: return "IV";
            case 5:  return "V";    case 6: return "VI";  case 7: return "VII";
            case 8:  return "VIII"; case 9: return "IX";  case 10: return "X";
            default: return String.valueOf(n);
        }
    }

    private EffectText() {}
}
