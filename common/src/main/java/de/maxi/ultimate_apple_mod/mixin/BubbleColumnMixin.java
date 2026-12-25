package de.maxi.ultimate_apple_mod.mixin;

import de.maxi.ultimate_apple_mod.AirBubble;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.BubbleColumnBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Sponge Apple: a bubble column stays the way it is above the air bubble. */
@Mixin(BubbleColumnBlock.class)
public class BubbleColumnMixin {

    @Inject(method = "tick", at = @At("HEAD"), cancellable = true)
    private void uam_wait(BlockState state, ServerLevel level, BlockPos pos, RandomSource random, CallbackInfo ci) {
        if (AirBubble.holdsColumn(level, pos)) ci.cancel();
    }
}
