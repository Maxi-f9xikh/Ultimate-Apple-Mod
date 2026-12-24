package de.maxi.ultimate_apple_mod.mixin;

import de.maxi.ultimate_apple_mod.item.AppleCoreItem;
import net.minecraft.world.inventory.ShulkerBoxSlot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Apple Core: not into shulker boxes, a box full of cores would hold far too much. */
@Mixin(ShulkerBoxSlot.class)
public class ShulkerSlotMixin {

    @Inject(method = "mayPlace", at = @At("HEAD"), cancellable = true)
    private void uam_noCores(ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        if (stack.getItem() instanceof AppleCoreItem) cir.setReturnValue(false);
    }
}
