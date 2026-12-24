package de.maxi.ultimate_apple_mod.mixin;

import de.maxi.ultimate_apple_mod.Amber;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Amber Apple: a Totem of Undying removes all effects, but this one was not used up. */
@Mixin(LivingEntity.class)
public class AmberTotemMixin {

    @Unique private MobEffectInstance uam_amber;

    @Inject(method = "checkTotemDeathProtection", at = @At("HEAD"))
    private void uam_before(DamageSource source, CallbackInfoReturnable<Boolean> cir) {
        uam_amber = Amber.protection((LivingEntity) (Object) this);
    }

    @Inject(method = "checkTotemDeathProtection", at = @At("RETURN"))
    private void uam_after(DamageSource source, CallbackInfoReturnable<Boolean> cir) {
        LivingEntity saved = (LivingEntity) (Object) this;
        if (cir.getReturnValue() && uam_amber != null && !Amber.isProtected(saved)) saved.addEffect(uam_amber);
    }
}
