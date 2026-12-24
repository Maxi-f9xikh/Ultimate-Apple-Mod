package de.maxi.ultimate_apple_mod.client;

import net.minecraft.data.AtlasIds;
import net.minecraft.client.renderer.state.CameraRenderState;
import net.minecraft.client.renderer.SubmitNodeCollector;
import java.util.stream.Stream;
import net.minecraft.world.phys.AABB;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import de.maxi.ultimate_apple_mod.item.AmberEntity;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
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
public class AmberRenderer extends EntityRenderer<AmberEntity, AmberRenderer.State> {

    /** What is needed of the entity to draw it. */
    public static class State extends EntityRenderState {
        final ItemStackRenderState[] things = Stream.generate(ItemStackRenderState::new).limit(PLACES.length).toArray(ItemStackRenderState[]::new);
        int count;
        float yaw, distance;
    }


    private static final ResourceLocation STONE = ResourceLocation.tryParse("ultimate_apple_mod:block/amber");
    private static final ResourceLocation BEAM  = ResourceLocation.tryParse("textures/entity/beacon_beam.png");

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

    private final ItemModelResolver items;

    public AmberRenderer(EntityRendererProvider.Context context) {
        super(context);
        items = context.getItemModelResolver();
        shadowRadius = 0.5f;
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(AmberEntity amber, State state, float partialTick) {
        super.extractRenderState(amber, state, partialTick);
        state.yaw = amber.getYRot();
        state.distance = (float) Math.sqrt(entityRenderDispatcher.distanceToSqr(amber));
        List<ItemStack> things = amber.shownThings();
        state.count = Math.min(things.size(), PLACES.length);
        for (int i = 0; i < state.count; i++) {
            items.updateForNonLiving(state.things[i], things.get(i), ItemDisplayContext.FIXED, amber);
        }
    }

    @Override
    protected AABB getBoundingBoxForCulling(AmberEntity amber) {
        return super.getBoundingBoxForCulling(amber).expandTowards(0, AmberEntity.BEAM, 0);
    }

    @Override
    public void submit(State state, PoseStack pose, SubmitNodeCollector nodes, CameraRenderState camera) {
        super.submit(state, pose, nodes, camera);
        // Glows a little by itself
        int glow = LightTexture.pack(Math.max(LightTexture.block(state.lightCoords), 11), LightTexture.sky(state.lightCoords));

        drawBeam(pose, nodes, state.ageInTicks, state.distance);
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(state.yaw));
        drawThings(state, pose, nodes, glow);
        TextureAtlasSprite sprite = Minecraft.getInstance().getAtlasManager().getAtlasOrThrow(AtlasIds.BLOCKS).getSprite(STONE);
        nodes.order(1).submitCustomGeometry(pose, Sheets.translucentItemSheet(), (at, stone) -> {
            drawStone(at, stone, sprite, glow, true);
            drawStone(at, stone, sprite, glow, false);
        });
        pose.popPose();
    }

    private static void drawThings(State state, PoseStack pose, SubmitNodeCollector nodes, int light) {
        for (int i = 0; i < state.count; i++) {
            float[] place = PLACES[i];
            pose.pushPose();
            pose.translate(place[0], place[1], place[2]);
            pose.mulPose(Axis.YP.rotationDegrees(place[3]));
            pose.mulPose(Axis.ZP.rotationDegrees(15 + place[3] * 0.3f));
            pose.scale(place[4], place[4], place[4]);
            state.things[i].submit(pose, nodes, light, OverlayTexture.NO_OVERLAY, state.outlineColor);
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
        float angle = Mth.TWO_PI * side / SIDES;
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
            consumer.addVertex(pose, (float) corners[i].x, (float) corners[i].y, (float) corners[i].z)
                .setColor(color)
                .setUv(sprite.getU(u[i] / 32), sprite.getV(v[i] / 32))
                .setOverlay(OverlayTexture.NO_OVERLAY).setLight(light)
                .setNormal(pose, (float) normal.x, (float) normal.y, (float) normal.z);
        }
    }

    // ── Beam ───────────────────────────────────────────────────────────────

    private static void drawBeam(PoseStack pose, SubmitNodeCollector nodes, float time, float distance) {
        float shown = Mth.clamp((distance - BEAM_FROM) / (BEAM_FULL - BEAM_FROM), 0, 1);
        if (shown <= 0) return;
        // Solid: whatever is translucent behind the beam would be drawn over a translucent one
        float radius = 0.045f * shown * Math.max(1, distance / 20);
        nodes.submitCustomGeometry(pose, RenderType.beaconBeam(BEAM, false), (at, consumer) -> drawBeam(at, consumer, time, radius, 0xFFFFC04A));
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
        consumer.addVertex(pose, x, y, z).setColor(color).setUv(u, v)
            .setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(pose, 0, 1, 0);
    }
}
