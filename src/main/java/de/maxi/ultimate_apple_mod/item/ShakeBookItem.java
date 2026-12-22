package de.maxi.ultimate_apple_mod.item;

import de.maxi.ultimate_apple_mod.ShakeBook;
import de.maxi.ultimate_apple_mod.client.ClientScreens;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ActionResult;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumHand;
import net.minecraft.world.World;

/** The Shake Book: shows every shake and which ones the player already had. */
public class ShakeBookItem extends Item {
    public ShakeBookItem() {
        UamItem.setup(this, "shake_book", 1);
    }

    @Override
    public ActionResult<ItemStack> onItemRightClick(World world, EntityPlayer player, EnumHand hand) {
        ItemStack stack = player.getHeldItem(hand);
        if (world.isRemote) {
            ClientScreens.openShakeBook(hand);
        } else {
            ShakeBook.update(stack, player.getUniqueID());
        }
        return new ActionResult<>(EnumActionResult.SUCCESS, stack);
    }
}
