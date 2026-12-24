package de.maxi.ultimate_apple_mod.item;

import de.maxi.ultimate_apple_mod.util.Give;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ActionResult;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumHand;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import javax.annotation.Nullable;
import java.util.List;

/**
 * Eaten with a block in the other hand, it leaves an {@link AppleCoreItem} that holds all blocks
 * of this kind from the inventory. Without a block it cannot be eaten.
 */
public class CompressedAppleItem extends AppleFood {
    public CompressedAppleItem() {
        super("compressed_apple", 4, 0.5f, true, 64);
    }

    @Override
    public ActionResult<ItemStack> onItemRightClick(World world, EntityPlayer player, EnumHand hand) {
        if (AppleCoreItem.isSimpleBlock(AppleCoreItem.other(player, hand))) return super.onItemRightClick(world, player, hand);
        if (!world.isRemote) AppleCoreItem.message(player, "core_needs_block");
        return new ActionResult<>(EnumActionResult.FAIL, player.getHeldItem(hand));
    }

    @Override
    public ItemStack onItemUseFinish(ItemStack stack, World world, EntityLivingBase entity) {
        if (!(entity instanceof EntityPlayer)) return super.onItemUseFinish(stack, world, entity);
        EntityPlayer player = (EntityPlayer) entity;
        ItemStack blocks = AppleCoreItem.other(player, player.getActiveHand());
        if (!AppleCoreItem.isSimpleBlock(blocks)) { // taken out of the hand while eating
            if (!world.isRemote) AppleCoreItem.message(player, "core_needs_block");
            return stack;
        }
        ItemStack result = super.onItemUseFinish(stack, world, entity);
        if (world.isRemote) return result;

        ItemStack core = AppleCoreItem.empty();
        AppleCoreItem.fillFrom(player, core, blocks);
        if (result.isEmpty()) return core;
        Give.orDrop(player, core);
        return result;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void addInformation(ItemStack stack, @Nullable World world, List<String> tooltip, ITooltipFlag flag) {
        tooltip.add(UamItem.tr(TextFormatting.GOLD, "tooltip.ultimate_apple_mod.compressed_apple.line1"));
        tooltip.add(UamItem.tr(TextFormatting.GRAY, "tooltip.ultimate_apple_mod.compressed_apple.line2"));
    }
}
