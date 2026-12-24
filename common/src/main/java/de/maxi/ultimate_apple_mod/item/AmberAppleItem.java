package de.maxi.ultimate_apple_mod.item;

import java.util.function.Consumer;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.resources.ResourceLocation;
import de.maxi.ultimate_apple_mod.Amber;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;

/** Protects the inventory at the next death, see {@link Amber}. */
public class AmberAppleItem extends Item {

    public AmberAppleItem(ResourceLocation id) {
        super(new AppleProperties(id)
            .food(new AppleFood()
                .nutrition(4)
                .saturationModifier(0.5f)
                .alwaysEdible())
            .stacksTo(64));
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        ItemStack result = super.finishUsingItem(stack, level, entity);
        if (!level.isClientSide() && entity instanceof Player player) Amber.protect(player);
        return result;
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, TooltipDisplay display,
                                Consumer<Component> components, TooltipFlag flag) {
        components.accept(Component.translatable("tooltip.ultimate_apple_mod.amber_apple.line1").withStyle(ChatFormatting.GOLD));
        components.accept(Component.translatable("tooltip.ultimate_apple_mod.amber_apple.line2").withStyle(ChatFormatting.GRAY));
    }
}
