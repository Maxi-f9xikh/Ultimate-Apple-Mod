package de.maxi.ultimate_apple_mod.mixin;

import de.maxi.ultimate_apple_mod.block.CooledLavaBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.EntityCollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Magma Apple: lava carries whoever may walk on it, also before the server has cooled it. A player moves on
 * their own screen, so without this they would sink into the lava ahead whenever the server stutters.
 */
@Mixin(LiquidBlock.class)
public class MagmaFloorMixin {

    @Inject(method = "getCollisionShape", at = @At("HEAD"), cancellable = true)
    private void uam_carry(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context, CallbackInfoReturnable<VoxelShape> cir) {
        if (context instanceof EntityCollisionContext entity && CooledLavaBlock.isLavaSource(state)
                && CooledLavaBlock.carries(entity.getEntity()) && context.isAbove(Shapes.block(), pos, true)
                && level.getFluidState(pos.above()).isEmpty()) {
            cir.setReturnValue(Shapes.block());
        }
    }
}
