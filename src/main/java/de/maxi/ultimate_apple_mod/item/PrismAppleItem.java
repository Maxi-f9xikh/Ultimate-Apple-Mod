package de.maxi.ultimate_apple_mod.item;

import de.maxi.ultimate_apple_mod.ModRegistries;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.init.MobEffects;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import javax.annotation.Nullable;
import java.util.List;

/** Water Breathing + Dolphin's Grace + Speed II for 5 minutes. */
public class PrismAppleItem extends AppleFood {
    public PrismAppleItem() {
        super("prism_apple", 6, 0.8f, true, 64,
            () -> new PotionEffect(MobEffects.WATER_BREATHING, 20 * 300, 0),
            () -> new PotionEffect(ModRegistries.DOLPHINS_GRACE.get(), 20 * 300, 0),
            () -> new PotionEffect(MobEffects.SPEED, 20 * 300, 1));
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void addInformation(ItemStack stack, @Nullable World world, List<String> tooltip, ITooltipFlag flag) {
        tooltip.add(UamItem.tr(TextFormatting.AQUA, "tooltip.ultimate_apple_mod.prism_apple.line1"));
    }
}
