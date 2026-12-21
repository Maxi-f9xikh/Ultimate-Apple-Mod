package de.maxi.ultimate_apple_mod.fabric.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import de.maxi.ultimate_apple_mod.client.RottenPlayer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** AvatarRenderer has no submit method of its own, so this one sees every living entity. */
@Mixin(LivingEntityRenderer.class)
public class PlayerRendererMixin {

    @Inject(method = "submit(Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V",
            at = @At("HEAD"))
    private void uam_scalePlayer(LivingEntityRenderState state, PoseStack poseStack,
                                 SubmitNodeCollector nodes, CameraRenderState camera, CallbackInfo ci) {
        if (state instanceof AvatarRenderState player) RottenPlayer.scale(player, poseStack);
    }
}
