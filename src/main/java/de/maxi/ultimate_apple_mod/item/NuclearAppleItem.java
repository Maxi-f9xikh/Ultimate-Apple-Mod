package de.maxi.ultimate_apple_mod.item;

import de.maxi.ultimate_apple_mod.config.ModOption;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ActionResult;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumHand;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import javax.annotation.Nullable;
import java.util.List;

public class NuclearAppleItem extends AppleFood {
    public NuclearAppleItem() {
        super("nuclear_apple", 0, 0.0f, true, 1);
        fireproof();
    }

    /** Thrown, never eaten. */
    @Override
    public net.minecraft.item.EnumAction getItemUseAction(ItemStack stack) {
        return net.minecraft.item.EnumAction.NONE;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void addInformation(ItemStack stack, @Nullable World world, List<String> tooltip, ITooltipFlag flag) {
        tooltip.add(UamItem.tr(null, "tooltip.ultimate_apple_mod.nuclear_apple.line1"));
        tooltip.add(UamItem.tr(null, "tooltip.ultimate_apple_mod.nuclear_apple.line2"));
    }

    @Override
    public ActionResult<ItemStack> onItemRightClick(World world, EntityPlayer player, EnumHand hand) {
        ItemStack stack = player.getHeldItem(hand);
        if (!world.isRemote && !ModOption.NUCLEAR_APPLE.isOn()) {
            player.sendStatusMessage(new TextComponentTranslation("message.ultimate_apple_mod.nuclear_apple_disabled"), true);
            return new ActionResult<>(EnumActionResult.FAIL, stack);
        }
        world.playSound(null, player.posX, player.posY, player.posZ, SoundEvents.ENTITY_TNT_PRIMED,
            SoundCategory.PLAYERS, 0.8f, 0.4f / (world.rand.nextFloat() * 0.4f + 0.8f));
        if (!world.isRemote) {
            NuclearAppleEntity projectile = new NuclearAppleEntity(world, player);
            projectile.shoot(player, player.rotationPitch, player.rotationYaw, 0.0f, 1.5f, 1.0f);
            world.spawnEntity(projectile);
            if (!player.capabilities.isCreativeMode) stack.shrink(1);
        }
        return new ActionResult<>(EnumActionResult.SUCCESS, stack);
    }
}
