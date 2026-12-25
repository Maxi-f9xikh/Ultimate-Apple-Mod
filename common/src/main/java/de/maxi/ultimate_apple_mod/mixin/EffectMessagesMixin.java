package de.maxi.ultimate_apple_mod.mixin;

import de.maxi.ultimate_apple_mod.config.ModOption;
import net.minecraft.client.gui.Gui;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TranslatableComponent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

/** Setting "Short messages": hides what an apple just did. Hints why something does not work always stay. */
@Mixin(Gui.class)
public class EffectMessagesMixin {

    @Unique private static final String UAM_PREFIX = "message.ultimate_apple_mod.";
    @Unique private static final Set<String> UAM_SHORT = new HashSet<>(Arrays.asList(
        "lifesteal_heal", "dragon_breath_remaining", "dragon_charges_added", "wither_curse_applied",
        "totem_apple_triggered", "rewind", "echo_set", "echo_return",
        "copper_apple.stage1", "copper_apple.stage2", "copper_apple.stage3", "new_shake"));

    @Inject(method = "setOverlayMessage", at = @At("HEAD"), cancellable = true)
    private void uam_hide(Component message, boolean animate, CallbackInfo ci) {
        if (ModOption.EFFECT_MESSAGES.isOn() || !(message instanceof TranslatableComponent)) return;
        String key = ((TranslatableComponent) message).getKey();
        if (key.startsWith(UAM_PREFIX) && UAM_SHORT.contains(key.substring(UAM_PREFIX.length()))) {
            ci.cancel();
        }
    }
}
