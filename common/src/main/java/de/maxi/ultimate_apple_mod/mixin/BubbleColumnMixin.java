package de.maxi.ultimate_apple_mod.mixin;

import de.maxi.ultimate_apple_mod.AirBubble;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BubbleColumnBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Random;

/**
 * Sponge Apple: a bubble column stays the way it is above the air bubble. Up to 1.16 it turns into water
 * as soon as a block next to it changes, later versions do that in the tick.
 */
@Mixin(BubbleColumnBlock.class)
public class BubbleColumnMixin {

    @Inject(method = "updateShape", at = @At("HEAD"), cancellable = true)
    private void uam_stay(BlockState state, Direction direction, BlockState neighbor, LevelAccessor level,
                          BlockPos pos, BlockPos neighborPos, CallbackInfoReturnable<BlockState> cir) {
        if (AirBubble.holdsColumn(level, pos)) cir.setReturnValue(state);
    }

    /** Looks again after the wait: the ground below the column can be gone by now. */
    @Inject(method = "tick", at = @At("HEAD"), cancellable = true)
    private void uam_wait(BlockState state, ServerLevel level, BlockPos pos, Random random, CallbackInfo ci) {
        if (AirBubble.holdsColumn(level, pos)) {
            ci.cancel();
        } else if (!state.canSurvive(level, pos)) {
            level.setBlock(pos, Blocks.WATER.defaultBlockState(), 3);
            ci.cancel();
        }
    }
}
