package de.maxi.ultimate_apple_mod.item;

import de.maxi.ultimate_apple_mod.util.Advancements;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ActionResult;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumHand;
import net.minecraft.util.SoundCategory;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import javax.annotation.Nullable;
import java.util.List;

public class TntAppleItem extends Item {
    public TntAppleItem() {
        UamItem.setup(this, "tnt_apple", 64);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void addInformation(ItemStack stack, @Nullable World world, List<String> tooltip, ITooltipFlag flag) {
        tooltip.add(UamItem.tr(null, "tooltip.ultimate_apple_mod.tnt_apple.line1"));
    }

    @Override
    public ActionResult<ItemStack> onItemRightClick(World world, EntityPlayer player, EnumHand hand) {
        ItemStack stack = player.getHeldItem(hand);
        world.playSound(null, player.posX, player.posY, player.posZ, SoundEvents.ENTITY_SNOWBALL_THROW,
            SoundCategory.NEUTRAL, 0.5f, 0.4f / (world.rand.nextFloat() * 0.4f + 0.8f));
        if (!world.isRemote) {
            TntAppleEntity tnt = new TntAppleEntity(world, player);
            tnt.shoot(player, player.rotationPitch, player.rotationYaw, 0.0f, 1.5f, 1.0f);
            world.spawnEntity(tnt);
            if (!player.capabilities.isCreativeMode) stack.shrink(1);
            if (player instanceof EntityPlayerMP) Advancements.grant((EntityPlayerMP) player, "tnt_apple_throw");
        }
        return new ActionResult<>(EnumActionResult.SUCCESS, stack);
    }
}
