package de.maxi.ultimate_apple_mod.mixin;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.Tesselator;
import de.maxi.ultimate_apple_mod.item.AppleCoreItem;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Apple Core: a bar shows how full it is. Items cannot do this by themselves in 1.16. */
@Mixin(ItemRenderer.class)
public abstract class AppleCoreBarMixin {

    @Shadow private void fillRect(BufferBuilder buffer, int x, int y, int width, int height, int red, int green, int blue, int alpha) {}

    // Before the cooldown, as with the damage bar
    @Inject(method = "renderGuiItemDecorations(Lnet/minecraft/client/gui/Font;Lnet/minecraft/world/item/ItemStack;IILjava/lang/String;)V",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Minecraft;getInstance()Lnet/minecraft/client/Minecraft;", ordinal = 0))
    private void uam_drawBar(Font font, ItemStack stack, int x, int y, String text, CallbackInfo ci) {
        if (!(stack.getItem() instanceof AppleCoreItem)) return;
        int width = AppleCoreItem.barWidth(stack);
        if (width == 0) return;
        RenderSystem.disableDepthTest();
        RenderSystem.disableTexture();
        RenderSystem.disableAlphaTest();
        RenderSystem.disableBlend();
        BufferBuilder buffer = Tesselator.getInstance().getBuilder();
        int color = AppleCoreItem.BAR_COLOR;
        fillRect(buffer, x + 2, y + 13, 13, 2, 0, 0, 0, 255);
        fillRect(buffer, x + 2, y + 13, width, 1, color >> 16 & 255, color >> 8 & 255, color & 255, 255);
        RenderSystem.enableBlend();
        RenderSystem.enableAlphaTest();
        RenderSystem.enableTexture();
        RenderSystem.enableDepthTest();
    }
}
