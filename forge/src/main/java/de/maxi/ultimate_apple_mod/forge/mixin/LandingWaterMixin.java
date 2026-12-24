package de.maxi.ultimate_apple_mod.forge.mixin;

import de.maxi.ultimate_apple_mod.AirBubble;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Sponge Apple: when something lands, NeoForge looks for water with a method of its own. See BubbleFallMixin. */
@Mixin(Entity.class)
public class LandingWaterMixin {

    @Shadow public double fallDistance;
    @Unique private double uam_landingFall;

    @Inject(method = "updateInWaterStateAndDoWaterCurrentPushing(Z)V", at = @At("HEAD"), require = 0)
    private void uam_beforeWater(boolean push, CallbackInfo ci) {
        uam_landingFall = fallDistance;
    }

    @Inject(method = "updateInWaterStateAndDoWaterCurrentPushing(Z)V", at = @At("RETURN"), require = 0)
    private void uam_afterWater(boolean push, CallbackInfo ci) {
        if (AirBubble.fallsThroughWater((Entity) (Object) this)) fallDistance = uam_landingFall;
    }
}
