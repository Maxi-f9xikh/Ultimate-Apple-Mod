package de.maxi.ultimate_apple_mod.fabric.mixin;

import de.maxi.ultimate_apple_mod.item.ShakeItem;
import de.maxi.ultimate_apple_mod.util.NbtCompat;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.FuelValues;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Allows coal-infused shakes (NBT tag {@code isCoalFuel=true}) to be used as
 * furnace fuel on Fabric, where NeoForge's {@code getBurnTime()} hook is not
 * available. The fuels of the game ({@link FuelValues}) only know items, not
 * single stacks, so both questions are answered here:
 * <ul>
 *   <li>{@code isFuel} — lets the coal-shake pass the slot-acceptance check.</li>
 *   <li>{@code burnDuration} — returns the correct per-stack burn time once
 *       the item is in the fuel slot.</li>
 * </ul>
 */
@Mixin(FuelValues.class)
public class FurnaceFuelMixin {

    /**
     * Let coal-infused shakes pass the fuel-slot acceptance check.
     * If the item is not already accepted we check our NBT tag.
     */
    @Inject(method = "isFuel", at = @At("RETURN"), cancellable = true)
    private void uam_isCoalShakeFuel(ItemStack stack,
                                      CallbackInfoReturnable<Boolean> cir) {
        if (cir.getReturnValue()) return; // already accepted — leave it alone
        if (!(stack.getItem() instanceof ShakeItem)) return;
        CompoundTag tag = NbtCompat.getTag(stack);
        if (tag != null && tag.getBooleanOr("isCoalFuel", false)) {
            cir.setReturnValue(true);
        }
    }

    /**
     * Return the correct per-stack burn time for coal-infused shakes.
     * Reads {@code coalFuelBurnTime} from NBT (written by the Mixer;
     * longer when mixed with Longevity Apple).
     */
    @Inject(method = "burnDuration", at = @At("RETURN"), cancellable = true)
    private void uam_coalShakeFuel(ItemStack stack,
                                   CallbackInfoReturnable<Integer> cir) {
        // Only intercept shake items — everything else uses its own registration path
        if (!(stack.getItem() instanceof ShakeItem)) return;
        // 0 for a non-coal shake, so isFuel() returns false
        cir.setReturnValue(ShakeItem.burnTimeOf(NbtCompat.getTag(stack)));
    }
}
