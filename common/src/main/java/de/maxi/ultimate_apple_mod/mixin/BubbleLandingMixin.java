package de.maxi.ultimate_apple_mod.mixin;

import de.maxi.ultimate_apple_mod.AirBubble;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Sponge Apple: the depth of the sea does not count for the fall. Called for every step, before the landing. */
@Mixin(LivingEntity.class)
public class BubbleLandingMixin {

    @Inject(method = "checkFallDamage", at = @At("HEAD"))
    private void uam_limitFall(double y, boolean onGround, BlockState state, BlockPos pos, CallbackInfo ci) {
        Entity self = (Entity) (Object) this;
        if (AirBubble.fallsThroughWater(self)) AirBubble.limitFall((ServerPlayer) self);
    }
}
