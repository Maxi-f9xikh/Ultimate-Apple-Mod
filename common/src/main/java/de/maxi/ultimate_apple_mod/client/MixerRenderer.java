package de.maxi.ultimate_apple_mod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Vector3f;
import de.maxi.ultimate_apple_mod.block.MixerBlock;
import de.maxi.ultimate_apple_mod.block.MixerBlockEntityBase;
import de.maxi.ultimate_apple_mod.block.MixerMotion;
import de.maxi.ultimate_apple_mod.config.ModOption;
import de.maxi.ultimate_apple_mod.item.ShakeColors;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.block.model.ItemTransforms;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Everything that moves in the Mixer: the two ingredients in the jar, the block
 * shaking while it runs, and the liquid that rises and swirls in both colours
 * until it looks exactly like the finished shake of the block model. The foam on
 * top appears while mixing and dissolves afterwards.
 *
 * The liquid is made of the pixels of its texture: the jar is {@value #SIZE}
 * pixels wide and the shake {@value #ROWS} pixels high, a pixel is half a unit.
 */
@Environment(EnvType.CLIENT)
public class MixerRenderer implements BlockEntityRenderer<MixerBlockEntityBase> {

    private static final int SIZE = 14, ROWS = 16;
    private static final float LEFT = 4.5f, RIGHT = 11.5f, FLOOR = 11f, PIXEL = 0.5f;
    private static final double DETAIL_DISTANCE = 48;

    /** What a pixel of the liquid shows. NONE: there is no liquid. */
    private static final int NONE = 0, UPPER = 1, LOWER = 2, FINISHED = 3, FOAMY = 4;

    /** How long the foam lasts on the finished shake, in ticks. */
    private static final float FOAM_TIME = 50;

    private static final ResourceLocation LIQUID       = texture("mixer_liquid");
    private static final ResourceLocation LIQUID_UPPER = texture("mixer_liquid_upper");
    /** In no block model, so the loaders have to add it to the block textures (automatic since 1.19.3). */
    public  static final ResourceLocation FOAM         = texture("mixer_foam");
    public  static final ResourceLocation RAINBOW       = texture("mixer_liquid_rainbow");
    public  static final ResourceLocation RAINBOW_UPPER = texture("mixer_liquid_upper_rainbow");

    private final BlockRenderDispatcher blocks;
    private final ItemRenderer items;

    public MixerRenderer(BlockEntityRendererProvider.Context context) {
        this.blocks = context.getBlockRenderDispatcher();
        this.items  = context.getItemRenderer();
    }

    private static ResourceLocation texture(String name) {
        return ResourceLocation.tryParse("ultimate_apple_mod:block/" + name);
    }

    /** The running Mixer has no block model, so it has to be drawn at any distance. */
    @Override
    public int getViewDistance() {
        return 256;
    }

    @Override
    public void render(MixerBlockEntityBase mixer, float partialTick, PoseStack pose, MultiBufferSource buffers,
                       int light, int overlay) {
        Level level = mixer.getLevel();
        BlockState state = mixer.getBlockState();
        if (level == null || !(state.getBlock() instanceof MixerBlock)) return;

        boolean mixing = state.getValue(MixerBlock.MIXING);
        Vec3 camera = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
        boolean details = ModOption.MIXER_ANIMATION.isOn()
            && mixer.getBlockPos().closerToCenterThan(camera, DETAIL_DISTANCE);
        MixerMotion motion = mixer.motion(mixing ? partialTick : 0);

        pose.pushPose();
        if (mixing && details) shake(pose, motion);
        if (details && state.getValue(MixerBlock.HAS_JAR) && !state.getValue(MixerBlock.HAS_SHAKE)) {
            drawIngredient(mixer.getShownFirst(),  -1.5f, -0.9f, 25,  motion, pose, buffers, light, level);
            drawIngredient(mixer.getShownSecond(),  1.5f,  0.9f, 115, motion, pose, buffers, light, level);
        }
        if (mixing || mixer.hasAfterglow()) {
            BlockState shown = state.setValue(MixerBlock.MIXING, false);
            blocks.getModelRenderer().tesselateBlock(level, blocks.getBlockModel(shown), shown, mixer.getBlockPos(),
                pose, buffers.getBuffer(RenderType.cutoutMipped()), false, RandomSource.create(),
                shown.getSeed(mixer.getBlockPos()), OverlayTexture.NO_OVERLAY);
        }
        if (mixing && details && motion.total() > 0) {
            pose.scale(1 / 16f, 1 / 16f, 1 / 16f);
            new Liquid(mixer, motion, smooth((motion.part() - 0.5f) / 0.4f), false, level, pose.last(),
                buffers.getBuffer(RenderType.cutoutMipped()), light).draw();
        }
        if (!mixing && state.getValue(MixerBlock.HAS_SHAKE) && mixer.isTopRainbow()) {
            // The block model only knows tints, so the rainbow is drawn over its liquid
            pose.pushPose();
            enlarge(pose, 1.006f);
            new Liquid(mixer, new MixerMotion(1, 1), 0, false, level, pose.last(),
                buffers.getBuffer(RenderType.cutoutMipped()), light).draw();
            pose.popPose();
        }
        float foam = 1 - (mixer.getTicksSinceMixing() + partialTick) / FOAM_TIME;
        if (!mixing && details && foam > 0 && state.getValue(MixerBlock.HAS_SHAKE)) {
            enlarge(pose, 1.015f);
            new Liquid(mixer, new MixerMotion(1, 1), foam, true, level, pose.last(),
                buffers.getBuffer(RenderType.cutoutMipped()), light).draw();
        }
        pose.popPose();
    }

    /** To the units of a block model, a little bigger than the liquid there, so it lies on top of it. */
    private static void enlarge(PoseStack pose, float size) {
        pose.scale(1 / 16f, 1 / 16f, 1 / 16f);
        pose.translate(8, 15, 8);
        pose.scale(size, size, size);
        pose.translate(-8, -15, -8);
    }

    /** Rattles on the spot, stronger the faster the Mixer turns. */
    private static void shake(PoseStack pose, MixerMotion motion) {
        float strength = 0.9f * motion.speed();
        pose.translate(0.5, 0, 0.5);
        pose.mulPose(Vector3f.XP.rotationDegrees(strength * Mth.sin(motion.time() * 2.7f)));
        pose.mulPose(Vector3f.ZP.rotationDegrees(strength * Mth.cos(motion.time() * 3.4f)));
        pose.translate(-0.5, 0, -0.5);
    }

    /** Lies in the jar, then floats around on the liquid and gets smaller until nothing is left. */
    private void drawIngredient(ItemStack stack, float x, float z, float angle, MixerMotion motion, PoseStack pose,
                                MultiBufferSource buffers, int light, Level level) {
        float size = 0.26f * (1 - smooth((motion.part() - 0.1f) / 0.5f));
        if (stack.isEmpty() || size < 0.02f) return;
        float turn = motion.turns() * 360;
        float y = Math.max(13.2f, FLOOR + liquidHeight(motion) * PIXEL + 0.8f)
            + 0.5f * motion.speed() * Mth.sin(motion.time() * 0.6f + angle);

        pose.pushPose();
        pose.translate(0.5, Math.min(y, 18) / 16, 0.5);
        pose.mulPose(Vector3f.YP.rotationDegrees(-turn));
        pose.translate(x / 16, 0, z / 16);
        pose.mulPose(Vector3f.YP.rotationDegrees(angle - turn * 0.7f));
        pose.mulPose(Vector3f.ZP.rotationDegrees(18 + turn * 0.4f));
        pose.scale(size, size, size);
        items.renderStatic(null, stack, ItemTransforms.TransformType.FIXED, false, pose, buffers, level, light,
            OverlayTexture.NO_OVERLAY, 0);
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

        private final PoseStack.Pose pose;
        private final VertexConsumer consumer;
        private final Level level;
        private final int light, upperColor, lowerColor, foamColor;
        private final float turns, settled, foam, foamSin, foamCos;
        private final boolean onlyFoam;
        private final int[][] heights = new int[SIZE][SIZE];
        private final float[][] angles = new float[SIZE][SIZE], distances = new float[SIZE][SIZE];
        private final TextureAtlasSprite lowerLiquid, upperLiquid, upperLayer, bubbles = sprite(FOAM);

        Liquid(MixerBlockEntityBase mixer, MixerMotion motion, float foam, boolean onlyFoam, Level level,
               PoseStack.Pose pose, VertexConsumer consumer, int light) {
            this.pose = pose;
            this.consumer = consumer;
            this.level = level;
            this.light = light;
            this.upperColor = mixer.getLiquidTop();
            this.lowerColor = mixer.getLiquidBottom();
            this.lowerLiquid = sprite(mixer.isBottomRainbow() ? RAINBOW : LIQUID);
            this.upperLiquid = sprite(mixer.isTopRainbow() ? RAINBOW : LIQUID);
            this.upperLayer  = sprite(mixer.isTopRainbow() ? RAINBOW_UPPER : LIQUID_UPPER);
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
            for (int x = 0; x < SIZE; x++) {
                for (int z = 0; z < SIZE; z++) {
                    float dx = x - (SIZE - 1) / 2f, dz = z - (SIZE - 1) / 2f;
                    float distance = Mth.sqrt(dx * dx + dz * dz) / 9.2f;
                    float angle = (float) (Mth.atan2(dz, dx) / Math.PI); // -1 to 1
                    // A wave running around the jar, and a dip in the middle
                    float wave = 2.2f * distance * Mth.sin(Mth.TWO_PI * (angle - 2 * turns)) - 3 * (1 - distance);
                    angles[x][z] = angle;
                    distances[x][z] = distance;
                    heights[x][z] = height < 0.5f ? 0 : Mth.clamp(Math.round(height + swing * wave), 1, ROWS + 1);
                }
            }
        }

        private static TextureAtlasSprite sprite(ResourceLocation texture) {
            return Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(texture);
        }

        void draw() {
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

        private static Vec3 onSide(Direction side, float column, float y) {
            float across = column * PIXEL;
            return switch (side) {
                case NORTH -> new Vec3(RIGHT - across, y, LEFT);
                case SOUTH -> new Vec3(LEFT + across, y, RIGHT);
                case WEST  -> new Vec3(LEFT, y, LEFT + across);
                default    -> new Vec3(RIGHT, y, RIGHT - across);
            };
        }

        private void drawSide(Direction side, int from, int to, int row, int look) {
            float low = FLOOR + row * PIXEL, high = low + PIXEL;
            quad(side, look, onSide(side, from, high), onSide(side, from, low), onSide(side, to, low),
                onSide(side, to, high), from, textureRow(row), to, textureRow(row) + 1);
        }

        private void drawTop(int from, int to, int z, int height, int look) {
            float y = FLOOR + height * PIXEL, x0 = LEFT + from * PIXEL, x1 = LEFT + to * PIXEL;
            float z0 = LEFT + z * PIXEL, z1 = z0 + PIXEL;
            quad(Direction.UP, look, new Vec3(x0, y, z0), new Vec3(x0, y, z1), new Vec3(x1, y, z1),
                new Vec3(x1, y, z0), 16 + from, z, 16 + to, z + 1);
        }

        /** The wall between two neighbouring pixels of the surface with different heights. */
        private void drawStep(boolean alongX, int lower, int other) {
            int before = alongX ? heights[lower][other] : heights[other][lower];
            int after  = alongX ? heights[lower + 1][other] : heights[other][lower + 1];
            boolean forward = before > after;
            int high = Math.max(before, after), low = Math.min(before, after), at = forward ? lower : lower + 1;
            Direction side = alongX ? (forward ? Direction.EAST : Direction.WEST)
                                    : (forward ? Direction.SOUTH : Direction.NORTH);
            float edge = LEFT + (lower + 1) * PIXEL, start = LEFT + other * PIXEL, end = start + PIXEL;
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
            float shade = level.getShade(side, true);
            int shaded = 0xFF000000 | (int) ((color >> 16 & 255) * shade) << 16
                | (int) ((color >> 8 & 255) * shade) << 8 | (int) ((color & 255) * shade);
            vertex(side, sprite, shaded, a, u0 / 32f, v0 / 32f);
            vertex(side, sprite, shaded, b, u0 / 32f, v1 / 32f);
            vertex(side, sprite, shaded, c, u1 / 32f, v1 / 32f);
            vertex(side, sprite, shaded, d, u1 / 32f, v0 / 32f);
        }

        private void vertex(Direction side, TextureAtlasSprite sprite, int color, Vec3 at, float u, float v) {
            consumer.vertex(pose.pose(), (float) at.x, (float) at.y, (float) at.z).color(color)
                .uv(Mth.lerp(u, sprite.getU0(), sprite.getU1()), Mth.lerp(v, sprite.getV0(), sprite.getV1()))
                .uv2(light).normal(pose.normal(), side.getStepX(), side.getStepY(), side.getStepZ()).endVertex();
        }
    }
}
