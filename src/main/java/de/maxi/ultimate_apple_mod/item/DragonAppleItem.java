package de.maxi.ultimate_apple_mod.item;

import de.maxi.ultimate_apple_mod.DragonChargesCache;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.MobEffects;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import javax.annotation.Nullable;
import java.util.List;

public class DragonAppleItem extends AppleFood {
    public DragonAppleItem() {
        super("dragon_apple", 8, 0.8f, true, 64,
            () -> new PotionEffect(MobEffects.ABSORPTION, 20 * 10, 3),
            () -> new PotionEffect(MobEffects.STRENGTH, 20 * 10, 1),
            () -> new PotionEffect(MobEffects.REGENERATION, 20 * 10, 2));
    }

    /** Each apple eaten loads 1 charge. Firing is done with the key (default: left mouse button). */
    @Override
    public ItemStack onItemUseFinish(ItemStack stack, World world, EntityLivingBase entity) {
        ItemStack result = super.onItemUseFinish(stack, world, entity);
        if (!world.isRemote && entity instanceof EntityPlayer) {
            EntityPlayer player = (EntityPlayer) entity;
            DragonChargesCache.addCharges(player.getUniqueID(), 1);
            int charges = DragonChargesCache.getCharges(player.getUniqueID());
            player.sendStatusMessage(new TextComponentTranslation("message.ultimate_apple_mod.dragon_breath_remaining", charges), true);
        }
        return result;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void addInformation(ItemStack stack, @Nullable World world, List<String> tooltip, ITooltipFlag flag) {
        tooltip.add(UamItem.tr(null, "tooltip.ultimate_apple_mod.dragon_apple.line1"));
        tooltip.add(UamItem.tr(null, "tooltip.ultimate_apple_mod.dragon_apple.line2"));
    }
}
