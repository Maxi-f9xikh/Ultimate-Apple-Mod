package de.maxi.ultimate_apple_mod.mixin;

import de.maxi.ultimate_apple_mod.effect.MoonGravityEffect;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Moon Gravity, see {@link MoonGravityEffect}. */
@Mixin(LivingEntity.class)
public class MoonGravityMixin {

    @Inject(method = "travel", at = @At("HEAD"))
    private void uam_glide(Vec3 input, CallbackInfo ci) {
        LivingEntity self = (LivingEntity) (Object) this;
        // the same question travel asks: isControlledByLocalInstance alone is false for players and most mobs here
        if (self.isEffectiveAi() || self.isControlledByLocalInstance()) MoonGravityEffect.glide(self);
    }

    /** A fall on the moon counts a sixth. */
    @ModifyVariable(method = "checkFallDamage", at = @At("HEAD"), argsOnly = true)
    private double uam_softFall(double y) {
        return y < 0 && MoonGravityEffect.applies((LivingEntity) (Object) this) ? y * MoonGravityEffect.GRAVITY : y;
    }
}
