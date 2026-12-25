package de.maxi.ultimate_apple_mod.mixin;

import de.maxi.ultimate_apple_mod.item.AppleCoreItem;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.ShulkerBoxBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Apple Core: vanilla hoppers only keep shulker boxes out of shulker boxes. */
@Mixin(ShulkerBoxBlockEntity.class)
public class ShulkerCoreMixin {

    @Inject(method = "canPlaceItemThroughFace", at = @At("HEAD"), cancellable = true)
    private void uam_noCores(int slot, ItemStack stack, Direction side, CallbackInfoReturnable<Boolean> cir) {
        if (stack.getItem() instanceof AppleCoreItem) cir.setReturnValue(false);
    }
}
