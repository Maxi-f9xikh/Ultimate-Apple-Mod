package de.maxi.ultimate_apple_mod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Vector3f;
import de.maxi.ultimate_apple_mod.item.AmberEntity;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.client.renderer.block.model.ItemTransforms;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * The amber: a rough translucent stone on the ground with some of the things inside. From a
 * distance a thin beam shows where it is.
 *
 * The stone is drawn with the last translucent buffer of vanilla, after the things in it.
 * That is why its texture is in the block atlas.
 */
@Environment(EnvType.CLIENT)
public class AmberRenderer extends EntityRenderer<AmberEntity> {

    /** Not part of any block model, so the loaders have to put it into the atlas. */
    public static final ResourceLocation STONE = ResourceLocation.tryParse("ultimate_apple_mod:block/amber");
    private static final ResourceLocation BEAM  = ResourceLocation.tryParse("textures/entity/beacon_beam.png");

    private static final float TWO_PI = (float) (2 * Math.PI);
    private static final int SIDES = 6;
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

    private final ItemRenderer items;

    public AmberRenderer(EntityRenderDispatcher dispatcher) {
        super(dispatcher);
        items = Minecraft.getInstance().getItemRenderer();
        shadowRadius = 0.5f;
    }

    @Override
    public ResourceLocation getTextureLocation(AmberEntity amber) {
        return InventoryMenu.BLOCK_ATLAS;
    }

    @Override
    public void render(AmberEntity amber, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        super.render(amber, yaw, partialTick, pose, buffers, light);
        float time = amber.tickCount + partialTick;
        // Glows a little by itself
        int glow = LightTexture.pack(Math.max(LightTexture.block(light), 11), LightTexture.sky(light));

        drawBeam(pose, buffers, time, (float) Math.sqrt(entityRenderDispatcher.distanceToSqr(amber)));
        pose.pushPose();
        pose.mulPose(Vector3f.YP.rotationDegrees(amber.yRot));
        drawThings(amber, pose, buffers, glow);
        VertexConsumer stone = buffers.getBuffer(Sheets.translucentCullBlockSheet());
        TextureAtlasSprite sprite = Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(STONE);
        drawStone(pose.last(), stone, sprite, glow, true);
        drawStone(pose.last(), stone, sprite, glow, false);
        pose.popPose();
    }

    private void drawThings(AmberEntity amber, PoseStack pose, MultiBufferSource buffers, int light) {
        List<ItemStack> things = amber.shownThings();
        for (int i = 0; i < Math.min(things.size(), PLACES.length); i++) {
            float[] place = PLACES[i];
            pose.pushPose();
            pose.translate(place[0], place[1], place[2]);
            pose.mulPose(Vector3f.YP.rotationDegrees(place[3]));
            pose.mulPose(Vector3f.ZP.rotationDegrees(15 + place[3] * 0.3f));
            pose.scale(place[4], place[4], place[4]);
            items.renderStatic(things.get(i), ItemTransforms.TransformType.FIXED, light, OverlayTexture.NO_OVERLAY, pose, buffers);
            pose.popPose();
        }
    }

    // ── Stone ──────────────────────────────────────────────────────────────

    /** @param inside the far walls as seen through the stone, drawn darker */
    private static void drawStone(PoseStack.Pose pose, VertexConsumer consumer, TextureAtlasSprite sprite, int light, boolean inside) {
        for (int ring = 0; ring + 1 < HEIGHT.length; ring++) {
            for (int side = 0; side < SIDES; side++) {
                face(pose, consumer, sprite, light, inside,
                    corner(ring + 1, side), corner(ring + 1, side + 1), corner(ring, side + 1), corner(ring, side),
                    side * 4, 18 - HEIGHT[ring + 1] * 15, side * 4 + 4, 18 - HEIGHT[ring] * 15);
            }
        }
        int top = HEIGHT.length - 1;
        for (int side = 0; side < SIDES; side += 2) {
            face(pose, consumer, sprite, light, inside, new Vec3(0, HEIGHT[top] + 0.02, 0),
                corner(top, side + 2), corner(top, side + 1), corner(top, side), 20, 20, 24, 24);
            face(pose, consumer, sprite, light, inside, new Vec3(0, HEIGHT[0], 0),
                corner(0, side), corner(0, side + 1), corner(0, side + 2), 20, 20, 24, 24);
        }
    }

    private static Vec3 corner(int ring, int side) {
        // The same corners in every ring give straight edges, the lean makes it look broken off
        float angle = TWO_PI * side / SIDES;
        float radius = RADIUS[ring] * UNEVEN[side % SIDES];
        return new Vec3(-radius * Mth.sin(angle), HEIGHT[ring] + LEAN[ring] * Mth.cos(angle - 0.6f), radius * Mth.cos(angle));
    }

    private static void face(PoseStack.Pose pose, VertexConsumer consumer, TextureAtlasSprite sprite, int light, boolean inside,
                             Vec3 a, Vec3 b, Vec3 c, Vec3 d, float u0, float v0, float u1, float v1) {
        Vec3 normal = c.subtract(a).cross(d.subtract(b)).normalize().scale(inside ? -1 : 1);
        int color = inside ? 0xFFB08878 : 0xFFFFFFFF;
        Vec3[] corners = inside ? new Vec3[] {d, c, b, a} : new Vec3[] {a, b, c, d};
        float[] u = {u0, u1, u1, u0};
        float[] v = inside ? new float[] {v1, v1, v0, v0} : new float[] {v0, v0, v1, v1};
        for (int i = 0; i < 4; i++) {
            consumer.vertex(pose.pose(), (float) corners[i].x, (float) corners[i].y, (float) corners[i].z)
                .color(color >> 16 & 255, color >> 8 & 255, color & 255, 255)
                .uv(sprite.getU(u[i] / 2), sprite.getV(v[i] / 2)) // 0 to 16
                .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light)
                .normal(pose.normal(), (float) normal.x, (float) normal.y, (float) normal.z).endVertex();
        }
    }

    // ── Beam ───────────────────────────────────────────────────────────────

    private static void drawBeam(PoseStack pose, MultiBufferSource buffers, float time, float distance) {
        float shown = Mth.clamp((distance - BEAM_FROM) / (BEAM_FULL - BEAM_FROM), 0, 1);
        if (shown <= 0) return;
        // Solid: whatever is translucent behind the beam would be drawn over a translucent one
        VertexConsumer consumer = buffers.getBuffer(RenderType.beaconBeam(BEAM, false));
        drawBeam(pose.last(), consumer, time, 0.045f * shown * Math.max(1, distance / 20), 0xFFFFC04A);
    }

    /** Four walls that become narrow towards the top. */
    private static void drawBeam(PoseStack.Pose pose, VertexConsumer consumer, float time, float radius, int color) {
        int parts = 8;
        float height = (float) AmberEntity.BEAM / parts, start = 0.7f;
        for (int part = 0; part < parts; part++) {
            float low = part * height, high = low + height;
            float lowRadius = radius * (parts - part) / parts, highRadius = radius * (parts - part - 1) / parts;
            for (int side = 0; side < 4; side++) {
                int x0 = side == 1 || side == 2 ? 1 : -1, z0 = side >= 2 ? 1 : -1;
                int x1 = side < 2 ? 1 : -1, z1 = side == 1 || side == 2 ? 1 : -1;
                float scroll = -time * 0.02f;
                vertex(pose, consumer, x0 * highRadius, start + high, z0 * highRadius, color, 0, scroll + high * 0.25f);
                vertex(pose, consumer, x1 * highRadius, start + high, z1 * highRadius, color, 1, scroll + high * 0.25f);
                vertex(pose, consumer, x1 * lowRadius, start + low, z1 * lowRadius, color, 1, scroll + low * 0.25f);
                vertex(pose, consumer, x0 * lowRadius, start + low, z0 * lowRadius, color, 0, scroll + low * 0.25f);
            }
        }
    }

    private static void vertex(PoseStack.Pose pose, VertexConsumer consumer, float x, float y, float z, int color, float u, float v) {
        consumer.vertex(pose.pose(), x, y, z).color(color >> 16 & 255, color >> 8 & 255, color & 255, 255).uv(u, v)
            .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(0xF000F0).normal(pose.normal(), 0, 1, 0).endVertex();
    }
}
