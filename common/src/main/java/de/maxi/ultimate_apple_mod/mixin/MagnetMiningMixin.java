package de.maxi.ultimate_apple_mod.mixin;

import de.maxi.ultimate_apple_mod.Magnet;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerPlayerGameMode;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Magnet Apple: the drops of a mined block go straight into the inventory. */
@Mixin(ServerPlayerGameMode.class)
public class MagnetMiningMixin {

    @Shadow @Final protected ServerPlayer player;

    @Inject(method = "destroyBlock", at = @At("RETURN"))
    private void uam_collectDrops(BlockPos pos, CallbackInfoReturnable<Boolean> cir) {
        if (cir.getReturnValue()) Magnet.mined(player, pos);
    }
}
