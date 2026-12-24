package de.maxi.ultimate_apple_mod.mixin;

import de.maxi.ultimate_apple_mod.AirBubble;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Sponge Apple: with an air bubble there is no water to land in, so water does not end a fall. */
@Mixin(Entity.class)
public class BubbleFallMixin {

    @Shadow public float fallDistance;
    @Unique private float uam_fall;

    @Inject(method = "updateInWaterStateAndDoWaterCurrentPushing", at = @At("HEAD"))
    private void uam_beforeWater(CallbackInfo ci) {
        uam_fall = fallDistance;
    }

    @Inject(method = "updateInWaterStateAndDoWaterCurrentPushing", at = @At("RETURN"))
    private void uam_afterWater(CallbackInfo ci) {
        if (AirBubble.fallsThroughWater((Entity) (Object) this)) fallDistance = uam_fall;
    }
}
