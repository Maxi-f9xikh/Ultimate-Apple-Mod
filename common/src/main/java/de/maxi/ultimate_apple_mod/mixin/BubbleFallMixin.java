package de.maxi.ultimate_apple_mod.mixin;

import de.maxi.ultimate_apple_mod.AirBubble;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityFluidInteraction;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Sponge Apple: with an air bubble there is no water to land in, so water does not end a fall. */
@Mixin(Entity.class)
public class BubbleFallMixin {

    /** 0 in water, and also if there was water on the way of the last step. Lava halves the fall as always. */
    @Redirect(method = "updateFallDistanceAndCheckFallDamage", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/entity/EntityFluidInteraction;getFallDistanceMultiplier()F"))
    private float uam_noWater(EntityFluidInteraction fluids) {
        Entity self = (Entity) (Object) this;
        float multiplier = fluids.getFallDistanceMultiplier();
        if (multiplier != 0 || !AirBubble.fallsThroughWater(self)) return multiplier;
        return self.isInLava() ? 0.5f : 1;
    }
}
