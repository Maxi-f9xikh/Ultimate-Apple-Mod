package de.maxi.ultimate_apple_mod.mixin;

import de.maxi.ultimate_apple_mod.AirBubble;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ClipContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Sponge Apple: with an air bubble there is no water to land in, so water does not end a fall. */
@Mixin(Entity.class)
public class BubbleFallMixin {

    @Shadow public double fallDistance;
    @Unique private double uam_fall;

    /** The game looks for water on the way of everything that is fast. */
    @ModifyArg(method = "move", index = 3, at = @At(value = "INVOKE", target =
        "Lnet/minecraft/world/level/ClipContext;<init>(Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/Vec3;"
        + "Lnet/minecraft/world/level/ClipContext$Block;Lnet/minecraft/world/level/ClipContext$Fluid;Lnet/minecraft/world/entity/Entity;)V"))
    private ClipContext.Fluid uam_lookPastWater(ClipContext.Fluid fluid) {
        return AirBubble.fallsThroughWater((Entity) (Object) this) ? ClipContext.Fluid.NONE : fluid;
    }

    @Inject(method = "updateInWaterStateAndDoWaterCurrentPushing", at = @At("HEAD"))
    private void uam_beforeWater(CallbackInfo ci) {
        uam_fall = fallDistance;
    }

    @Inject(method = "updateInWaterStateAndDoWaterCurrentPushing", at = @At("RETURN"))
    private void uam_afterWater(CallbackInfo ci) {
        if (AirBubble.fallsThroughWater((Entity) (Object) this)) fallDistance = uam_fall;
    }

    /** NeoForge has its own rule for fluids here, after the one of vanilla. */
    @Inject(method = "updateInWaterStateAndDoFluidPushing", at = @At("HEAD"))
    private void uam_beforeFluids(CallbackInfoReturnable<Boolean> cir) {
        uam_fall = fallDistance;
    }

    @Inject(method = "updateInWaterStateAndDoFluidPushing", at = @At("RETURN"))
    private void uam_afterFluids(CallbackInfoReturnable<Boolean> cir) {
        Entity self = (Entity) (Object) this;
        if (AirBubble.fallsThroughWater(self) && !self.isInLava()) fallDistance = uam_fall;
    }
}
