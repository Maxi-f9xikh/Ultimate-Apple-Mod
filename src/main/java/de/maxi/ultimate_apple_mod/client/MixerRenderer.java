package de.maxi.ultimate_apple_mod.client;

import de.maxi.ultimate_apple_mod.block.MixerBlock;
import de.maxi.ultimate_apple_mod.block.MixerMotion;
import de.maxi.ultimate_apple_mod.block.MixerTileEntity;
import de.maxi.ultimate_apple_mod.config.ModOption;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import org.lwjgl.opengl.GL11;

/**
 * Everything that moves in the Mixer. While it runs the block has no model, so this draws the
 * whole Mixer and shakes it; the liquid rises and swirls in both colours and the foam on top
 * dissolves afterwards. The two ingredients turn in the jar while it waits.
 * Adaptation for 1.12.2: boxes with the block textures instead of the single liquid pixels.
 */
public class MixerRenderer extends TileEntitySpecialRenderer<MixerTileEntity> {
    public static final String FOAM = "ultimate_apple_mod:block/mixer_foam";
    public static final String RAINBOW = "ultimate_apple_mod:block/mixer_liquid_rainbow";
    public static final String RAINBOW_UPPER = "ultimate_apple_mod:block/mixer_liquid_upper_rainbow";
    /** Where the sides and the top of the liquid are in its texture: u, v, u, v. */
    private static final int[] WHOLE = {0, 0, 16, 16}, LIQUID_SIDE = {0, 0, 7, 8}, LIQUID_TOP = {8, 0, 15, 7};
    private static final double DETAIL_DISTANCE = 48;
    private static final float FOAM_TIME = 50;

    private static TextureAtlasSprite sprite(String name) {
        return Minecraft.getMinecraft().getTextureMapBlocks().getAtlasSprite("ultimate_apple_mod:block/" + name);
    }

    @Override
    public boolean isGlobalRenderer(MixerTileEntity te) {
        return true;
    }

    @Override
    public void render(MixerTileEntity mixer, double x, double y, double z, float partialTicks, int destroyStage, float alpha) {
        if (mixer.getWorld() == null) return;
        IBlockState state = mixer.getWorld().getBlockState(mixer.getPos());
        if (!(state.getBlock() instanceof MixerBlock)) return;
        boolean mixing = state.getValue(MixerBlock.MIXING);
        boolean details = ModOption.MIXER_ANIMATION.isOn() && mixer.getDistanceSq(rendererDispatcher.entityX,
            rendererDispatcher.entityY, rendererDispatcher.entityZ) < DETAIL_DISTANCE * DETAIL_DISTANCE;
        MixerMotion motion = mixer.motion(mixing ? partialTicks : 0);

        int light = mixer.getWorld().getCombinedLight(mixer.getPos(), 0);
        GlStateManager.pushMatrix();
        GlStateManager.translate(x, y, z);
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, (light & 0xFFFF), (light >> 16 & 0xFFFF));

        if (mixing && details) shake(motion);

        if (details && state.getValue(MixerBlock.HAS_JAR) && !state.getValue(MixerBlock.HAS_SHAKE)) {
            drawIngredient(mixer.getShownFirst(), -1.5f, -0.9f, 25, motion);
            drawIngredient(mixer.getShownSecond(), 1.5f, 0.9f, 25, motion);
        }

        bindTexture(TextureMap.LOCATION_BLOCKS_TEXTURE);
        GlStateManager.disableLighting();
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA,
            GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ZERO);
        if (mixing) {
            drawBody();
            drawLiquid(mixer, motion, details);
            drawJar();
            drawLid();
        } else if (!state.getValue(MixerBlock.HAS_SHAKE) && mixer.hasAfterglow()) {
            drawLiquid(mixer, motion, details);
        }
        if (!mixing && state.getValue(MixerBlock.HAS_SHAKE) && mixer.isTopRainbow()) drawRainbow(mixer);
        if (!mixing && state.getValue(MixerBlock.HAS_SHAKE) && details) {
            float age = mixer.getTicksSinceMixing() - 5 + partialTicks;
            if (age >= 0 && age < FOAM_TIME) drawFoam(mixer, 1.0f - age / FOAM_TIME);
        }
        GlStateManager.disableBlend();
        GlStateManager.enableLighting();
        GlStateManager.popMatrix();
    }

    /** The whole Mixer shakes, more the faster it turns. */
    private void shake(MixerMotion motion) {
        float speed = motion.speed();
        float t = motion.turns() * 6.2831855f;
        GlStateManager.translate(0.5, 0, 0.5);
        GlStateManager.translate(Math.sin(t * 3.1f) * 0.012 * speed, 0, Math.cos(t * 2.3f) * 0.012 * speed);
        GlStateManager.rotate((float) Math.sin(t * 2.0f) * 1.2f * speed, 0, 0, 1);
        GlStateManager.translate(-0.5, 0, -0.5);
    }

    private void drawIngredient(ItemStack stack, float dx, float phase, float height, MixerMotion motion) {
        if (stack.isEmpty()) return;
        float turns = motion.turns() * 360f;
        GlStateManager.pushMatrix();
        GlStateManager.translate(0.5 + dx / 16.0, 12.5 / 16.0 + (motion.part() * 0.0), 0.5);
        GlStateManager.rotate(turns + phase * 40f, 0, 1, 0);
        GlStateManager.scale(0.38f, 0.38f, 0.38f);
        RenderHelper.enableStandardItemLighting();
        GlStateManager.enableLighting();
        Minecraft.getMinecraft().getRenderItem().renderItem(stack, net.minecraft.client.renderer.block.model.ItemCameraTransforms.TransformType.FIXED);
        GlStateManager.disableLighting();
        RenderHelper.disableStandardItemLighting();
        GlStateManager.popMatrix();
    }

    // ---- boxes ----------------------------------------------------------------

    private void drawBody() {
        box(2, 0, 2, 14, 2, 14, sprite("mixer_dark"), 0xFFFFFFFF);
        box(3, 2, 3, 13, 8, 13, sprite("mixer_body"), 0xFFFFFFFF);
        box(4, 8, 4, 12, 11, 12, sprite("mixer_dark"), 0xFFFFFFFF);
    }

    private void drawJar() {
        TextureAtlasSprite jar = sprite("mixer_jar");
        box(4, 11, 4, 12, 21, 12, jar, 0xB0FFFFFF);
    }

    private void drawLid() {
        TextureAtlasSprite lid = sprite("mixer_lid");
        box(3.5f, 20.5f, 3.5f, 12.5f, 21.5f, 12.5f, lid, 0xFFFFFFFF);
        box(6.5f, 21.5f, 6.5f, 9.5f, 22f, 9.5f, lid, 0xFFFFFFFF);
    }

    /** The liquid rises with the progress and swirls in both colours. */
    private void drawLiquid(MixerTileEntity mixer, MixerMotion motion, boolean details) {
        float fill = mixer.getWorld().getBlockState(mixer.getPos()).getValue(MixerBlock.MIXING) ? Math.max(0.15f, motion.part()) : 1.0f;
        float height = 8 * fill;
        TextureAtlasSprite liquid = sprite(mixer.isBottomRainbow() ? "mixer_liquid_rainbow" : "mixer_liquid");
        TextureAtlasSprite upper = sprite(mixer.isTopRainbow() ? "mixer_liquid_rainbow" : "mixer_liquid_upper");
        int top = 0xFF000000 | mixer.getLiquidTop();
        int bottom = 0xFF000000 | mixer.getLiquidBottom();
        float turns = motion.turns() * 6.2831855f;
        int slices = details ? 8 : 1;
        float sliceHeight = height / slices;
        for (int i = 0; i < slices; i++) {
            float swirl = details ? (float) Math.sin(turns * 2 + i * 0.9f) * 0.35f : 0;
            boolean upperSlice = ((i + (int) Math.floor(turns * 0.5f)) & 1) == 0;
            int color = upperSlice ? top : bottom;
            float y0 = 11 + i * sliceHeight;
            box(4.5f + swirl, y0, 4.5f - swirl, 11.5f + swirl, y0 + sliceHeight, 11.5f - swirl,
                upperSlice ? upper : liquid, color);
        }
    }

    /** The block model only knows tints, so the rainbow is drawn over its liquid, a little bigger. */
    private void drawRainbow(MixerTileEntity mixer) {
        TextureAtlasSprite lower = sprite(mixer.isBottomRainbow() ? "mixer_liquid_rainbow" : "mixer_liquid");
        box(4.48f, 11, 4.48f, 11.52f, 19.02f, 11.52f, lower, 0xFF000000 | mixer.getLiquidBottom(), LIQUID_SIDE, LIQUID_TOP);
        box(4.48f, 11, 4.48f, 11.52f, 19.02f, 11.52f, sprite("mixer_liquid_upper_rainbow"), 0xFFFFFFFF, LIQUID_SIDE, LIQUID_TOP);
    }

    private void drawFoam(MixerTileEntity mixer, float strength) {
        bindTexture(TextureMap.LOCATION_BLOCKS_TEXTURE);
        int top = mixer.getLiquidTop(), bottom = mixer.getLiquidBottom();
        int foam = mixColor(mixColor(top, bottom, 0.5f), 0xFFFFFF, 0.62f);
        int alpha = (int) (255 * strength);
        TextureAtlasSprite sprite = Minecraft.getMinecraft().getTextureMapBlocks().getAtlasSprite(FOAM);
        box(4.5f, 19f, 4.5f, 11.5f, 19.5f + 0.5f * strength, 11.5f, sprite, alpha << 24 | foam);
    }

    private static int mixColor(int a, int b, float part) {
        int result = 0;
        for (int shift = 0; shift <= 16; shift += 8) {
            int from = a >> shift & 255, to = b >> shift & 255;
            result |= Math.round(from + (to - from) * part) << shift;
        }
        return result;
    }

    /** A box with the whole texture on every side, coordinates in sixteenths of a block. */
    private static void box(float x0, float y0, float z0, float x1, float y1, float z1, TextureAtlasSprite s, int argb) {
        box(x0, y0, z0, x1, y1, z1, s, argb, WHOLE, WHOLE);
    }

    private static void box(float x0, float y0, float z0, float x1, float y1, float z1, TextureAtlasSprite s, int argb,
                            int[] side, int[] top) {
        float a = (argb >> 24 & 255) / 255f, r = (argb >> 16 & 255) / 255f, g = (argb >> 8 & 255) / 255f, b = (argb & 255) / 255f;
        float u0 = s.getInterpolatedU(side[0]), u1 = s.getInterpolatedU(side[2]);
        float v0 = s.getInterpolatedV(side[1]), v1 = s.getInterpolatedV(side[3]);
        x0 /= 16; y0 /= 16; z0 /= 16; x1 /= 16; y1 /= 16; z1 /= 16;
        Tessellator tess = Tessellator.getInstance();
        BufferBuilder buf = tess.getBuffer();
        buf.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_TEX_COLOR);
        // north (z0), south (z1), west (x0), east (x1), down, up with simple side shading
        quad(buf, x0, y1, z0, x1, y1, z0, x1, y0, z0, x0, y0, z0, u0, v0, u1, v1, r * .8f, g * .8f, b * .8f, a);
        quad(buf, x1, y1, z1, x0, y1, z1, x0, y0, z1, x1, y0, z1, u0, v0, u1, v1, r * .8f, g * .8f, b * .8f, a);
        quad(buf, x0, y1, z1, x0, y1, z0, x0, y0, z0, x0, y0, z1, u0, v0, u1, v1, r * .6f, g * .6f, b * .6f, a);
        quad(buf, x1, y1, z0, x1, y1, z1, x1, y0, z1, x1, y0, z0, u0, v0, u1, v1, r * .6f, g * .6f, b * .6f, a);
        quad(buf, x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1, u0, v0, u1, v1, r * .5f, g * .5f, b * .5f, a);
        quad(buf, x0, y1, z1, x1, y1, z1, x1, y1, z0, x0, y1, z0, s.getInterpolatedU(top[0]), s.getInterpolatedV(top[1]),
            s.getInterpolatedU(top[2]), s.getInterpolatedV(top[3]), r, g, b, a);
        tess.draw();
    }

    private static void quad(BufferBuilder buf, float ax, float ay, float az, float bx, float by, float bz,
                             float cx, float cy, float cz, float dx, float dy, float dz,
                             float u0, float v0, float u1, float v1, float r, float g, float b, float a) {
        buf.pos(ax, ay, az).tex(u0, v0).color(r, g, b, a).endVertex();
        buf.pos(bx, by, bz).tex(u1, v0).color(r, g, b, a).endVertex();
        buf.pos(cx, cy, cz).tex(u1, v1).color(r, g, b, a).endVertex();
        buf.pos(dx, dy, dz).tex(u0, v1).color(r, g, b, a).endVertex();
    }
}
