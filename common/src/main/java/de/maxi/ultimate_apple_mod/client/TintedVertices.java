package de.maxi.ultimate_apple_mod.client;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

/** Passes everything on, with every colour multiplied by this one. */
@Environment(EnvType.CLIENT)
final class TintedVertices implements VertexConsumer {
    private final VertexConsumer target;
    private final float red, green, blue, alpha;

    TintedVertices(VertexConsumer target, float red, float green, float blue, float alpha) {
        this.target = target; this.red = red; this.green = green; this.blue = blue; this.alpha = alpha;
    }

    @Override
    public VertexConsumer color(int r, int g, int b, int a) {
        target.color((int) (r * red), (int) (g * green), (int) (b * blue), (int) (a * alpha));
        return this;
    }

    @Override public VertexConsumer vertex(double x, double y, double z)  { target.vertex(x, y, z); return this; }
    @Override public VertexConsumer uv(float u, float v)                  { target.uv(u, v); return this; }
    @Override public VertexConsumer overlayCoords(int u, int v)           { target.overlayCoords(u, v); return this; }
    @Override public VertexConsumer uv2(int u, int v)                     { target.uv2(u, v); return this; }
    @Override public VertexConsumer normal(float x, float y, float z)     { target.normal(x, y, z); return this; }
    @Override public void endVertex()                                     { target.endVertex(); }
}
