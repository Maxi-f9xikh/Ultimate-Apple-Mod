package de.maxi.ultimate_apple_mod.item;

import de.maxi.ultimate_apple_mod.EchoPositionCache;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ActionResult;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumHand;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import javax.annotation.Nullable;
import java.util.List;
import java.util.UUID;

/** First apple saves the place, the second one brings the player back (same dimension only). */
public class EchoAppleItem extends AppleFood {
    public EchoAppleItem() {
        super("echo_apple", 5, 0.5f, true, 64);
    }

    private static String dim(World world) {
        return String.valueOf(world.provider.getDimension());
    }

    @Override
    public ActionResult<ItemStack> onItemRightClick(World world, EntityPlayer player, EnumHand hand) {
        if (!world.isRemote && EchoPositionCache.hasPosition(player.getUniqueID())) {
            EchoPositionCache.SavedPosition saved = EchoPositionCache.getPosition(player.getUniqueID());
            if (saved != null && !saved.dimension.equals(dim(world))) {
                player.sendStatusMessage(new TextComponentTranslation("message.ultimate_apple_mod.echo_wrong_dim"), true);
                return new ActionResult<>(EnumActionResult.FAIL, player.getHeldItem(hand));
            }
        }
        return super.onItemRightClick(world, player, hand);
    }

    @Override
    public ItemStack onItemUseFinish(ItemStack stack, World world, EntityLivingBase entity) {
        if (world.isRemote || !(entity instanceof EntityPlayerMP)) return super.onItemUseFinish(stack, world, entity);
        EntityPlayerMP player = (EntityPlayerMP) entity;
        UUID id = player.getUniqueID();
        String currentDim = dim(world);
        if (EchoPositionCache.hasPosition(id)) {
            EchoPositionCache.SavedPosition saved = EchoPositionCache.getPosition(id);
            if (!saved.dimension.equals(currentDim)) {
                player.sendStatusMessage(new TextComponentTranslation("message.ultimate_apple_mod.echo_wrong_dim"), true);
                return stack;
            }
        }
        ItemStack result = super.onItemUseFinish(stack, world, entity);
        WorldServer sl = (WorldServer) world;
        if (!EchoPositionCache.hasPosition(id)) {
            EchoPositionCache.savePosition(id, player.posX, player.posY, player.posZ, currentDim);
            player.sendStatusMessage(new TextComponentTranslation("message.ultimate_apple_mod.echo_set"), true);
            sl.spawnParticle(EnumParticleTypes.SUSPENDED_DEPTH, player.posX, player.posY + 1.0, player.posZ, 8, 0.3, 0.3, 0.3, 0.05);
        } else {
            EchoPositionCache.SavedPosition saved = EchoPositionCache.getPosition(id);
            sl.spawnParticle(EnumParticleTypes.PORTAL, player.posX, player.posY + 1.0, player.posZ, 20, 0.5, 1.0, 0.5, 0.1);
            player.setPositionAndUpdate(saved.x, saved.y, saved.z);
            player.fallDistance = 0;
            world.playSound(null, saved.x, saved.y, saved.z, SoundEvents.ENTITY_ENDERMEN_TELEPORT, SoundCategory.PLAYERS, 1.0f, 1.0f);
            sl.spawnParticle(EnumParticleTypes.PORTAL, saved.x, saved.y + 1.0, saved.z, 20, 0.5, 1.0, 0.5, 0.1);
            EchoPositionCache.clearPosition(id);
            player.sendStatusMessage(new TextComponentTranslation("message.ultimate_apple_mod.echo_return"), true);
        }
        return result;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void addInformation(ItemStack stack, @Nullable World world, List<String> tooltip, ITooltipFlag flag) {
        tooltip.add(UamItem.tr(null, "tooltip.ultimate_apple_mod.echo_apple.line1"));
        tooltip.add(UamItem.tr(null, "tooltip.ultimate_apple_mod.echo_apple.line2"));
    }
}
