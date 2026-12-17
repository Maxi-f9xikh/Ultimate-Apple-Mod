package de.maxi.ultimate_apple_mod.mixin;

import de.maxi.ultimate_apple_mod.ModRegistries;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Shrinks the player's bounding box to 0.25 × 0.6 when Curse of Rotten is active,
 * allowing the player to pass through a 1-block-tall gap.
 *
 * <p><b>Why Player.class (not LivingEntity):</b>
 * {@code Player} overrides {@code getDimensions(Pose)} with a hardcoded POSES map
 * that never calls {@code super.getDimensions()}.  A mixin on {@code LivingEntity}
 * therefore never fires for player entities.  Targeting {@code Player} directly
 * ensures the injection fires for every pose look-up, including the
 * {@code canEnterPose()} checks inside {@code updatePlayerPose()}.
 */
@Mixin(Player.class)
public class LivingEntitySizeMixin {

    /** Standing eye height (1.62) times the render scale of the shrunken player (0.35). */
    private static final float ROTTEN_EYE_HEIGHT = 1.62f * 0.35f;

    @Inject(method = "getDimensions", at = @At("RETURN"), cancellable = true)
    private void uam_shrinkWhenCursed(Pose pose, CallbackInfoReturnable<EntityDimensions> cir) {
        try {
            if (ModRegistries.CURSE_OF_ROTTEN == null) return;
            if (((Player) (Object) this).hasEffect(ModRegistries.CURSE_OF_ROTTEN.get())) {
                cir.setReturnValue(EntityDimensions.scalable(0.25f, 0.6f));
            }
        } catch (NullPointerException ignored) {}
    }

    /**
     * Lowers the camera to match. {@code Player} returns fixed eye heights per pose that ignore
     * the dimensions above, so without this the view stays in the ceiling of a 1-block gap.
     */
    @Inject(method = "getStandingEyeHeight", at = @At("RETURN"), cancellable = true)
    private void uam_lowerEyesWhenCursed(Pose pose, EntityDimensions dimensions, CallbackInfoReturnable<Float> cir) {
        try {
            if (ModRegistries.CURSE_OF_ROTTEN == null) return;
            if (((Player) (Object) this).hasEffect(ModRegistries.CURSE_OF_ROTTEN.get())) {
                cir.setReturnValue(ROTTEN_EYE_HEIGHT);
            }
        } catch (NullPointerException ignored) {}
    }
}
