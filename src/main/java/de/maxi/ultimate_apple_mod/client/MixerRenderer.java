package de.maxi.ultimate_apple_mod.client;

import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.BlockPos;
import net.minecraft.client.renderer.BlockRendererDispatcher;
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
 * Adaptation for 1.12.2: rows of the liquid instead of its single pixels.
 */
public class MixerRenderer extends TileEntitySpecialRenderer<MixerTileEntity> {
    public static final String FOAM = "ultimate_apple_mod:block/mixer_foam";
    public static final String RAINBOW = "ultimate_apple_mod:block/mixer_liquid_rainbow";
    public static final String RAINBOW_UPPER = "ultimate_apple_mod:block/mixer_liquid_upper_rainbow";
    /** Where the whole texture and the top of the liquid are in its texture: u, v, u, v. */
    private static final float[] WHOLE = {0, 0, 16, 16}, LIQUID_TOP = {8, 0, 15, 7};
    /** The liquid is as high as its texture: rows of pixels from the floor of the jar upwards. */
    private static final int ROWS = 16;
    private static final float FLOOR = 8.5f, PIXEL = 0.6f;
    /** The steps of the jar: their first row of pixels, and half the width of the liquid in them. */
    private static final int[] STEP_ROW = {0, 5, 10};
    private static final float[] STEP_WIDTH = {3.25f, 3.75f, 4.25f};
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

        if (mixing) {
            bindTexture(TextureMap.LOCATION_BLOCKS_TEXTURE);
            GlStateManager.disableLighting();
            drawModel(mixer, state);
            GlStateManager.enableLighting();
            OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, (light & 0xFFFF), (light >> 16 & 0xFFFF));
        }
        turn(state);
        float height = liquidHeight(mixing, motion);
        if (details && state.getValue(MixerBlock.HAS_JAR) && !state.getValue(MixerBlock.HAS_SHAKE)) {
            drawIngredient(mixer.getShownFirst(), -1.5f, -0.9f, height, motion);
            drawIngredient(mixer.getShownSecond(), 1.5f, 0.9f, height, motion);
        }

        bindTexture(TextureMap.LOCATION_BLOCKS_TEXTURE);
        GlStateManager.disableLighting();
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA,
            GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ZERO);
        if (mixing || !state.getValue(MixerBlock.HAS_SHAKE) && mixer.hasAfterglow()) drawLiquid(mixer, motion, height);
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
        GlStateManager.translate(0.5 + dx / 16.0, MathHelper.clamp(FLOOR + height * PIXEL + 0.8f, 10.7f, 18.6f) / 16.0, 0.5);
        GlStateManager.rotate(turns + phase * 40f, 0, 1, 0);
        GlStateManager.scale(0.38f, 0.38f, 0.38f);
        RenderHelper.enableStandardItemLighting();
        GlStateManager.enableLighting();
        Minecraft.getMinecraft().getRenderItem().renderItem(stack, net.minecraft.client.renderer.block.model.ItemCameraTransforms.TransformType.FIXED);
        GlStateManager.disableLighting();
        RenderHelper.disableStandardItemLighting();
        GlStateManager.popMatrix();
    }

    // ---- the Mixer itself -----------------------------------------------------

    /** The block model of the running Mixer, already turned the way it was placed. */
    private void drawModel(MixerTileEntity mixer, IBlockState state) {
        BlockPos pos = mixer.getPos();
        BlockRendererDispatcher blocks = Minecraft.getMinecraft().getBlockRendererDispatcher();
        BufferBuilder buffer = Tessellator.getInstance().getBuffer();
        buffer.begin(GL11.GL_QUADS, DefaultVertexFormats.BLOCK);
        buffer.setTranslation(-pos.getX(), -pos.getY(), -pos.getZ());
        blocks.getBlockModelRenderer().renderModel(mixer.getWorld(), blocks.getModelForState(state), state, pos, buffer, false);
        buffer.setTranslation(0, 0, 0);
        Tessellator.getInstance().draw();
    }

    /** What follows is meant for a Mixer that faces north. */
    private static void turn(IBlockState state) {
        GlStateManager.translate(0.5, 0, 0.5);
        GlStateManager.rotate(180 - state.getValue(MixerBlock.FACING).getHorizontalAngle(), 0, 1, 0);
        GlStateManager.translate(-0.5, 0, -0.5);
    }

    /** A little bigger than the liquid of the model, so it lies on top of it. */
    private static void enlarge(float size) {
        GlStateManager.translate(0.5, 13.3 / 16, 0.5);
        GlStateManager.scale(size, size, size);
        GlStateManager.translate(-0.5, -13.3 / 16, -0.5);
    }

    // ---- liquid ---------------------------------------------------------------

    private static int step(int row) {
        return row < STEP_ROW[1] ? 0 : row < STEP_ROW[2] ? 1 : 2;
    }

    /** Some rows of the liquid, all in the same step of the jar. */
    private static void drawRows(int from, float to, TextureAtlasSprite sprite, int argb) {
        float width = STEP_WIDTH[step(from)];
        box(8 - width, FLOOR + from * PIXEL, 8 - width, 8 + width, FLOOR + to * PIXEL, 8 + width, sprite, argb,
            new float[] {0, (ROWS - to) / 2, 7, (ROWS - from) / 2f}, LIQUID_TOP);
    }

    /** The height of the liquid in rows. */
    private static float liquidHeight(boolean mixing, MixerMotion motion) {
        return ROWS * (mixing ? Math.max(0.15f, motion.part()) : 1.0f);
    }

    /** The liquid rises with the progress and swirls in both colours. */
    private void drawLiquid(MixerTileEntity mixer, MixerMotion motion, float height) {
        TextureAtlasSprite lower = sprite(mixer.isBottomRainbow() ? "mixer_liquid_rainbow" : "mixer_liquid");
        TextureAtlasSprite upper = sprite(mixer.isTopRainbow() ? "mixer_liquid_upper_rainbow" : "mixer_liquid_upper");
        int top = 0xFF000000 | (mixer.isTopRainbow() ? 0xFFFFFF : mixer.getLiquidTop());
        int bottom = 0xFF000000 | mixer.getLiquidBottom();
        float turns = motion.turns() * 6.2831855f;
        for (int row = 0; row < height; row++) {
            float to = Math.min(row + 1, height);
            // Both textures together cover the jar. Which colour is where moves up and down
            boolean swapped = Math.sin(turns * 2 + row * 0.7f) > 0.2f;
            drawRows(row, to, lower, swapped ? top : bottom);
            drawRows(row, to, upper, swapped ? bottom : top);
        }
    }

    /** The block model only knows tints, so the rainbow is drawn over its liquid. */
    private void drawRainbow(MixerTileEntity mixer) {
        TextureAtlasSprite lower = sprite(mixer.isBottomRainbow() ? "mixer_liquid_rainbow" : "mixer_liquid");
        GlStateManager.pushMatrix();
        enlarge(1.006f);
        for (int step = 0; step < STEP_ROW.length; step++) {
            int from = STEP_ROW[step], to = step + 1 < STEP_ROW.length ? STEP_ROW[step + 1] : ROWS;
            drawRows(from, to, lower, 0xFF000000 | mixer.getLiquidBottom());
            drawRows(from, to, sprite("mixer_liquid_upper_rainbow"), 0xFFFFFFFF);
        }
        GlStateManager.popMatrix();
    }

    private void drawFoam(MixerTileEntity mixer, float strength) {
        bindTexture(TextureMap.LOCATION_BLOCKS_TEXTURE);
        int top = mixer.getLiquidTop(), bottom = mixer.getLiquidBottom();
        int foam = mixColor(mixColor(top, bottom, 0.5f), 0xFFFFFF, 0.62f);
        int alpha = (int) (255 * strength);
        TextureAtlasSprite sprite = Minecraft.getMinecraft().getTextureMapBlocks().getAtlasSprite(FOAM);
        float width = STEP_WIDTH[2], surface = FLOOR + ROWS * PIXEL;
        GlStateManager.pushMatrix();
        enlarge(1.015f);
        box(8 - width, surface - 0.3f, 8 - width, 8 + width, surface + 0.5f * strength, 8 + width, sprite, alpha << 24 | foam);
        GlStateManager.popMatrix();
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
                            float[] side, float[] top) {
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
