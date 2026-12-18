package de.maxi.ultimate_apple_mod.fabric.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import de.maxi.ultimate_apple_mod.client.RottenPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.entity.state.PlayerRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** PlayerRenderer has no render method of its own any more, so this one sees every living entity. */
@Mixin(LivingEntityRenderer.class)
public class PlayerRendererMixin {

    @Inject(method = "render(Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
            at = @At("HEAD"))
    private void uam_scalePlayer(LivingEntityRenderState state, PoseStack poseStack,
                                 MultiBufferSource buffer, int packedLight, CallbackInfo ci) {
        if (state instanceof PlayerRenderState player) RottenPlayer.scale(player, poseStack);
    }
}
