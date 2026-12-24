package de.maxi.ultimate_apple_mod.item;

import java.util.function.Consumer;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.resources.ResourceLocation;
import de.maxi.ultimate_apple_mod.util.Give;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;

/**
 * Eaten with a block in the other hand, it leaves an {@link AppleCoreItem} that holds all blocks
 * of this kind from the inventory. Without a block it cannot be eaten.
 */
public class CompressedAppleItem extends Item {

    public CompressedAppleItem(ResourceLocation id) {
        super(new AppleProperties(id)
            .food(new AppleFood()
                .nutrition(4)
                .saturationModifier(0.5f)
                .alwaysEdible())
            .stacksTo(64));
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (AppleCoreItem.isSimpleBlock(AppleCoreItem.other(player, hand))) return super.use(level, player, hand);
        if (!level.isClientSide()) AppleCoreItem.message(player, "core_needs_block");
        return InteractionResult.FAIL;
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        if (!(entity instanceof Player player)) return super.finishUsingItem(stack, level, entity);

        ItemStack blocks = AppleCoreItem.other(player, player.getUsedItemHand());
        if (!AppleCoreItem.isSimpleBlock(blocks)) { // taken out of the hand while eating
            if (!level.isClientSide()) AppleCoreItem.message(player, "core_needs_block");
            return stack;
        }
        ItemStack result = super.finishUsingItem(stack, level, entity);
        if (level.isClientSide()) return result;

        ItemStack core = AppleCoreItem.empty();
        AppleCoreItem.fillFrom(player, core, blocks);
        if (result.isEmpty()) return core;
        Give.orDrop(player, core);
        return result;
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, TooltipDisplay display,
                                Consumer<Component> components, TooltipFlag flag) {
        components.accept(Component.translatable("tooltip.ultimate_apple_mod.compressed_apple.line1").withStyle(ChatFormatting.GOLD));
        components.accept(Component.translatable("tooltip.ultimate_apple_mod.compressed_apple.line2").withStyle(ChatFormatting.GRAY));
    }
}
