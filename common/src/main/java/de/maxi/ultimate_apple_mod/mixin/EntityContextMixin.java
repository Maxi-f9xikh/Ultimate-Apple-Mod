package de.maxi.ultimate_apple_mod.mixin;

import de.maxi.ultimate_apple_mod.util.ContextEntity;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.shapes.EntityCollisionContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Magma Apple: lava has to know who stands on it. */
@Mixin(EntityCollisionContext.class)
public class EntityContextMixin implements ContextEntity {

    @Unique private Entity uam_entity;

    @Inject(method = "<init>(Lnet/minecraft/world/entity/Entity;)V", at = @At("RETURN"))
    private void uam_remember(Entity entity, CallbackInfo ci) {
        uam_entity = entity;
    }

    @Override
    public Entity uam_entity() {
        return uam_entity;
    }
}
