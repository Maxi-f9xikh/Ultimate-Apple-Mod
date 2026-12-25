package de.maxi.ultimate_apple_mod.mixin;

import de.maxi.ultimate_apple_mod.effect.MoonGravityEffect;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Moon Gravity: a fall on the moon counts a sixth, see {@link MoonGravityEffect}. */
@Mixin(Entity.class)
public class MoonFallMixin {

    @ModifyVariable(method = "updateFallDistanceAndCheckFallDamage", at = @At("HEAD"), argsOnly = true)
    private double uam_softFall(double y) {
        return y < 0 && (Object) this instanceof LivingEntity living && MoonGravityEffect.applies(living) ? y * MoonGravityEffect.GRAVITY : y;
    }
}
