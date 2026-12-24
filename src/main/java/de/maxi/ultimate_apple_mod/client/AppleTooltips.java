package de.maxi.ultimate_apple_mod.client;

import de.maxi.ultimate_apple_mod.DecayHelper;
import de.maxi.ultimate_apple_mod.item.AppleFood;
import de.maxi.ultimate_apple_mod.item.RainbowAppleItem;
import de.maxi.ultimate_apple_mod.ultimate_apple_mod;
import de.maxi.ultimate_apple_mod.util.EffectText;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.resources.I18n;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.text.TextFormatting;

import java.util.List;

/** The common tooltip logic: details only while Shift is held, food effects, decay countdown. */
public final class AppleTooltips {
    private static final String KEY = "tooltip.ultimate_apple_mod.";

    public static void add(ItemStack stack, List<String> lines) {
        addDecayCountdown(stack, lines);
        ResourceLocation id = stack.getItem().getRegistryName();
        if (id == null || !id.getNamespace().equals(ultimate_apple_mod.MOD_ID)) return;
        String path = id.getPath();
        if (path.equals("shake") || path.equals("cup")) return;
        if (!GuiScreen.isShiftKeyDown()) {
            int keep = path.equals("apple_core") ? 2 : 1; // what is in the core is always shown
            while (lines.size() > keep) lines.remove(keep);
            lines.add(TextFormatting.GRAY + I18n.format(KEY + "hold_shift", TextFormatting.YELLOW + "Shift" + TextFormatting.GRAY));
        } else if (path.equals("mixer")) {
            for (int i = 1; i <= 5; i++) lines.add((i <= 3 ? TextFormatting.GRAY : TextFormatting.DARK_GREEN) + I18n.format(KEY + "mixer.line" + i));
        } else {
            int count = path.equals("magnet_apple") ? 3 : path.equals("banana") || path.equals("banana_peel") || path.equals("shake_book")
                || path.equals("sponge_apple") || path.equals("magma_apple") ? 2 : 0;
            for (int i = 1; i <= count; i++) {
                lines.add((i == 1 ? TextFormatting.GOLD : TextFormatting.GRAY) + I18n.format(KEY + path + ".line" + i));
            }
            if (stack.getItem() instanceof AppleFood) {
                List<PotionEffect> effects = ((AppleFood) stack.getItem()).effects();
                if (!effects.isEmpty()) {
                    lines.add(TextFormatting.GOLD + I18n.format(KEY + "shake.effects"));
                    for (PotionEffect e : effects) lines.add(EffectText.line(e.getPotion(), e.getAmplifier(), e.getDuration()));
                }
            }
            if (RainbowAppleItem.isIngredient(stack.getItem())) {
                lines.add(TextFormatting.LIGHT_PURPLE + I18n.format(KEY + "rainbow_apple.ingredient"));
            }
        }
    }

    private static void addDecayCountdown(ItemStack stack, List<String> lines) {
        long threshold = DecayHelper.getDecayThreshold(stack);
        Minecraft mc = Minecraft.getMinecraft();
        if (threshold == 0 || mc.world == null) return;
        NBTTagCompound tag = stack.getTagCompound();
        if (tag == null || !tag.hasKey(DecayHelper.DECAY_TAG)) return;
        long remaining = threshold - (mc.world.getTotalWorldTime() - tag.getLong(DecayHelper.DECAY_TAG));
        if (remaining <= 0) {
            lines.add(TextFormatting.RED + I18n.format(KEY + "decay.soon"));
            return;
        }
        long minute = 20L * 60;
        TextFormatting color = remaining > 15 * minute ? TextFormatting.GREEN
            : remaining > 5 * minute ? TextFormatting.YELLOW
            : remaining > minute ? TextFormatting.GOLD : TextFormatting.RED;
        lines.add(color + I18n.format(KEY + "decay.time", EffectText.time(remaining)));
    }

    private AppleTooltips() {}
}
