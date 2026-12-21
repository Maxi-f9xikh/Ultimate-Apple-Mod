package de.maxi.ultimate_apple_mod.item;

import de.maxi.ultimate_apple_mod.ModRegistries;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** Leaves a banana peel behind when eaten, like a stew leaves its bowl. */
public class BananaItem extends Item {

    public BananaItem(Properties properties) {
        super(properties);
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        ItemStack rest = super.finishUsingItem(stack, level, entity);
        if (!(entity instanceof Player)) return rest;
        Player player = (Player) entity;
        if (player.abilities.instabuild) return rest;

        ItemStack peel = new ItemStack(ModRegistries.BANANA_PEEL_ITEM.get());
        if (rest.isEmpty()) return peel;
        if (!level.isClientSide() && !player.inventory.add(peel)) player.drop(peel, false);
        return rest;
    }
}
