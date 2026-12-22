package de.maxi.ultimate_apple_mod.item;

import de.maxi.ultimate_apple_mod.ModTab;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.MobEffects;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import javax.annotation.Nullable;
import java.util.List;

/** The enchanter's snack: Night Vision, Luck and 5 free experience levels. */
public class LapislazuliAppleItem extends AppleFood {
    public static final int XP_LEVELS = 5;

    public LapislazuliAppleItem() {
        super("lapislazuli_apple", 8, 0.9f, true, 64,
            () -> new PotionEffect(MobEffects.NIGHT_VISION, 20 * 300, 0),
            () -> new PotionEffect(MobEffects.LUCK, 20 * 120, 0));
    }

    @Override
    public ItemStack onItemUseFinish(ItemStack stack, World world, EntityLivingBase entity) {
        ItemStack result = super.onItemUseFinish(stack, world, entity);
        if (!world.isRemote && entity instanceof EntityPlayerMP) {
            ((EntityPlayerMP) entity).addExperienceLevel(XP_LEVELS);
        }
        return result;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void addInformation(ItemStack stack, @Nullable World world, List<String> tooltip, ITooltipFlag flag) {
        tooltip.add(UamItem.tr(TextFormatting.BLUE, "tooltip.ultimate_apple_mod.lapislazuli_apple.line1", XP_LEVELS));
    }
}
