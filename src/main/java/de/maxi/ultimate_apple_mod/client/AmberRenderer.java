package de.maxi.ultimate_apple_mod.client;

import de.maxi.ultimate_apple_mod.item.AmberEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.block.model.ItemCameraTransforms;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.entity.Entity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.lwjgl.opengl.GL11;

import java.util.List;

/**
 * The amber: a rough translucent stone on the ground with some of the things inside. From a
 * distance a thin beam shows where it is.
 *
 * The beam is drawn after everything else ({@link #drawBeams}): the game leaves out entities in
 * parts of the world that cannot be seen, but the beam is there to find the amber behind a hill.
 */
@SideOnly(Side.CLIENT)
public class AmberRenderer extends Render<AmberEntity> {
    public static final String STONE = "ultimate_apple_mod:block/amber";
    private static final ResourceLocation BEAM = new ResourceLocation("textures/entity/beacon_beam.png");

    private static final int SIDES = 6;
    private static final float TURN = (float) (2 * Math.PI);
    /** The stone from bottom to top: height and radius of each ring, in blocks, and how much it leans. */
    private static final float[] HEIGHT = {0.01f, 0.30f, 0.80f, 1.04f};
    private static final float[] RADIUS = {0.46f, 0.56f, 0.46f, 0.24f};
    private static final float[] LEAN   = {0.00f, 0.07f, 0.13f, 0.10f};
    /** Makes the corners uneven. */
    private static final float[] UNEVEN = {1.00f, 0.84f, 1.08f, 0.90f, 1.10f, 0.86f};
    /** The beam is not there next to the stone, and complete from the second distance on. */
    private static final float BEAM_FROM = 7, BEAM_FULL = 14;
    /** Where the things are in the stone: x, y, z, angle, size. */
    private static final float[][] PLACES = {
        {0.00f, 0.60f, 0.00f, 0, 0.50f}, {0.15f, 0.34f, 0.12f, 70, 0.32f}, {-0.16f, 0.36f, -0.08f, 130, 0.32f},
        {0.07f, 0.80f, -0.09f, 215, 0.26f}, {-0.09f, 0.78f, 0.10f, 300, 0.26f}};

    public AmberRenderer(RenderManager manager) {
        super(manager);
        shadowSize = 0.5f;
    }

    @Override
    protected ResourceLocation getEntityTexture(AmberEntity amber) {
        return TextureMap.LOCATION_BLOCKS_TEXTURE;
    }

    @Override
    public void doRender(AmberEntity amber, double x, double y, double z, float yaw, float partialTicks) {
        GlStateManager.pushMatrix();
        GlStateManager.translate(x, y, z);
        GlStateManager.rotate(-amber.rotationYaw, 0, 1, 0);

        // Glows a little by itself
        int light = amber.getBrightnessForRender();
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, Math.max(light & 0xFFFF, 11 * 16), light >> 16 & 0xFFFF);
        drawThings(amber);

        bindTexture(TextureMap.LOCATION_BLOCKS_TEXTURE);
        GlStateManager.disableLighting();
        GlStateManager.enableCull();
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA,
            GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ZERO);
        TextureAtlasSprite sprite = Minecraft.getMinecraft().getTextureMapBlocks().getAtlasSprite(STONE);
        drawStone(sprite, true);
        drawStone(sprite, false);
        GlStateManager.disableBlend();
        GlStateManager.enableLighting();
        GlStateManager.popMatrix();
        super.doRender(amber, x, y, z, yaw, partialTicks);
    }

    private static void drawThings(AmberEntity amber) {
        List<ItemStack> things = amber.shownThings();
        GlStateManager.enableRescaleNormal();
        for (int i = 0; i < Math.min(things.size(), PLACES.length); i++) {
            float[] place = PLACES[i];
            GlStateManager.pushMatrix();
            GlStateManager.translate(place[0], place[1], place[2]);
            GlStateManager.rotate(place[3], 0, 1, 0);
            GlStateManager.rotate(15 + place[3] * 0.3f, 0, 0, 1);
            GlStateManager.scale(place[4], place[4], place[4]);
            Minecraft.getMinecraft().getRenderItem().renderItem(things.get(i), ItemCameraTransforms.TransformType.FIXED);
            GlStateManager.popMatrix();
        }
        GlStateManager.disableRescaleNormal();
    }

    // -- Stone --------------------------------------------------------------------------

    /** @param inside the far walls as seen through the stone, drawn darker */
    private static void drawStone(TextureAtlasSprite sprite, boolean inside) {
        BufferBuilder buffer = Tessellator.getInstance().getBuffer();
        buffer.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_TEX_COLOR);
        for (int ring = 0; ring + 1 < HEIGHT.length; ring++) {
            for (int side = 0; side < SIDES; side++) {
                face(buffer, sprite, inside, corner(ring + 1, side), corner(ring + 1, side + 1), corner(ring, side + 1), corner(ring, side),
                    side * 4, 18 - HEIGHT[ring + 1] * 15, side * 4 + 4, 18 - HEIGHT[ring] * 15);
            }
        }
        int top = HEIGHT.length - 1;
        for (int side = 0; side < SIDES; side += 2) {
            face(buffer, sprite, inside, new Vec3d(0, HEIGHT[top] + 0.02, 0),
                corner(top, side + 2), corner(top, side + 1), corner(top, side), 20, 20, 24, 24);
            face(buffer, sprite, inside, new Vec3d(0, HEIGHT[0], 0),
                corner(0, side), corner(0, side + 1), corner(0, side + 2), 20, 20, 24, 24);
        }
        Tessellator.getInstance().draw();
    }

    private static Vec3d corner(int ring, int side) {
        // The same corners in every ring give straight edges, the lean makes it look broken off
        float angle = TURN * side / SIDES;
        float radius = RADIUS[ring] * UNEVEN[side % SIDES];
        return new Vec3d(-radius * MathHelper.sin(angle), HEIGHT[ring] + LEAN[ring] * MathHelper.cos(angle - 0.6f), radius * MathHelper.cos(angle));
    }

    private static void face(BufferBuilder buffer, TextureAtlasSprite sprite, boolean inside,
                             Vec3d a, Vec3d b, Vec3d c, Vec3d d, float u0, float v0, float u1, float v1) {
        Vec3d normal = c.subtract(a).crossProduct(d.subtract(b)).normalize();
        // Without the light of the entities, so the sides get their shade here
        float shade = inside ? 1 : (float) (0.82 + 0.18 * normal.y + 0.06 * normal.x);
        int red = (int) (shade * (inside ? 0xB0 : 255)), green = (int) (shade * (inside ? 0x88 : 255)), blue = (int) (shade * (inside ? 0x78 : 255));
        Vec3d[] corners = inside ? new Vec3d[] {d, c, b, a} : new Vec3d[] {a, b, c, d};
        float[] u = {u0, u1, u1, u0};
        float[] v = inside ? new float[] {v1, v1, v0, v0} : new float[] {v0, v0, v1, v1};
        for (int i = 0; i < 4; i++) {
            buffer.pos(corners[i].x, corners[i].y, corners[i].z)
                .tex(sprite.getInterpolatedU(u[i] / 2), sprite.getInterpolatedV(v[i] / 2)) // 0 to 16
                .color(Math.min(255, red), Math.min(255, green), Math.min(255, blue), 255).endVertex();
        }
    }

    // -- Beam ---------------------------------------------------------------------------

    /** Called when the world is drawn: the beams of all ambers the game knows. */
    static void drawBeams(float partialTicks) {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.world == null || mc.getRenderViewEntity() == null) return;
        RenderManager manager = mc.getRenderManager();
        for (Entity entity : mc.world.loadedEntityList) {
            if (!(entity instanceof AmberEntity)) continue;
            double x = entity.posX - manager.viewerPosX, y = entity.posY - manager.viewerPosY, z = entity.posZ - manager.viewerPosZ;
            float distance = (float) Math.sqrt(x * x + y * y + z * z);
            float shown = MathHelper.clamp((distance - BEAM_FROM) / (BEAM_FULL - BEAM_FROM), 0, 1);
            if (shown <= 0 || !entity.isInRangeToRenderDist(distance * distance)) continue;

            GlStateManager.pushMatrix();
            GlStateManager.translate(x, y, z);
            RenderHelper.disableStandardItemLighting();
            GlStateManager.disableFog();
            GlStateManager.disableBlend();
            GlStateManager.enableCull();
            GlStateManager.depthMask(true);
            OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 240, 240);
            mc.getTextureManager().bindTexture(BEAM);
            GlStateManager.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_S, GL11.GL_REPEAT);
            GlStateManager.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_T, GL11.GL_REPEAT);
            drawBeam(entity.ticksExisted + partialTicks, 0.045f * shown * Math.max(1, distance / 20));
            GlStateManager.enableFog();
            GlStateManager.popMatrix();
        }
    }

    /** Four walls that become narrow towards the top. */
    private static void drawBeam(float time, float radius) {
        BufferBuilder buffer = Tessellator.getInstance().getBuffer();
        buffer.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_TEX_COLOR);
        int parts = 8;
        float height = (float) AmberEntity.BEAM / parts, start = 0.7f, scroll = -time * 0.02f;
        for (int part = 0; part < parts; part++) {
            float low = part * height, high = low + height;
            float lowRadius = radius * (parts - part) / parts, highRadius = radius * (parts - part - 1) / parts;
            for (int side = 0; side < 4; side++) {
                int x0 = side == 1 || side == 2 ? 1 : -1, z0 = side >= 2 ? 1 : -1;
                int x1 = side < 2 ? 1 : -1, z1 = side == 1 || side == 2 ? 1 : -1;
                vertex(buffer, x0 * highRadius, start + high, z0 * highRadius, 0, scroll + high * 0.25f);
                vertex(buffer, x1 * highRadius, start + high, z1 * highRadius, 1, scroll + high * 0.25f);
                vertex(buffer, x1 * lowRadius, start + low, z1 * lowRadius, 1, scroll + low * 0.25f);
                vertex(buffer, x0 * lowRadius, start + low, z0 * lowRadius, 0, scroll + low * 0.25f);
            }
        }
        GlStateManager.disableCull();
        Tessellator.getInstance().draw();
        GlStateManager.enableCull();
    }

    private static void vertex(BufferBuilder buffer, float x, float y, float z, float u, float v) {
        buffer.pos(x, y, z).tex(u, v).color(0xFF, 0xC0, 0x4A, 0xFF).endVertex();
    }
}
