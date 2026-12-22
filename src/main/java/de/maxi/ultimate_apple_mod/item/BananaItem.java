package de.maxi.ultimate_apple_mod.item;

import de.maxi.ultimate_apple_mod.ModRegistries;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;

/** Leaves a banana peel behind when eaten, like a stew leaves its bowl. */
public class BananaItem extends AppleFood {
    public BananaItem() {
        super("banana", 4, 0.5f, false, 64);
    }

    @Override
    public ItemStack onItemUseFinish(ItemStack stack, World world, EntityLivingBase entity) {
        ItemStack rest = super.onItemUseFinish(stack, world, entity);
        if (!(entity instanceof EntityPlayer) || ((EntityPlayer) entity).capabilities.isCreativeMode) return rest;
        EntityPlayer player = (EntityPlayer) entity;
        ItemStack peel = new ItemStack(ModRegistries.BANANA_PEEL_ITEM.get());
        if (rest.isEmpty()) return peel;
        if (!world.isRemote && !player.inventory.addItemStackToInventory(peel)) player.dropItem(peel, false);
        return rest;
    }
}
