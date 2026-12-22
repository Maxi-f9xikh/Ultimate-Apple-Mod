package de.maxi.ultimate_apple_mod.item;

import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.init.MobEffects;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.PotionEffect;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import javax.annotation.Nullable;
import java.util.List;

public class NetherStarAppleItem extends AppleFood {
    public NetherStarAppleItem() {
        super("nether_star_apple", 10, 1.0f, true, 1,
            () -> new PotionEffect(MobEffects.RESISTANCE, 40, 4),
            () -> new PotionEffect(MobEffects.ABSORPTION, 20 * 30, 3),
            () -> new PotionEffect(MobEffects.STRENGTH, 20 * 10, 2),
            () -> new PotionEffect(MobEffects.REGENERATION, 20 * 5, 3));
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void addInformation(ItemStack stack, @Nullable World world, List<String> tooltip, ITooltipFlag flag) {
        tooltip.add(UamItem.tr(null, "tooltip.ultimate_apple_mod.nether_star_apple.line1"));
        tooltip.add(UamItem.tr(null, "tooltip.ultimate_apple_mod.nether_star_apple.line2"));
    }
}
