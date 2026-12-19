package de.maxi.ultimate_apple_mod.fabric.mixin;

import de.maxi.ultimate_apple_mod.fabric.event.FabricLivingEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Fires the death events that Fabric API only offers from 1.19 on. */
@Mixin(LivingEntity.class)
public abstract class LivingEntityDeathMixin {

    /** Checked right where vanilla asks whether a totem saves the entity; true = death is stopped. */
    @Inject(method = "checkTotemDeathProtection", at = @At("HEAD"), cancellable = true)
    private void uam_allowDeath(DamageSource source, CallbackInfoReturnable<Boolean> cir) {
        LivingEntity self = (LivingEntity) (Object) this;
        if (self.level.isClientSide) return;
        if (!FabricLivingEvents.ALLOW_DEATH.invoker().allowDeath(self, source)) cir.setReturnValue(true);
    }

    @Inject(method = "die", at = @At("TAIL"))
    private void uam_afterDeath(DamageSource source, CallbackInfo ci) {
        LivingEntity self = (LivingEntity) (Object) this;
        if (self.level.isClientSide) return;
        FabricLivingEvents.AFTER_DEATH.invoker().afterDeath(self, source);
    }
}
