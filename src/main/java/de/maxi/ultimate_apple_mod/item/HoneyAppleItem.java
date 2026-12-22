package de.maxi.ultimate_apple_mod.item;

import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.init.MobEffects;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.PotionEffect;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import javax.annotation.Nullable;
import java.util.List;

public class HoneyAppleItem extends AppleFood {
    public HoneyAppleItem() {
        super("honey_apple", 4, 0.6f, true, 64, () -> new PotionEffect(MobEffects.SLOWNESS, 20 * 5, 0));
    }

    @Override
    public ItemStack onItemUseFinish(ItemStack stack, World world, EntityLivingBase entity) {
        // Like drinking milk: all effects go, then the apple's own slowness comes.
        if (!world.isRemote) entity.clearActivePotions();
        return super.onItemUseFinish(stack, world, entity);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void addInformation(ItemStack stack, @Nullable World world, List<String> tooltip, ITooltipFlag flag) {
        tooltip.add(UamItem.tr(null, "tooltip.ultimate_apple_mod.honey_apple.line1"));
        tooltip.add(UamItem.tr(null, "tooltip.ultimate_apple_mod.honey_apple.line2"));
    }
}
