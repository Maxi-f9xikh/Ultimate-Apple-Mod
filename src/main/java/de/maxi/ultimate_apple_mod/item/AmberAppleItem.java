package de.maxi.ultimate_apple_mod.item;

import de.maxi.ultimate_apple_mod.Amber;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import javax.annotation.Nullable;
import java.util.List;

/** Protects the inventory at the next death, see {@link Amber}. */
public class AmberAppleItem extends AppleFood {
    public AmberAppleItem() {
        super("amber_apple", 4, 0.5f, true, 64);
    }

    @Override
    protected void onFoodEaten(ItemStack stack, World world, EntityPlayer player) {
        if (!world.isRemote) Amber.protect(player);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void addInformation(ItemStack stack, @Nullable World world, List<String> tooltip, ITooltipFlag flag) {
        tooltip.add(UamItem.tr(TextFormatting.GOLD, "tooltip.ultimate_apple_mod.amber_apple.line1"));
        tooltip.add(UamItem.tr(TextFormatting.GRAY, "tooltip.ultimate_apple_mod.amber_apple.line2"));
    }
}
