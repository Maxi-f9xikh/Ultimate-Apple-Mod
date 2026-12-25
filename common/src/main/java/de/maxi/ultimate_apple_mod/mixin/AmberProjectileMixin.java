package de.maxi.ultimate_apple_mod.mixin;

import de.maxi.ultimate_apple_mod.item.AmberEntity;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.Projectile;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Before 1.19.4 there is no canBeHitByProjectile: without this, arrows would hit the amber. */
@Mixin(Projectile.class)
public abstract class AmberProjectileMixin {
    @Inject(method = "canHitEntity", at = @At("HEAD"), cancellable = true)
    private void uam$passAmber(Entity target, CallbackInfoReturnable<Boolean> info) {
        if (target instanceof AmberEntity) info.setReturnValue(false);
    }
}
