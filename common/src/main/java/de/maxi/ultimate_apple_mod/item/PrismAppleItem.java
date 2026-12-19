package de.maxi.ultimate_apple_mod.item;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;

import org.jetbrains.annotations.Nullable;
import java.util.List;
import java.util.function.Consumer;

/**
 * Prism Apple — forged from the depths of the ocean monument.
 *
 * Grants Water Breathing + Dolphin's Grace + Speed II for 5 minutes,
 * making the player noticeably faster than a boat underwater.
 *
 * Obtainable by crafting (8 Prismarine Shards + 1 Golden Apple) or as
 * a rare drop from Drowned (5 %) and Elder Guardians (15 %).
 */
public class PrismAppleItem extends Item {

    public PrismAppleItem(ResourceLocation id) {
        super(new AppleProperties(id)
            .food(new AppleFood()
                .nutrition(6)
                .saturationModifier(0.8f)
                .alwaysEdible()
                .effect(new MobEffectInstance(MobEffects.WATER_BREATHING, 20 * 300, 0), 1.0f) // 5 min
                .effect(new MobEffectInstance(MobEffects.DOLPHINS_GRACE,  20 * 300, 0), 1.0f) // 5 min
                .effect(new MobEffectInstance(MobEffects.SPEED,  20 * 300, 1), 1.0f)) // Speed II, 5 min
            .stacksTo(64));
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, TooltipDisplay display,
                                Consumer<Component> components, TooltipFlag flag) {
        components.accept(Component.translatable("tooltip.ultimate_apple_mod.prism_apple.line1")
            .withStyle(ChatFormatting.AQUA));
    }
}
