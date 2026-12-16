package de.maxi.ultimate_apple_mod.mixin;

import de.maxi.ultimate_apple_mod.item.CupItem;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * A burnt coal shake leaves its cup in the fuel slot. Hoppers below the furnace
 * may take it out, just like the empty bucket of a lava bucket.
 */
@Mixin(AbstractFurnaceBlockEntity.class)
public class FurnaceCupMixin {

    @Inject(method = "canTakeItemThroughFace", at = @At("RETURN"), cancellable = true)
    private void uam_takeCup(int slot, ItemStack stack, Direction side, CallbackInfoReturnable<Boolean> cir) {
        if (!cir.getReturnValue() && stack.getItem() instanceof CupItem) cir.setReturnValue(true);
    }
}
