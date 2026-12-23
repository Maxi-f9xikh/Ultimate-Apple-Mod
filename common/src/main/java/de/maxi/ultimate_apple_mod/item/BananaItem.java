package de.maxi.ultimate_apple_mod.item;

import de.maxi.ultimate_apple_mod.ModRegistries;
import de.maxi.ultimate_apple_mod.block.BananaPeelBlock;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** Leaves a banana peel on the ground when eaten. */
public class BananaItem extends Item {

    public BananaItem(Properties properties) {
        super(properties);
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        ItemStack rest = super.finishUsingItem(stack, level, entity);
        if (!(entity instanceof ServerPlayer)) return rest;
        ServerPlayer player = (ServerPlayer) entity;
        if (BananaPeelBlock.drop(player) || player.abilities.instabuild) return rest;

        // No room on the ground: the player keeps the peel
        ItemStack peel = new ItemStack(ModRegistries.BANANA_PEEL_ITEM.get());
        if (rest.isEmpty()) return peel;
        if (!player.inventory.add(peel)) player.drop(peel, false);
        return rest;
    }
}
