package de.maxi.ultimate_apple_mod.item;

import de.maxi.ultimate_apple_mod.ModRegistries;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.monster.IMob;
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

public class WitherAppleItem extends AppleFood {
    public WitherAppleItem() {
        super("wither_apple", 6, 0.6f, true, 64,
            () -> new PotionEffect(MobEffects.ABSORPTION, 20 * 30, 2),
            () -> new PotionEffect(MobEffects.RESISTANCE, 20 * 10, 1),
            () -> new PotionEffect(MobEffects.REGENERATION, 20 * 5, 1));
    }

    @Override
    public ItemStack onItemUseFinish(ItemStack stack, World world, EntityLivingBase entity) {
        ItemStack result = super.onItemUseFinish(stack, world, entity);
        if (!world.isRemote && entity instanceof EntityPlayer) {
            EntityPlayer player = (EntityPlayer) entity;
            List<EntityLivingBase> nearbyMobs = world.getEntitiesWithinAABB(EntityLivingBase.class,
                player.getEntityBoundingBox().grow(10.0), e -> e != player && e instanceof IMob);
            for (EntityLivingBase mob : nearbyMobs) {
                mob.addPotionEffect(new PotionEffect(MobEffects.WITHER, 20 * 8, 1));
            }
            if (!nearbyMobs.isEmpty()) {
                player.sendStatusMessage(new TextComponentTranslation("message.ultimate_apple_mod.wither_curse_applied"), true);
            }
            // Always grant 1 minute of lifesteal
            player.addPotionEffect(new PotionEffect(ModRegistries.LIFESTEAL.get(), 20 * 60, 0));
        }
        return result;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void addInformation(ItemStack stack, @Nullable World world, List<String> tooltip, ITooltipFlag flag) {
        tooltip.add(UamItem.tr(null, "tooltip.ultimate_apple_mod.wither_apple.line1"));
        tooltip.add(UamItem.tr(null, "tooltip.ultimate_apple_mod.wither_apple.line2"));
    }
}
