package de.maxi.ultimate_apple_mod.item;

import net.minecraft.network.chat.TranslatableComponent;
import de.maxi.ultimate_apple_mod.ModTab;
import de.maxi.ultimate_apple_mod.Amber;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/** Protects the inventory at the next death, see {@link Amber}. */
public class AmberAppleItem extends Item {

    public AmberAppleItem() {
        super(new Item.Properties().tab(ModTab.TAB)
            .food(new FoodProperties.Builder()
                .nutrition(4)
                .saturationMod(0.5f)
                .alwaysEat()
                .build())
            .stacksTo(64));
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        ItemStack result = super.finishUsingItem(stack, level, entity);
        if (!level.isClientSide && entity instanceof Player player) Amber.protect(player);
        return result;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level,
                                List<Component> components, TooltipFlag flag) {
        components.add(new TranslatableComponent("tooltip.ultimate_apple_mod.amber_apple.line1").withStyle(ChatFormatting.GOLD));
        components.add(new TranslatableComponent("tooltip.ultimate_apple_mod.amber_apple.line2").withStyle(ChatFormatting.GRAY));
    }
}
