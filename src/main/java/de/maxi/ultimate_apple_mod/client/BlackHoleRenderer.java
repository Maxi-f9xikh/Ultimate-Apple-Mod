package de.maxi.ultimate_apple_mod.client;

import de.maxi.ultimate_apple_mod.ModRegistries;
import de.maxi.ultimate_apple_mod.item.BlackHoleEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ActiveRenderInfo;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.renderer.entity.RenderSnowball;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.lwjgl.opengl.GL11;

/**
 * The black hole: a black ball with a glowing ring around it, a tilted disc that turns, sparks
 * that spiral inwards and the swallowed blocks. All of it is calculated from the age of the
 * hole and changes smoothly, nothing flashes. While the apple still flies, it is drawn as an item.
 */
@SideOnly(Side.CLIENT)
public class BlackHoleRenderer extends Render<BlackHoleEntity> {
    private static final ResourceLocation DISC  = texture("disc");
    private static final ResourceLocation RING  = texture("ring");
    private static final ResourceLocation SPARK = texture("spark");

    private static final float BALL = 1.45f, DISC_SIZE = 4.7f, RING_SIZE = 2.9f;
    private static final float TILT_X = 17, TILT_Z = 9;
    private static final int SLICES = 24, STACKS = 14;
    private static final int SPARKS = 150, SPARK_TIME = 46;
    private static final float PI = (float) Math.PI;

    private final RenderSnowball<BlackHoleEntity> apple;

    public BlackHoleRenderer(RenderManager manager) {
        super(manager);
        this.apple = new RenderSnowball<>(manager, ModRegistries.BLACK_HOLE_APPLE.get(), Minecraft.getMinecraft().getRenderItem());
    }

    private static ResourceLocation texture(String name) {
        return new ResourceLocation("ultimate_apple_mod:textures/entity/black_hole/" + name + ".png");
    }

    @Override
    protected ResourceLocation getEntityTexture(BlackHoleEntity hole) {
        return DISC;
    }

    @Override
    public void doRender(BlackHoleEntity hole, double x, double y, double z, float yaw, float partialTicks) {
        if (!hole.isOpen()) {
            apple.doRender(hole, x, y, z, yaw, partialTicks);
            return;
        }
        float age = hole.getAge() + partialTicks;
        float power = BlackHoleEntity.power(age);

        GlStateManager.pushMatrix();
        GlStateManager.translate(x, y, z);
        GlStateManager.disableLighting();
        bindTexture(TextureMap.LOCATION_BLOCKS_TEXTURE);
        for (BlackHoleEntity.FlyingBlock block : hole.getFlyingBlocks()) drawBlock(block, age, hole.getBrightness());

        if (power >= 0.01f) {
            float lightX = OpenGlHelper.lastBrightnessX, lightY = OpenGlHelper.lastBrightnessY;
            OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 240, 240);
            // Breathes a little, slowly
            float size = power * (1 + 0.03f * MathHelper.sin(age * 0.12f));
            drawBall(BALL * size);

            GlStateManager.disableCull();
            GlStateManager.depthMask(false);
            GlStateManager.enableBlend();
            GlStateManager.tryBlendFuncSeparate(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA,
                GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ZERO);
            GlStateManager.alphaFunc(GL11.GL_GREATER, 0.003f);

            bindTexture(RING);
            GlStateManager.pushMatrix();
            boolean mirrored = renderManager.options != null && renderManager.options.thirdPersonView == 2;
            GlStateManager.rotate(180 - renderManager.playerViewY, 0, 1, 0);
            GlStateManager.rotate((mirrored ? 1 : -1) * renderManager.playerViewX, 1, 0, 0);
            square(RING_SIZE * size, 255);
            GlStateManager.popMatrix();

            bindTexture(DISC);
            // Wider while it grows, so the disc seems to contract
            float width = DISC_SIZE * size * (1.35f - 0.35f * power);
            drawDisc(width, -0.03f, age * 2.6f, 150);
            drawDisc(width * 0.82f, 0.03f, age * 5.2f + 140, 255);
            bindTexture(SPARK);
            drawSparks(age, power);

            GlStateManager.alphaFunc(GL11.GL_GREATER, 0.1f);
            GlStateManager.disableBlend();
            GlStateManager.depthMask(true);
            GlStateManager.enableCull();
            OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, lightX, lightY);
        }
        GlStateManager.enableLighting();
        GlStateManager.popMatrix();
    }

    private static void drawDisc(float size, float height, float angle, int alpha) {
        GlStateManager.pushMatrix();
        GlStateManager.rotate(TILT_X, 1, 0, 0);
        GlStateManager.rotate(TILT_Z, 0, 0, 1);
        GlStateManager.translate(0, height, 0);
        GlStateManager.rotate(-angle, 0, 1, 0);
        GlStateManager.rotate(90, 1, 0, 0);
        square(size, alpha);
        GlStateManager.popMatrix();
    }

    /** A square around the middle, facing the viewer when the matrix is turned to the camera. */
    private static void square(float size, int alpha) {
        BufferBuilder buffer = Tessellator.getInstance().getBuffer();
        buffer.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_TEX_COLOR);
        buffer.pos(-size, -size, 0).tex(0, 1).color(255, 255, 255, alpha).endVertex();
        buffer.pos(size, -size, 0).tex(1, 1).color(255, 255, 255, alpha).endVertex();
        buffer.pos(size, size, 0).tex(1, 0).color(255, 255, 255, alpha).endVertex();
        buffer.pos(-size, size, 0).tex(0, 0).color(255, 255, 255, alpha).endVertex();
        Tessellator.getInstance().draw();
    }

    private static void drawBall(float radius) {
        GlStateManager.disableTexture2D();
        BufferBuilder buffer = Tessellator.getInstance().getBuffer();
        buffer.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_COLOR);
        for (int stack = 0; stack < STACKS; stack++) {
            for (int slice = 0; slice < SLICES; slice++) {
                ballCorner(buffer, radius, stack, slice + 1);
                ballCorner(buffer, radius, stack + 1, slice + 1);
                ballCorner(buffer, radius, stack + 1, slice);
                ballCorner(buffer, radius, stack, slice);
            }
        }
        Tessellator.getInstance().draw();
        GlStateManager.enableTexture2D();
    }

    private static void ballCorner(BufferBuilder buffer, float radius, int stack, int slice) {
        float down = PI * stack / STACKS, around = 2 * PI * slice / SLICES;
        float flat = radius * MathHelper.sin(down);
        buffer.pos(flat * MathHelper.cos(around), radius * MathHelper.cos(down), flat * MathHelper.sin(around)).color(0, 0, 0, 255).endVertex();
    }

    /** Sparks on their way around the hole, closer and faster with every turn. */
    private static void drawSparks(float age, float power) {
        // The directions "right" and "up" on the screen, as for particles
        float rightX = ActiveRenderInfo.getRotationX(), rightZ = ActiveRenderInfo.getRotationZ();
        float upX = ActiveRenderInfo.getRotationYZ(), upY = ActiveRenderInfo.getRotationXZ(), upZ = ActiveRenderInfo.getRotationXY();
        float sinX = MathHelper.sin(TILT_X * PI / 180), cosX = MathHelper.cos(TILT_X * PI / 180);
        float sinZ = MathHelper.sin(TILT_Z * PI / 180), cosZ = MathHelper.cos(TILT_Z * PI / 180);
        BufferBuilder buffer = Tessellator.getInstance().getBuffer();
        buffer.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_TEX_COLOR);
        for (int i = 0; i < SPARKS; i++) {
            float way = age / SPARK_TIME + noise(i, 1);
            int round = (int) way;
            float part = way - round;
            float distance = lerp((float) Math.pow(part, 0.8), 6.6f + 3 * noise(i, 2 + round), 1.6f);
            // Three arms that wind around the hole
            float angle = (i % 3) * 2 * PI / 3 + 1.1f * noise(i, 3 + round) + age * 0.05f + 11.4f / (0.9f + distance);
            float height = (noise(i, 4 + round) - 0.5f) * 4.8f * (1 - part) * (1 - part);
            float alpha = Math.min(1, part * 5) * Math.min(1, (1 - part) * 8) * power;
            float size = (0.06f + 0.08f * noise(i, 5)) * (1.2f - 0.5f * part);
            // Violet far away, orange and bright near the hole
            int green = (int) lerp(part, 90, 205), blue = (int) lerp(part, 255, 120), red = (int) lerp(part, 165, 255);
            int a = (int) (255 * alpha);

            // Tilted like the disc
            float x0 = distance * MathHelper.cos(angle), z0 = distance * MathHelper.sin(angle);
            float x = x0 * cosZ - height * sinZ, y0 = x0 * sinZ + height * cosZ;
            float y = y0 * cosX - z0 * sinX, z = y0 * sinX + z0 * cosX;
            for (int corner = 0; corner < 4; corner++) {
                float right = corner == 0 || corner == 3 ? -size : size, up = corner < 2 ? -size : size;
                buffer.pos(x + right * rightX + up * upX, y + up * upY, z + right * rightZ + up * upZ)
                    .tex(right < 0 ? 0 : 1, up < 0 ? 1 : 0).color(red, green, blue, a).endVertex();
            }
        }
        Tessellator.getInstance().draw();
    }

    private static float lerp(float part, float from, float to) {
        return from + (to - from) * part;
    }

    private static float noise(int x, int y) {
        int hash = x * 374761393 + y * 668265263;
        hash = (hash ^ hash >>> 13) * 1103515245;
        return (hash >>> 16 & 1023) / 1024f;
    }

    /** One and a half turns around the hole, tumbling and shrinking. */
    private static void drawBlock(BlackHoleEntity.FlyingBlock block, float age, float brightness) {
        float part = MathHelper.clamp((age - block.born) / BlackHoleEntity.FLIGHT, 0, 1);
        float pulled = part * part;
        Vec3d start = block.start;
        double flat = Math.sqrt(start.x * start.x + start.z * start.z) * (1 - pulled);
        double angle = Math.atan2(start.z, start.x) + 1.5 * Math.PI * pulled;
        // Lifts off first, then falls into the middle
        double height = start.y * (1 - part * (2 - part));
        float size = 0.92f * (1 - 0.88f * pulled);
        GlStateManager.pushMatrix();
        GlStateManager.translate(flat * Math.cos(angle), height, flat * Math.sin(angle));
        GlStateManager.rotate(200 * pulled, 0, 1, 0);
        GlStateManager.rotate(260 * pulled, 1, 0, 0);
        GlStateManager.scale(size, size, size);
        GlStateManager.translate(-0.5, -0.5, 0.5);
        Minecraft.getMinecraft().getBlockRendererDispatcher().renderBlockBrightness(block.state, Math.max(0.3f, brightness));
        GlStateManager.popMatrix();
    }
}
