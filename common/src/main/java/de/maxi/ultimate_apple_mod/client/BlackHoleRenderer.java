package de.maxi.ultimate_apple_mod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import de.maxi.ultimate_apple_mod.item.BlackHoleEntity;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.BlockModelRenderState;
import net.minecraft.client.renderer.block.BlockModelResolver;
import net.minecraft.client.renderer.block.model.BlockDisplayContext;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.minecraft.client.renderer.entity.state.ThrownItemRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;

import java.util.ArrayList;
import java.util.List;

/**
 * The black hole: a black ball with a glowing ring around it, a tilted disc that turns, sparks
 * that spiral inwards and the swallowed blocks. All of it is calculated from the age of the
 * hole and changes smoothly, nothing flashes. While the apple still flies, it is drawn as an item.
 */
public class BlackHoleRenderer extends ThrownItemRenderer<BlackHoleEntity> {

    private static final Identifier DISC  = texture("disc");
    private static final Identifier RING  = texture("ring");
    private static final Identifier SPARK = texture("spark");

    private static final float BALL = 1.45f, DISC_SIZE = 4.7f, RING_SIZE = 2.9f;
    private static final float TILT_X = 17, TILT_Z = 9;
    private static final int SLICES = 24, STACKS = 14;
    private static final int SPARKS = 150, SPARK_TIME = 46;
    private static final int LIGHT = 0xF000F0;

    private static final BlockDisplayContext CONTEXT = BlockDisplayContext.create();

    private final BlockModelResolver blocks;

    public BlackHoleRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.blocks = context.getBlockModelResolver();
    }

    private static Identifier texture(String name) {
        return Identifier.tryParse("ultimate_apple_mod:textures/entity/black_hole/" + name + ".png");
    }

    /** Everything about one hole that is needed to draw it. */
    public static final class State extends ThrownItemRenderState {
        private boolean open;
        private float age;
        private final List<Block> flying = new ArrayList<>();
    }

    private record Block(BlackHoleEntity.FlyingBlock block, BlockModelRenderState model) {}

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(BlackHoleEntity hole, ThrownItemRenderState apple, float partialTick) {
        super.extractRenderState(hole, apple, partialTick);
        State state = (State) apple;
        state.open = hole.isOpen();
        state.age = hole.getAge() + partialTick;
        state.flying.clear();
        if (!state.open) return;
        for (BlackHoleEntity.FlyingBlock block : hole.getFlyingBlocks()) {
            BlockModelRenderState model = new BlockModelRenderState();
            blocks.update(model, block.state, CONTEXT);
            state.flying.add(new Block(block, model));
        }
    }

    /** The hole is much bigger than the box of the entity. */
    @Override
    public boolean shouldRender(BlackHoleEntity hole, Frustum frustum, double x, double y, double z) {
        return hole.isOpen() || super.shouldRender(hole, frustum, x, y, z);
    }

    @Override
    public void submit(ThrownItemRenderState apple, PoseStack pose, SubmitNodeCollector nodes, CameraRenderState camera) {
        State state = (State) apple;
        if (!state.open) {
            super.submit(apple, pose, nodes, camera);
            return;
        }
        float age = state.age;
        float power = BlackHoleEntity.power(age);

        for (Block block : state.flying) drawBlock(block, age, pose, nodes, state.lightCoords);
        if (power < 0.01f) return;

        // Breathes a little, slowly
        float size = power * (1 + 0.03f * Mth.sin(age * 0.12f));
        nodes.submitCustomGeometry(pose, RenderTypes.entitySolid(DISC), (at, buffer) -> drawBall(at, buffer, BALL * size));

        // One after the other, all of this is translucent
        pose.pushPose();
        pose.mulPose(camera.orientation);
        nodes.order(1).submitCustomGeometry(pose, RenderTypes.entityTranslucentEmissive(RING), (at, buffer) ->
            square(at, buffer, RING_SIZE * size, 0, 255));
        pose.popPose();

        // Wider while it grows, so the disc seems to contract
        float width = DISC_SIZE * size * (1.35f - 0.35f * power);
        nodes.order(2).submitCustomGeometry(pose, RenderTypes.entityTranslucentEmissive(DISC), (at, buffer) -> {
            drawDisc(stack(at), buffer, width, -0.03f, age * 2.6f, 150);
            drawDisc(stack(at), buffer, width * 0.82f, 0.03f, age * 5.2f + 140, 255);
        });

        Quaternionf view = new Quaternionf(camera.orientation);
        nodes.order(3).submitCustomGeometry(pose, RenderTypes.entityTranslucentEmissive(SPARK), (at, buffer) ->
            drawSparks(stack(at), buffer, view, age, power));
    }

    private static PoseStack stack(PoseStack.Pose at) {
        PoseStack pose = new PoseStack();
        pose.last().set(at);
        return pose;
    }

    private static void tilt(PoseStack pose) {
        pose.mulPose(Axis.XP.rotationDegrees(TILT_X));
        pose.mulPose(Axis.ZP.rotationDegrees(TILT_Z));
    }

    private static void drawDisc(PoseStack pose, VertexConsumer buffer, float size, float height, float angle, int alpha) {
        pose.pushPose();
        tilt(pose);
        pose.translate(0, height, 0);
        pose.mulPose(Axis.YP.rotationDegrees(-angle));
        pose.mulPose(Axis.XP.rotationDegrees(90));
        square(pose.last(), buffer, size, 0, alpha);
        pose.popPose();
    }

    /** A square around the middle, facing the viewer when the pose is turned to the camera. */
    private static void square(PoseStack.Pose pose, VertexConsumer buffer, float size, float z, int alpha) {
        vertex(pose, buffer, -size, -size, z, 0, 1, 255, 255, 255, alpha);
        vertex(pose, buffer,  size, -size, z, 1, 1, 255, 255, 255, alpha);
        vertex(pose, buffer,  size,  size, z, 1, 0, 255, 255, 255, alpha);
        vertex(pose, buffer, -size,  size, z, 0, 0, 255, 255, 255, alpha);
    }

    private static void drawBall(PoseStack.Pose pose, VertexConsumer buffer, float radius) {
        for (int stack = 0; stack < STACKS; stack++) {
            for (int slice = 0; slice < SLICES; slice++) {
                ballCorner(pose, buffer, radius, stack, slice + 1);
                ballCorner(pose, buffer, radius, stack + 1, slice + 1);
                ballCorner(pose, buffer, radius, stack + 1, slice);
                ballCorner(pose, buffer, radius, stack, slice);
            }
        }
    }

    private static void ballCorner(PoseStack.Pose pose, VertexConsumer buffer, float radius, int stack, int slice) {
        float down = Mth.PI * stack / STACKS, around = Mth.TWO_PI * slice / SLICES;
        float flat = radius * Mth.sin(down);
        vertex(pose, buffer, flat * Mth.cos(around), radius * Mth.cos(down), flat * Mth.sin(around), 0.5f, 0.5f, 0, 0, 0, 255);
    }

    /** Sparks on their way around the hole, closer and faster with every turn. */
    private static void drawSparks(PoseStack pose, VertexConsumer buffer, Quaternionf camera, float age, float power) {
        for (int i = 0; i < SPARKS; i++) {
            float way = age / SPARK_TIME + noise(i, 1);
            int round = (int) way;
            float part = way - round;
            float distance = Mth.lerp((float) Math.pow(part, 0.8), 6.6f + 3 * noise(i, 2 + round), 1.6f);
            // Three arms that wind around the hole
            float angle = (i % 3) * Mth.TWO_PI / 3 + 1.1f * noise(i, 3 + round) + age * 0.05f + 11.4f / (0.9f + distance);
            float height = (noise(i, 4 + round) - 0.5f) * 4.8f * (1 - part) * (1 - part);
            float alpha = Math.min(1, part * 5) * Math.min(1, (1 - part) * 8) * power;
            float size = (0.06f + 0.08f * noise(i, 5)) * (1.2f - 0.5f * part);
            // Violet far away, orange and bright near the hole
            int green = (int) Mth.lerp(part, 90, 205), blue = (int) Mth.lerp(part, 255, 120), red = (int) Mth.lerp(part, 165, 255);

            pose.pushPose();
            tilt(pose);
            pose.translate(distance * Mth.cos(angle), height, distance * Mth.sin(angle));
            pose.mulPose(Axis.ZP.rotationDegrees(-TILT_Z));
            pose.mulPose(Axis.XP.rotationDegrees(-TILT_X));
            pose.mulPose(camera);
            PoseStack.Pose at = pose.last();
            int a = (int) (255 * alpha);
            vertex(at, buffer, -size, -size, 0, 0, 1, red, green, blue, a);
            vertex(at, buffer,  size, -size, 0, 1, 1, red, green, blue, a);
            vertex(at, buffer,  size,  size, 0, 1, 0, red, green, blue, a);
            vertex(at, buffer, -size,  size, 0, 0, 0, red, green, blue, a);
            pose.popPose();
        }
    }

    private static float noise(int x, int y) {
        int hash = x * 374761393 + y * 668265263;
        hash = (hash ^ hash >>> 13) * 1103515245;
        return (hash >>> 16 & 1023) / 1024f;
    }

    /** One and a half turns around the hole, tumbling and shrinking. */
    private static void drawBlock(Block shown, float age, PoseStack pose, SubmitNodeCollector nodes, int light) {
        BlackHoleEntity.FlyingBlock block = shown.block;
        float part = Mth.clamp((age - block.born) / BlackHoleEntity.FLIGHT, 0, 1);
        float pulled = part * part;
        Vec3 start = block.start;
        double flat = Math.sqrt(start.x * start.x + start.z * start.z) * (1 - pulled);
        double angle = Math.atan2(start.z, start.x) + 1.5 * Math.PI * pulled;
        // Lifts off first, then falls into the middle
        double height = start.y * (1 - part * (2 - part));
        float size = 0.92f * (1 - 0.88f * pulled);

        pose.pushPose();
        pose.translate(flat * Math.cos(angle), height, flat * Math.sin(angle));
        pose.mulPose(Axis.YP.rotationDegrees(200 * pulled));
        pose.mulPose(Axis.XP.rotationDegrees(260 * pulled));
        pose.scale(size, size, size);
        pose.translate(-0.5, -0.5, -0.5);
        shown.model.submit(pose, nodes, light, OverlayTexture.NO_OVERLAY, 0);
        pose.popPose();
    }

    private static void vertex(PoseStack.Pose pose, VertexConsumer buffer, float x, float y, float z, float u, float v,
                               int red, int green, int blue, int alpha) {
        buffer.addVertex(pose, x, y, z).setColor(red, green, blue, alpha).setUv(u, v)
            .setOverlay(OverlayTexture.NO_OVERLAY).setLight(LIGHT).setNormal(0, 1, 0);
    }
}
