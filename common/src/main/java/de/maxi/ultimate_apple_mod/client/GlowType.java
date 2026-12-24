package de.maxi.ultimate_apple_mod.client;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;

/**
 * Translucent, always bright, seen from both sides and without a shadow on whatever is behind it.
 * Later versions of the game have this as "entity translucent emissive".
 */
@Environment(EnvType.CLIENT)
final class GlowType extends RenderType {

    static RenderType of(ResourceLocation texture) {
        return create("ultimate_apple_mod_glow", DefaultVertexFormat.NEW_ENTITY, 7, 256, false, true,
            CompositeState.builder()
                .setTextureState(new TextureStateShard(texture, false, false))
                .setTransparencyState(TRANSLUCENT_TRANSPARENCY)
                .setAlphaState(DEFAULT_ALPHA)
                .setCullState(NO_CULL)
                .setWriteMaskState(COLOR_WRITE)
                .setShadeModelState(SMOOTH_SHADE)
                .createCompositeState(false));
    }

    private GlowType() {
        super(null, null, 0, 0, false, false, null, null);
    }
}
