package de.maxi.ultimate_apple_mod.item;

import de.maxi.ultimate_apple_mod.ModRegistries;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;

import org.jetbrains.annotations.Nullable;
import java.util.List;
import java.util.function.Consumer;

/**
 * Eating this apple grants the "Totem Protection" effect for an extremely long
 * duration (10 in-game days ≈ ~3.3 real hours at 20 TPS).
 *
 * When the player would die while carrying this effect, PlayerEffectEventHandler
 * cancels the death, removes the effect, and plays the vanilla totem animation.
 * Because the effect is persisted in the player's NBT, it survives server restarts.
 */
public class TotemAppleItem extends Item {

    /** 10 in-game days × 24000 ticks/day = 240 000 ticks ≈ 3.3 real hours. */
    public static final int PROTECTION_DURATION = 24_000 * 10;

    public TotemAppleItem(ResourceLocation id) {
        super(new AppleProperties(id)
            .food(new AppleFood()
                .nutrition(4)
                .saturationModifier(0.5f)
                .alwaysEdible())
            .stacksTo(1));   // like Totem of Undying — one at a time
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        ItemStack result = super.finishUsingItem(stack, level, entity);
        if (!level.isClientSide() && entity instanceof Player player) {
            // Eating another Totem Apple while already protected resets the timer.
            player.removeEffect(ModRegistries.TOTEM_PROTECTION.get());
            player.addEffect(new MobEffectInstance(
                ModRegistries.TOTEM_PROTECTION.get(),
                PROTECTION_DURATION, 0,
                false,   // not ambient
                false,   // no particles
                true     // show icon so the player knows they are protected
            ));
        }
        return result;
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, TooltipDisplay display,
                                Consumer<Component> components, TooltipFlag flag) {
        components.accept(Component.translatable("tooltip.ultimate_apple_mod.totem_apple.line1")
            .withStyle(ChatFormatting.GOLD));
        components.accept(Component.translatable("tooltip.ultimate_apple_mod.totem_apple.line2")
            .withStyle(ChatFormatting.GRAY));
    }
}
