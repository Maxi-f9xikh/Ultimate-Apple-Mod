package de.maxi.ultimate_apple_mod.mixin;

import de.maxi.ultimate_apple_mod.Magnet;
import net.minecraft.world.entity.item.PrimedTnt;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Magnet Apple: what normal TNT blows up goes straight into the inventory. */
@Mixin(PrimedTnt.class)
public class MagnetTntMixin {

    @Inject(method = "explode", at = @At("RETURN"))
    private void uam_collectDrops(CallbackInfo ci) {
        PrimedTnt tnt = (PrimedTnt) (Object) this;
        Magnet.exploded(tnt, tnt.getOwner(), 4);
    }
}
