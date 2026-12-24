package de.maxi.ultimate_apple_mod.item;

import de.maxi.ultimate_apple_mod.ModRegistries;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.MobEffects;
import net.minecraft.item.ItemStack;
import net.minecraft.network.play.server.SPacketEntityVelocity;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import javax.annotation.Nullable;
import java.util.List;

/**
 * Emergency aerial rescue. While falling: big upward burst (~55 blocks) + 25 s Slow Falling.
 * On the ground: a smaller kick + 8 s Slow Falling.
 */
public class VoidAppleItem extends AppleFood {
    public VoidAppleItem() {
        super("void_apple", 2, 0.2f, true, 64);
    }

    /** True while the entity falls through the air. */
    public static boolean isFalling(EntityLivingBase entity) {
        return !entity.onGround && entity.motionY < -0.05;
    }

    /** The launch, for the apple, the shake and the shake bomb. {@code slowFallTicks} 0 = no new effect. */
    public static void launch(EntityLivingBase target, int fallingSlowFall, boolean sendSpeed) {
        boolean falling = isFalling(target);
        if (falling) {
            target.motionX *= 0.2;
            target.motionY = 6.5;
            target.motionZ *= 0.2;
        } else {
            target.motionY = 2.5;
        }
        if (fallingSlowFall > 0) {
            target.addPotionEffect(new PotionEffect(ModRegistries.SLOW_FALLING.get(), fallingSlowFall, 0));
        }
        target.velocityChanged = true;
        if (target instanceof EntityPlayerMP) {
            ((EntityPlayerMP) target).connection.sendPacket(new SPacketEntityVelocity(target));
        }
    }

    @Override
    public ItemStack onItemUseFinish(ItemStack stack, World world, EntityLivingBase entity) {
        boolean falling = isFalling(entity);
        ItemStack result = super.onItemUseFinish(stack, world, entity);
        if (!world.isRemote && entity instanceof EntityPlayerMP) {
            EntityPlayerMP player = (EntityPlayerMP) entity;
            if (falling) {
                player.addPotionEffect(new PotionEffect(MobEffects.SPEED, 20 * 10, 1));
                launch(player, 20 * 25, true);
            } else {
                launch(player, 20 * 8, true);
            }
        }
        return result;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void addInformation(ItemStack stack, @Nullable World world, List<String> tooltip, ITooltipFlag flag) {
        tooltip.add(UamItem.tr(TextFormatting.GOLD, "tooltip.ultimate_apple_mod.void_apple.line1"));
        tooltip.add(UamItem.tr(TextFormatting.GRAY, "tooltip.ultimate_apple_mod.void_apple.line2"));
    }
}
