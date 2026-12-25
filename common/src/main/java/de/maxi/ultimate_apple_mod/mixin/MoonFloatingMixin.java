package de.maxi.ultimate_apple_mod.mixin;

import de.maxi.ultimate_apple_mod.effect.MoonGravityEffect;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Servers kick for flying after 80 ticks in the air, Forge and NeoForge count falling as well.
 * A sixth of the gravity means six times as long in the air, so only every sixth tick counts.
 */
@Mixin(ServerGamePacketListenerImpl.class)
public class MoonFloatingMixin {

    @Shadow public ServerPlayer player;
    @Shadow private int aboveGroundTickCount;

    @Inject(method = "tick", at = @At("HEAD"))
    private void uam_moonFloats(CallbackInfo ci) {
        if (aboveGroundTickCount > 0 && player.tickCount % 6 != 0 && MoonGravityEffect.applies(player)) aboveGroundTickCount--;
    }
}
