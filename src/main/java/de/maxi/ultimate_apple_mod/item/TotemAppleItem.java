package de.maxi.ultimate_apple_mod.item;

import de.maxi.ultimate_apple_mod.ModRegistries;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import javax.annotation.Nullable;
import java.util.List;

/** Totem Protection for 10 in-game days; saves the player from one death. */
public class TotemAppleItem extends AppleFood {
    public static final int PROTECTION_DURATION = 24_000 * 10;

    public TotemAppleItem() {
        super("totem_apple", 4, 0.5f, true, 1);
    }

    @Override
    public ItemStack onItemUseFinish(ItemStack stack, World world, EntityLivingBase entity) {
        ItemStack result = super.onItemUseFinish(stack, world, entity);
        if (!world.isRemote && entity instanceof EntityPlayer) {
            EntityPlayer player = (EntityPlayer) entity;
            // Eating another Totem Apple while already protected resets the timer.
            player.removePotionEffect(ModRegistries.TOTEM_PROTECTION.get());
            player.addPotionEffect(new PotionEffect(ModRegistries.TOTEM_PROTECTION.get(), PROTECTION_DURATION, 0, false, true));
        }
        return result;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void addInformation(ItemStack stack, @Nullable World world, List<String> tooltip, ITooltipFlag flag) {
        tooltip.add(UamItem.tr(TextFormatting.GOLD, "tooltip.ultimate_apple_mod.totem_apple.line1"));
        tooltip.add(UamItem.tr(TextFormatting.GRAY, "tooltip.ultimate_apple_mod.totem_apple.line2"));
    }
}
