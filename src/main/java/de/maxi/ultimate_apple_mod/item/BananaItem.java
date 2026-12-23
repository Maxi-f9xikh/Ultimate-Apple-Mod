package de.maxi.ultimate_apple_mod.item;

import de.maxi.ultimate_apple_mod.ModRegistries;
import de.maxi.ultimate_apple_mod.block.BananaPeelBlock;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;

/** Leaves a banana peel on the ground when eaten. */
public class BananaItem extends AppleFood {
    public BananaItem() {
        super("banana", 4, 0.5f, false, 64);
    }

    @Override
    public ItemStack onItemUseFinish(ItemStack stack, World world, EntityLivingBase entity) {
        ItemStack rest = super.onItemUseFinish(stack, world, entity);
        if (!(entity instanceof EntityPlayerMP)) return rest;
        EntityPlayerMP player = (EntityPlayerMP) entity;
        if (BananaPeelBlock.drop(player) || player.capabilities.isCreativeMode) return rest;

        // No room on the ground: the player keeps the peel
        ItemStack peel = new ItemStack(ModRegistries.BANANA_PEEL_ITEM.get());
        if (rest.isEmpty()) return peel;
        if (!player.inventory.addItemStackToInventory(peel)) player.dropItem(peel, false);
        return rest;
    }
}
