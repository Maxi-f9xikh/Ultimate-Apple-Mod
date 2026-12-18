package de.maxi.ultimate_apple_mod.item;

import de.maxi.ultimate_apple_mod.ModTab;
import de.maxi.ultimate_apple_mod.ShakeBook;
import de.maxi.ultimate_apple_mod.client.ClientScreens;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** Shows every shake its reader has already had, see {@link ShakeBook}. */
public class ShakeBookItem extends Item {

    public ShakeBookItem() {
        super(new Item.Properties().tab(ModTab.TAB).stacksTo(1));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide()) {
            ClientScreens.openShakeBook(hand);
        } else {
            ShakeBook.update(stack, player.getUUID());
        }
        player.awardStat(Stats.ITEM_USED.get(this));
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }
}
