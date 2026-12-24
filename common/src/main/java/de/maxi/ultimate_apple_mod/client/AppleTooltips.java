package de.maxi.ultimate_apple_mod.client;

import net.minecraft.network.chat.TextComponent;
import net.minecraft.network.chat.TranslatableComponent;
import de.maxi.ultimate_apple_mod.event.DecayHelper;
import de.maxi.ultimate_apple_mod.item.RainbowAppleItem;
import de.maxi.ultimate_apple_mod.ultimate_apple_mod;
import de.maxi.ultimate_apple_mod.util.EffectText;
import net.minecraft.world.effect.MobEffectInstance;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.Registry;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/**
 * Tooltip additions, called by the tooltip event of each loader:
 *  1. Countdown until a vanilla apple rots.
 *  2. Items of this mod: a hint while Shift is up; with Shift held the item's own
 *     description plus the effects of the food.
 */
@Environment(EnvType.CLIENT)
public final class AppleTooltips {

    private static final String KEY = "tooltip.ultimate_apple_mod.";

    public static void add(ItemStack stack, List<Component> lines) {
        addDecayCountdown(stack, lines);

        ResourceLocation id = Registry.ITEM.getKey(stack.getItem());
        if (!id.getNamespace().equals(ultimate_apple_mod.MOD_ID)) return;
        // Shakes always show everything, a cup needs no explanation
        if (id.getPath().equals("shake") || id.getPath().equals("cup")) return;

        if (!Screen.hasShiftDown()) {
            // The content of an Apple Core is always shown
            int keep = id.getPath().equals("apple_core") ? 2 : 1;
            while (lines.size() > keep) lines.remove(keep);
            lines.add(new TranslatableComponent(KEY + "hold_shift",
                new TextComponent("Shift").withStyle(ChatFormatting.YELLOW)).withStyle(ChatFormatting.GRAY));
        } else if (id.getPath().equals("mixer")) {
            for (int i = 1; i <= 5; i++) {
                lines.add(new TranslatableComponent(KEY + "mixer.line" + i)
                    .withStyle(i <= 3 ? ChatFormatting.GRAY : ChatFormatting.DARK_GREEN));
            }
        } else {
            addDescription(id.getPath(), lines);
            addFoodEffects(stack, lines);
            if (RainbowAppleItem.isIngredient(stack.getItem())) {
                lines.add(new TranslatableComponent(KEY + "rainbow_apple.ingredient").withStyle(ChatFormatting.LIGHT_PURPLE));
            }
        }
    }

    /** Lines of the items that have no tooltip of their own. */
    private static void addDescription(String item, List<Component> lines) {
        int count = item.equals("magnet_apple") ? 3 : item.equals("banana") || item.equals("banana_peel") || item.equals("shake_book") ? 2 : 0;
        if (item.equals("sponge_apple") || item.equals("magma_apple")) count = 2;
        for (int i = 1; i <= count; i++) {
            lines.add(new TranslatableComponent(KEY + item + ".line" + i)
                .withStyle(i == 1 ? ChatFormatting.GOLD : ChatFormatting.GRAY));
        }
    }

    private static void addFoodEffects(ItemStack stack, List<Component> lines) {
        FoodProperties food = stack.getItem().getFoodProperties();
        if (food == null || food.getEffects().isEmpty()) return;
        lines.add(new TranslatableComponent(KEY + "shake.effects").withStyle(ChatFormatting.GOLD));
        for (com.mojang.datafixers.util.Pair<MobEffectInstance, Float> possible : food.getEffects()) {
            MobEffectInstance effect = possible.getFirst();
            lines.add(EffectText.line(effect.getEffect(), effect.getAmplifier(), effect.getDuration()));
        }
    }

    private static void addDecayCountdown(ItemStack stack, List<Component> lines) {
        long threshold = DecayHelper.getDecayThreshold(stack.getItem());
        Minecraft mc = Minecraft.getInstance();
        if (threshold == 0 || mc.level == null) return;
        CompoundTag tag = stack.getTag();
        if (tag == null || !tag.contains(DecayHelper.DECAY_TAG)) return;

        long remaining = threshold - (mc.level.getGameTime() - tag.getLong(DecayHelper.DECAY_TAG));
        if (remaining <= 0) {
            lines.add(new TranslatableComponent(KEY + "decay.soon").withStyle(ChatFormatting.RED));
            return;
        }
        long minute = 20L * 60;
        ChatFormatting color = remaining > 15 * minute ? ChatFormatting.GREEN
            : remaining > 5 * minute ? ChatFormatting.YELLOW
            : remaining > minute ? ChatFormatting.GOLD : ChatFormatting.RED;
        lines.add(new TranslatableComponent(KEY + "decay.time", EffectText.time(remaining)).withStyle(color));
    }

    private AppleTooltips() {}
}
