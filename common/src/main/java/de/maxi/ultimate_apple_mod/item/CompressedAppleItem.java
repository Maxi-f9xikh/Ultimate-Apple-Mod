package de.maxi.ultimate_apple_mod.item;

import de.maxi.ultimate_apple_mod.ModTab;
import de.maxi.ultimate_apple_mod.util.Give;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TranslatableComponent;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Eaten with a block in the other hand, it leaves an {@link AppleCoreItem} that holds all blocks
 * of this kind from the inventory. Without a block it cannot be eaten.
 */
public class CompressedAppleItem extends Item {

    public CompressedAppleItem() {
        super(new Item.Properties().tab(ModTab.TAB)
            .food(new FoodProperties.Builder()
                .nutrition(4)
                .saturationMod(0.5f)
                .alwaysEat()
                .build())
            .stacksTo(64));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        if (AppleCoreItem.isSimpleBlock(AppleCoreItem.other(player, hand))) return super.use(level, player, hand);
        if (!level.isClientSide) AppleCoreItem.message(player, "core_needs_block");
        return InteractionResultHolder.fail(player.getItemInHand(hand));
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        if (!(entity instanceof Player)) return super.finishUsingItem(stack, level, entity);
        Player player = (Player) entity;

        ItemStack blocks = AppleCoreItem.other(player, player.getUsedItemHand());
        if (!AppleCoreItem.isSimpleBlock(blocks)) { // taken out of the hand while eating
            if (!level.isClientSide) AppleCoreItem.message(player, "core_needs_block");
            return stack;
        }
        ItemStack result = super.finishUsingItem(stack, level, entity);
        if (level.isClientSide) return result;

        ItemStack core = AppleCoreItem.empty();
        AppleCoreItem.fillFrom(player, core, blocks);
        if (result.isEmpty()) return core;
        Give.orDrop(player, core);
        return result;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level,
                                List<Component> components, TooltipFlag flag) {
        components.add(new TranslatableComponent("tooltip.ultimate_apple_mod.compressed_apple.line1").withStyle(ChatFormatting.GOLD));
        components.add(new TranslatableComponent("tooltip.ultimate_apple_mod.compressed_apple.line2").withStyle(ChatFormatting.GRAY));
    }
}
