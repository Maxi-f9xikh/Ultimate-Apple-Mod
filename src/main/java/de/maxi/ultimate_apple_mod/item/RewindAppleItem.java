package de.maxi.ultimate_apple_mod.item;

import de.maxi.ultimate_apple_mod.RewindPositionCache;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import javax.annotation.Nullable;
import java.util.List;

public class RewindAppleItem extends AppleFood {
    public RewindAppleItem() {
        super("rewind_apple", 4, 0.3f, true, 64);
    }

    /** Back to where the player stood 10 seconds ago; fall damage of the fall before is cancelled. */
    public static boolean rewind(EntityPlayerMP player) {
        Vec3d oldPos = RewindPositionCache.getPositionTenSecondsAgo(player);
        if (oldPos == null) {
            player.sendStatusMessage(new TextComponentTranslation("message.ultimate_apple_mod.rewind_no_history"), true);
            return false;
        }
        player.setPositionAndUpdate(oldPos.x, oldPos.y, oldPos.z);
        player.fallDistance = 0;
        player.motionY = 0;
        player.velocityChanged = true;
        player.sendStatusMessage(new TextComponentTranslation("message.ultimate_apple_mod.rewind"), true);
        return true;
    }

    @Override
    public ItemStack onItemUseFinish(ItemStack stack, World world, EntityLivingBase entity) {
        if (entity instanceof EntityPlayerMP) rewind((EntityPlayerMP) entity);
        return super.onItemUseFinish(stack, world, entity);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void addInformation(ItemStack stack, @Nullable World world, List<String> tooltip, ITooltipFlag flag) {
        tooltip.add(UamItem.tr(null, "tooltip.ultimate_apple_mod.rewind_apple.line1"));
        tooltip.add(UamItem.tr(null, "tooltip.ultimate_apple_mod.rewind_apple.line2"));
    }
}
