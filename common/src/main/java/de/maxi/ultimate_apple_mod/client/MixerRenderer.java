package de.maxi.ultimate_apple_mod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.SheetedDecalTextureGenerator;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import de.maxi.ultimate_apple_mod.block.MixerBlock;
import de.maxi.ultimate_apple_mod.block.MixerBlockEntityBase;
import de.maxi.ultimate_apple_mod.block.MixerMotion;
import de.maxi.ultimate_apple_mod.config.ModOption;
import de.maxi.ultimate_apple_mod.item.ShakeColors;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.ModelBlockRenderer;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.ModelBakery;
import net.minecraft.core.Direction;
import net.minecraft.data.AtlasIds;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Everything that moves in the Mixer: the two ingredients in the jar, the block
 * shaking while it runs, and the liquid that rises and swirls in both colours
 * until it looks exactly like the finished shake of the block model. The foam on
 * top appears while mixing and dissolves afterwards.
 *
 * The liquid is made of the pixels of its texture: the shake is {@value #SIZE}
 * pixels wide and {@value #ROWS} pixels high. The jar gets wider in three steps,
 * and the pixels with it.
 */
public class MixerRenderer implements BlockEntityRenderer<MixerBlockEntityBase, MixerRenderer.State> {

    private static final int SIZE = 14, ROWS = 16;
    private static final float FLOOR = 8.5f, PIXEL = 0.6f;

    /** The steps of the jar: their first row of pixels, and half the width of the liquid in them. */
    private static final int[] STEP_ROW = {0, 5, 10};
    private static final float[] STEP_WIDTH = {3.25f, 3.75f, 4.25f};
    private static final double DETAIL_DISTANCE = 48;

    /** What a pixel of the liquid shows. NONE: there is no liquid. */
    private static final int NONE = 0, UPPER = 1, LOWER = 2, FINISHED = 3, FOAMY = 4;

    /** How long the foam lasts on the finished shake, in ticks. */
    private static final float FOAM_TIME = 50;

    private static final Identifier LIQUID       = texture("mixer_liquid");
    private static final Identifier LIQUID_UPPER = texture("mixer_liquid_upper");
    private static final Identifier FOAM         = texture("mixer_foam");
    private static final Identifier RAINBOW       = texture("mixer_liquid_rainbow");
    private static final Identifier RAINBOW_UPPER = texture("mixer_liquid_upper_rainbow");

    private final ItemModelResolver items;

    public MixerRenderer(BlockEntityRendererProvider.Context context) {
        this.items  = context.itemModelResolver();
    }

    private static Identifier texture(String name) {
        return Identifier.tryParse("ultimate_apple_mod:block/" + name);
    }

    /** The running Mixer has no block model, so it has to be drawn at any distance. */
    @Override
    public int getViewDistance() {
        return 256;
    }

    /** Everything about one Mixer that is needed to draw it. */
    public static final class State extends BlockEntityRenderState {
        /** Null: there is nothing to draw. */
        @Nullable private Level level;
        private BlockState shown = net.minecraft.world.level.block.Blocks.AIR.defaultBlockState();
        private boolean mixing, details, drawsBlock;
        private MixerMotion motion;
        /** Ticks since the Mixer stopped, with the part of the current tick. */
        private float stoppedFor;
        private int upperColor, lowerColor;
        private boolean upperRainbow, lowerRainbow;
        private final ItemStackRenderState first = new ItemStackRenderState(), second = new ItemStackRenderState();
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(MixerBlockEntityBase mixer, State state, float partialTick, Vec3 camera,
                                   @Nullable ModelFeatureRenderer.CrumblingOverlay cracks) {
        BlockEntityRenderer.super.extractRenderState(mixer, state, partialTick, camera, cracks);
        BlockState block = mixer.getBlockState();
        state.shown = block;
        state.level = block.getBlock() instanceof MixerBlock ? mixer.getLevel() : null;
        state.first.clear();
        state.second.clear();
        if (state.level == null) return;

        state.mixing = block.getValue(MixerBlock.MIXING);
        state.details = ModOption.MIXER_ANIMATION.isOn()
            && state.blockPos.closerToCenterThan(camera, DETAIL_DISTANCE);
        state.drawsBlock = state.mixing || mixer.hasAfterglow();
        state.motion = mixer.motion(state.mixing ? partialTick : 0);
        state.stoppedFor = mixer.getTicksSinceMixing() + partialTick;
        state.upperColor = mixer.getLiquidTop();
        state.lowerColor = mixer.getLiquidBottom();
        state.upperRainbow = mixer.isTopRainbow();
        state.lowerRainbow = mixer.isBottomRainbow();
        if (state.details && block.getValue(MixerBlock.HAS_JAR) && !block.getValue(MixerBlock.HAS_SHAKE)) {
            items.updateForTopItem(state.first,  mixer.getShownFirst(),  ItemDisplayContext.FIXED, state.level, null, 0);
            items.updateForTopItem(state.second, mixer.getShownSecond(), ItemDisplayContext.FIXED, state.level, null, 0);
        }
    }

    @Override
    public void submit(State state, PoseStack pose, SubmitNodeCollector nodes, CameraRenderState camera) {
        if (state.level == null) return;
        MixerMotion motion = state.motion;

        pose.pushPose();
        if (state.mixing && state.details) shake(pose, motion);
        drawIngredient(state.first,  -1.5f, -0.9f, 25,  motion, pose, nodes, state.lightCoords);
        drawIngredient(state.second,  1.5f,  0.9f, 115, motion, pose, nodes, state.lightCoords);
        if (state.drawsBlock) {
            draw(state, pose, nodes, (at, consumer) -> drawBlock(state, at, consumer));
        }
        if (state.mixing && state.details && motion.total() > 0) {
            enlarge(pose, 1, state.shown);
            draw(state, pose, nodes, new Liquid(state, motion, smooth((motion.part() - 0.5f) / 0.4f), false)::draw);
        }
        if (!state.mixing && state.upperRainbow && state.shown.getValue(MixerBlock.HAS_SHAKE)) {
            // The block model only knows tints, so the rainbow is drawn over its liquid
            pose.pushPose();
            enlarge(pose, 1.006f, state.shown);
            draw(state, pose, nodes, new Liquid(state, new MixerMotion(1, 1), 0, false)::draw);
            pose.popPose();
        }
        float foam = 1 - state.stoppedFor / FOAM_TIME;
        if (!state.mixing && state.details && foam > 0 && state.shown.getValue(MixerBlock.HAS_SHAKE)) {
            enlarge(pose, 1.015f, state.shown);
            draw(state, pose, nodes, new Liquid(state, new MixerMotion(1, 1), foam, true)::draw);
        }
        pose.popPose();
    }

    /** Draws in the look of a block, and once more with cracks while a player is breaking the Mixer. */
    private static void draw(State state, PoseStack pose, SubmitNodeCollector nodes,
                             SubmitNodeCollector.CustomGeometryRenderer geometry) {
        nodes.submitCustomGeometry(pose, RenderTypes.cutoutMovingBlock(), geometry);
        ModelFeatureRenderer.CrumblingOverlay cracks = state.breakProgress;
        if (cracks != null) {
            nodes.order(1).submitCustomGeometry(pose, ModelBakery.DESTROY_TYPES.get(cracks.progress()),
                (at, consumer) -> geometry.render(at, new SheetedDecalTextureGenerator(consumer, cracks.cameraPose(), 1)));
        }
    }

    private void drawBlock(State state, PoseStack.Pose at, VertexConsumer consumer) {
        BlockState shown = state.shown;
        PoseStack pose = new PoseStack();
        pose.last().set(at);
        Minecraft mc = Minecraft.getInstance();
        BlockStateModel model = mc.getModelManager().getBlockStateModelSet().get(shown);
        new ModelBlockRenderer(mc.options.ambientOcclusion().get(), false, mc.getBlockColors()).tesselateBlock(
            (x, y, z, quad, instance) -> {
                pose.pushPose();
                pose.translate(x, y, z);
                consumer.putBakedQuad(pose.last(), quad, instance);
                pose.popPose();
            }, 0, 0, 0, (BlockAndTintGetter) state.level, state.blockPos, shown, model, shown.getSeed(state.blockPos));
    }

    /** To the units of the turned block model, a little bigger than the liquid there, so it lies on top of it. */
    private static void enlarge(PoseStack pose, float size, BlockState state) {
        pose.scale(1 / 16f, 1 / 16f, 1 / 16f);
        pose.translate(8, 13.3f, 8);
        pose.mulPose(Axis.YP.rotationDegrees(180 - state.getValue(MixerBlock.FACING).toYRot()));
        pose.scale(size, size, size);
        pose.translate(-8, -13.3f, -8);
    }

    /** Rattles on the spot, stronger the faster the Mixer turns. */
    private static void shake(PoseStack pose, MixerMotion motion) {
        float strength = 0.9f * motion.speed();
        pose.translate(0.5, 0, 0.5);
        pose.mulPose(Axis.XP.rotationDegrees(strength * Mth.sin(motion.time() * 2.7f)));
        pose.mulPose(Axis.ZP.rotationDegrees(strength * Mth.cos(motion.time() * 3.4f)));
        pose.translate(-0.5, 0, -0.5);
    }

    /** Lies in the jar, then floats around on the liquid and gets smaller until nothing is left. */
    private static void drawIngredient(ItemStackRenderState item, float x, float z, float angle, MixerMotion motion,
                                       PoseStack pose, SubmitNodeCollector nodes, int light) {
        float size = 0.26f * (1 - smooth((motion.part() - 0.1f) / 0.5f));
        if (item.isEmpty() || size < 0.02f) return;
        float turn = motion.turns() * 360;
        float y = Math.max(10.7f, FLOOR + liquidHeight(motion) * PIXEL + 0.8f)
            + 0.5f * motion.speed() * Mth.sin(motion.time() * 0.6f + angle);

        pose.pushPose();
        pose.translate(0.5, Math.min(y, 18.6f) / 16, 0.5);
        pose.mulPose(Axis.YP.rotationDegrees(-turn));
        pose.translate(x / 16, 0, z / 16);
        pose.mulPose(Axis.YP.rotationDegrees(angle - turn * 0.7f));
        pose.mulPose(Axis.ZP.rotationDegrees(18 + turn * 0.4f));
        pose.scale(size, size, size);
        item.submit(pose, nodes, light, OverlayTexture.NO_OVERLAY, 0);
        pose.popPose();
    }

    /** Average height of the liquid in pixels. */
    private static float liquidHeight(MixerMotion motion) {
        return ROWS * smooth((motion.part() - 0.04f) / 0.62f);
    }

    private static float smooth(float value) {
        float x = Mth.clamp(value, 0, 1);
        return x * x * (3 - 2 * x);
    }

    /** The liquid of one Mixer in one frame, or only the foam on it. */
    private static final class Liquid {

        private PoseStack.Pose pose;
        private VertexConsumer consumer;
        private final BlockAndTintGetter level;
        private final Direction front;
        private final int light, upperColor, lowerColor, foamColor;
        private final float turns, settled, foam, foamSin, foamCos;
        private final boolean onlyFoam;
        /** The step of the jar the surface is in. */
        private final int top;
        private final int[][] heights = new int[SIZE][SIZE];
        private final float[][] angles = new float[SIZE][SIZE], distances = new float[SIZE][SIZE];
        private final TextureAtlasSprite lowerLiquid, upperLiquid, upperLayer, bubbles = sprite(FOAM);

        Liquid(State state, MixerMotion motion, float foam, boolean onlyFoam) {
            this.level = (BlockAndTintGetter) state.level;
            this.light = state.lightCoords;
            this.front = state.shown.getValue(MixerBlock.FACING);
            this.upperColor = state.upperColor;
            this.lowerColor = state.lowerColor;
            this.lowerLiquid = sprite(state.lowerRainbow ? RAINBOW : LIQUID);
            this.upperLiquid = sprite(state.upperRainbow ? RAINBOW : LIQUID);
            this.upperLayer  = sprite(state.upperRainbow ? RAINBOW_UPPER : LIQUID_UPPER);
            this.foamColor = ShakeColors.foam(upperColor, lowerColor);
            this.foam = foam;
            this.onlyFoam = onlyFoam;
            this.turns = motion.turns();
            // The foam turns along and ends up where it stays on the finished shake
            float left = (new MixerMotion(motion.total(), motion.total()).turns() - turns) * Mth.TWO_PI;
            this.foamSin = Mth.sin(left);
            this.foamCos = Mth.cos(left);
            this.settled = (motion.part() - 0.82f) / 0.16f;

            float height = liquidHeight(motion);
            float swing = motion.speed() * Math.min(1, height / 4);
            this.top = step(Math.max(0, Math.round(height) - 1));
            // The waves stay in the step of the jar the surface is in, or there would be holes at its edge
            int lowest = top == 0 ? 1 : STEP_ROW[top] + 1, highest = top == 2 ? ROWS + 1 : STEP_ROW[top + 1];
            for (int x = 0; x < SIZE; x++) {
                for (int z = 0; z < SIZE; z++) {
                    float dx = x - (SIZE - 1) / 2f, dz = z - (SIZE - 1) / 2f;
                    float distance = Mth.sqrt(dx * dx + dz * dz) / 9.2f;
                    float angle = (float) (Mth.atan2(dz, dx) / Math.PI); // -1 to 1
                    // A wave running around the jar, and a dip in the middle
                    float wave = 2.2f * distance * Mth.sin(Mth.TWO_PI * (angle - 2 * turns)) - 3 * (1 - distance);
                    angles[x][z] = angle;
                    distances[x][z] = distance;
                    heights[x][z] = height < 0.5f ? 0 : Mth.clamp(Math.round(height + swing * wave), lowest, highest);
                }
            }
        }

        private static TextureAtlasSprite sprite(Identifier texture) {
            return Minecraft.getInstance().getAtlasManager().getAtlasOrThrow(AtlasIds.BLOCKS).getSprite(texture);
        }

        private static int step(int row) {
            return row < STEP_ROW[1] ? 0 : row < STEP_ROW[2] ? 1 : 2;
        }

        /** A place across the jar in pixels, in the units of a block model. */
        private static float across(float pixel, int step) {
            return 8 + (pixel * 2 / SIZE - 1) * STEP_WIDTH[step];
        }

        void draw(PoseStack.Pose pose, VertexConsumer consumer) {
            this.pose = pose;
            this.consumer = consumer;
            if (heights[0][0] == 0) return;
            for (Direction side : Direction.Plane.HORIZONTAL) {
                for (int row = 0; row <= ROWS; row++) {
                    for (int from = 0, to; from < SIZE; from = to) {
                        int look = sideLook(side, from, row);
                        for (to = from + 1; to < SIZE && sideLook(side, to, row) == look; ) to++;
                        if (look != NONE) drawSide(side, from, to, row, look);
                    }
                }
            }
            for (int z = 0; z < SIZE; z++) {
                for (int from = 0, to; from < SIZE; from = to) {
                    int height = heights[from][z], look = look(from, z, height);
                    for (to = from + 1; to < SIZE && heights[to][z] == height && look(to, z, height) == look; ) to++;
                    if (look != NONE) drawTop(from, to, z, height, look);
                }
            }
            for (int step = 1; step <= top; step++) { // seen from below
                for (int z = 0; z < SIZE; z++) {
                    for (int from = 0, to; from < SIZE; from = to) {
                        int look = look(from, z, STEP_ROW[step]);
                        for (to = from + 1; to < SIZE && look(to, z, STEP_ROW[step]) == look; ) to++;
                        if (look != NONE) drawBottom(from, to, z, step, look);
                    }
                }
            }
            for (int a = 0; a < SIZE; a++) {
                for (int b = 0; b + 1 < SIZE; b++) {
                    if (heights[b][a] != heights[b + 1][a]) drawStep(true, b, a);
                    if (heights[a][b] != heights[a][b + 1]) drawStep(false, b, a);
                }
            }
        }

        /** Two arms per colour that turn around the jar; near the end more and more pixels of the finished shake. */
        private int look(int x, int z, int row) {
            if (isFoam(x, z, heights[x][z] - 1 - row)) return FOAMY;
            if (onlyFoam) return NONE;
            if (settled > 0 && noise(x, z, row) < settled) return FINISHED;
            float arm = angles[x][z] + 0.9f * distances[x][z] + 0.05f * (ROWS - row) - 2 * turns;
            return Mth.frac(arm) < 0.5f ? UPPER : LOWER;
        }

        /** Foam in clumps, most of it at the edge. Depth: pixels below the surface, negative = the surface itself. */
        private boolean isFoam(int x, int z, int depth) {
            if (foam <= 0 || depth > 2) return false;
            float amount = depth < 0 ? 0.42f + 0.36f * distances[x][z] : depth == 0 ? 0.8f : depth == 1 ? 0.48f : 0.26f;
            float dx = x - (SIZE - 1) / 2f, dz = z - (SIZE - 1) / 2f;
            int fx = Math.round(dx * foamCos - dz * foamSin) + SIZE, fz = Math.round(dx * foamSin + dz * foamCos) + SIZE;
            return 0.6f * noise(fx / 2, fz / 2, 40) + 0.4f * noise(fx, fz, 50 + Math.max(0, depth)) < foam * amount;
        }

        private static float noise(int x, int z, int row) {
            int hash = (x * 374761393 + z * 668265263 + row * 1274126177);
            hash = (hash ^ hash >>> 13) * 1103515245;
            return (hash >>> 16 & 1023) / 1024f;
        }

        private int sideLook(Direction side, int column, int row) {
            int x = switch (side) {
                case NORTH -> SIZE - 1 - column;
                case SOUTH -> column;
                case WEST  -> 0;
                default    -> SIZE - 1;
            };
            int z = switch (side) {
                case NORTH -> 0;
                case SOUTH -> SIZE - 1;
                case WEST  -> column;
                default    -> SIZE - 1 - column;
            };
            return row < heights[x][z] ? look(x, z, row) : NONE;
        }

        private static Vec3 onSide(Direction side, float column, float y, int step) {
            float left = across(0, step), right = across(SIZE, step);
            float there = across(column, step), back = across(SIZE - column, step);
            return switch (side) {
                case NORTH -> new Vec3(back, y, left);
                case SOUTH -> new Vec3(there, y, right);
                case WEST  -> new Vec3(left, y, there);
                default    -> new Vec3(right, y, back);
            };
        }

        private void drawSide(Direction side, int from, int to, int row, int look) {
            float low = FLOOR + row * PIXEL, high = low + PIXEL;
            int step = step(row);
            quad(side, look, onSide(side, from, high, step), onSide(side, from, low, step), onSide(side, to, low, step),
                onSide(side, to, high, step), from, textureRow(row), to, textureRow(row) + 1);
        }

        private void drawTop(int from, int to, int z, int height, int look) {
            float y = FLOOR + height * PIXEL, x0 = across(from, top), x1 = across(to, top);
            float z0 = across(z, top), z1 = across(z + 1, top);
            quad(Direction.UP, look, new Vec3(x0, y, z0), new Vec3(x0, y, z1), new Vec3(x1, y, z1),
                new Vec3(x1, y, z0), 16 + from, z, 16 + to, z + 1);
        }

        /** The underside where the jar gets wider. */
        private void drawBottom(int from, int to, int z, int step, int look) {
            float y = FLOOR + STEP_ROW[step] * PIXEL, x0 = across(from, step), x1 = across(to, step);
            float z0 = across(z, step), z1 = across(z + 1, step);
            quad(Direction.DOWN, look, new Vec3(x0, y, z1), new Vec3(x0, y, z0), new Vec3(x1, y, z0),
                new Vec3(x1, y, z1), 16 + from, SIZE - 1 - z, 16 + to, SIZE - z);
        }

        /** The wall between two neighbouring pixels of the surface with different heights. */
        private void drawStep(boolean alongX, int lower, int other) {
            int before = alongX ? heights[lower][other] : heights[other][lower];
            int after  = alongX ? heights[lower + 1][other] : heights[other][lower + 1];
            boolean forward = before > after;
            int high = Math.max(before, after), low = Math.min(before, after), at = forward ? lower : lower + 1;
            Direction side = alongX ? (forward ? Direction.EAST : Direction.WEST)
                                    : (forward ? Direction.SOUTH : Direction.NORTH);
            float edge = across(lower + 1, top), start = across(other, top), end = across(other + 1, top);
            boolean flip = side == Direction.EAST || side == Direction.NORTH;
            float left = flip ? end : start, right = flip ? start : end;
            float top = FLOOR + high * PIXEL, bottom = FLOOR + low * PIXEL;
            quad(side, alongX ? look(at, other, high - 1) : look(other, at, high - 1),
                alongX ? new Vec3(edge, top, left)     : new Vec3(left, top, edge),
                alongX ? new Vec3(edge, bottom, left)  : new Vec3(left, bottom, edge),
                alongX ? new Vec3(edge, bottom, right) : new Vec3(right, bottom, edge),
                alongX ? new Vec3(edge, top, right)    : new Vec3(right, top, edge),
                other, textureRow(high - 1), other + 1, textureRow(high - 1) + 1);
        }

        private static int textureRow(int row) {
            return Math.max(0, ROWS - 1 - row);
        }

        /** Corners as seen from outside: top left, bottom left, bottom right, top right. Texture in pixels. */
        private void quad(Direction side, int look, Vec3 a, Vec3 b, Vec3 c, Vec3 d, int u0, int v0, int u1, int v1) {
            if (look == FOAMY) {
                layer(side, bubbles, foamColor, a, b, c, d, u0, v0, u1, v1);
            } else if (look == FINISHED) { // the same two layers as in the block model
                layer(side, lowerLiquid, lowerColor, a, b, c, d, u0, v0, u1, v1);
                layer(side, upperLayer,  upperColor, a, b, c, d, u0, v0, u1, v1);
            } else {
                layer(side, look == UPPER ? upperLiquid : lowerLiquid, look == UPPER ? upperColor : lowerColor,
                    a, b, c, d, u0, v0, u1, v1);
            }
        }

        private void layer(Direction side, TextureAtlasSprite sprite, int color, Vec3 a, Vec3 b, Vec3 c, Vec3 d,
                           int u0, int v0, int u1, int v1) {
            float shade = level.cardinalLighting().byFace(inWorld(side));
            int shaded = 0xFF000000 | (int) ((color >> 16 & 255) * shade) << 16
                | (int) ((color >> 8 & 255) * shade) << 8 | (int) ((color & 255) * shade);
            vertex(side, sprite, shaded, a, u0 / 32f, v0 / 32f);
            vertex(side, sprite, shaded, b, u0 / 32f, v1 / 32f);
            vertex(side, sprite, shaded, c, u1 / 32f, v1 / 32f);
            vertex(side, sprite, shaded, d, u1 / 32f, v0 / 32f);
        }

        /** The side of the unturned block model, as it looks in the world. */
        private Direction inWorld(Direction side) {
            return side.getAxis().isVertical() ? side
                : Direction.from2DDataValue(side.get2DDataValue() + front.get2DDataValue() + 2);
        }

        private void vertex(Direction side, TextureAtlasSprite sprite, int color, Vec3 at, float u, float v) {
            consumer.addVertex(pose, (float) at.x, (float) at.y, (float) at.z).setColor(color)
                .setUv(Mth.lerp(u, sprite.getU0(), sprite.getU1()), Mth.lerp(v, sprite.getV0(), sprite.getV1()))
                .setLight(light).setNormal(pose, side.getStepX(), side.getStepY(), side.getStepZ());
        }
    }
}
