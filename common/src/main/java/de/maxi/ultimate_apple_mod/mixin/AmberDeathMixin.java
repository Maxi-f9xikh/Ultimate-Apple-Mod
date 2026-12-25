package de.maxi.ultimate_apple_mod.mixin;

import de.maxi.ultimate_apple_mod.Amber;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Amber Apple: takes the inventory right before vanilla drops it. */
@Mixin(Player.class)
public class AmberDeathMixin {

    @Inject(method = "dropEquipment", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/entity/player/Inventory;dropAll()V"))
    private void uam_preserve(CallbackInfo ci) {
        Amber.preserve((Player) (Object) this);
    }
}
