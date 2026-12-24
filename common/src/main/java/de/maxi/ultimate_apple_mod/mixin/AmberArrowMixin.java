package de.maxi.ultimate_apple_mod.mixin;

import de.maxi.ultimate_apple_mod.item.AmberEntity;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.Projectile;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Amber can be clicked, but nothing that is shot or thrown hits it. */
@Mixin(Projectile.class)
public class AmberArrowMixin {

    @Inject(method = "canHitEntity", at = @At("HEAD"), cancellable = true)
    private void uam_passAmber(Entity target, CallbackInfoReturnable<Boolean> cir) {
        if (target instanceof AmberEntity) cir.setReturnValue(false);
    }
}
