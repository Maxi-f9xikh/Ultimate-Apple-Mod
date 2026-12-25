package de.maxi.ultimate_apple_mod;

import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import it.unimi.dsi.fastutil.longs.LongArrays;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.BaseCoralPlantTypeBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * What the Sponge Apple does: a bubble of air around the player. The water in it is taken away
 * and comes back exactly as it was as soon as no bubble is there any more, no matter why.
 *
 * {@link AirBubbleData} remembers the water. Everything here changes blocks without telling their
 * neighbours, so the sea around the bubble stays still. Water that starts to flow next to a
 * bubble for another reason has to wait until the bubble is gone ({@code BubbleFluidMixin}).
 */
public final class AirBubble {

    private static final double RADIUS = 4;
    /** Water comes back a little further away, so that it does not change at every step. */
    private static final double KEEP_RADIUS = 4.75;
    /** Faster than any fall, in blocks per tick. */
    private static final double MAX_STEP = 5;
    /** Send to the players, but no updates of the neighbours. */
    private static final int QUIET = 2 | 16;
    private static final int WAIT = 20;

    /** step: how far the player came in the last tick. */
    private static final class Bubble {
        final ResourceKey<Level> level;
        final Vec3 center, step;
        final int tick;

        Bubble(ResourceKey<Level> level, Vec3 center, Vec3 step, int tick) {
            this.level = level; this.center = center; this.step = step; this.tick = tick;
        }
    }

    private static final Map<UUID, Bubble> bubbles = new HashMap<>();
    /** How deep the players had fallen when they came to a place that is or was full of water. */
    private static final Map<UUID, Float> falls = new HashMap<>();
    /** Nothing to do in any dimension. Keeps the fluids fast when nobody uses the apple. */
    private static volatile boolean idle = true;

    /** Called by the effect on every tick. */
    public static void keepActive(ServerPlayer player) {
        if (!player.isAlive() || player.isSpectator() || player.getVehicle() instanceof Boat) return;
        ServerLevel level = player.getLevel();
        Bubble last = bubbles.get(player.getUUID());
        limitFall(player);
        Vec3 center = player.position().add(0, 1, 0);
        Vec3 step = last == null || last.level != level.dimension() ? Vec3.ZERO : center.subtract(last.center);
        if (step.lengthSqr() > MAX_STEP * MAX_STEP) step = Vec3.ZERO; // teleported
        bubbles.put(player.getUUID(), new Bubble(level.dimension(), center, step,
            level.getServer().getTickCount()));
        idle = false;
    }

    // ── Falling ────────────────────────────────────────────────────────────

    /**
     * True if water does not end the fall of this entity: there is no water to land in. The water below is
     * taken away in time, but when the connection stutters, many steps arrive at once and get ahead of that.
     */
    public static boolean fallsThroughWater(Entity entity) {
        return entity instanceof ServerPlayer && bubbles.containsKey(entity.getUUID());
    }

    /** Sinking to the bottom of the sea is no fall, only the way through the air above it counts. */
    public static void limitFall(ServerPlayer player) {
        BlockPos pos = player.blockPosition();
        boolean sea = AirBubbleData.get(player.getLevel()).removed.containsKey(pos.asLong())
            || player.level.getFluidState(pos).is(FluidTags.WATER);
        if (sea) player.fallDistance = falls.merge(player.getUUID(), player.fallDistance, Math::min);
        else falls.remove(player.getUUID());
    }

    public static void onServerStarted(MinecraftServer server) {
        bubbles.clear();
        falls.clear();
        idle = false; // look once for water from before a crash
    }

    /** All water is back before the world is saved for the last time. */
    public static void onServerStopping(MinecraftServer server) {
        bubbles.clear();
        falls.clear();
        for (ServerLevel level : server.getAllLevels()) {
            AirBubbleData data = AirBubbleData.get(level);
            refill(level, data, Collections.emptyList());
            if (data.returned.isEmpty()) continue;
            data.returned.clear();
            data.setDirty();
        }
        idle = true;
    }

    /** Called at the end of every server tick. */
    public static void tick(MinecraftServer server) {
        if (idle) return;
        int now = server.getTickCount();
        // The effect did not run: it is over, or the player has died or left
        bubbles.values().removeIf(bubble -> bubble.tick != now);
        falls.keySet().retainAll(bubbles.keySet());

        boolean busy = !bubbles.isEmpty();
        for (ServerLevel level : server.getAllLevels()) {
            AirBubbleData data = AirBubbleData.get(level);
            List<Vec3> centers = centers(level);
            boolean first = data.removed.isEmpty();
            for (Vec3 center : centers) dry(level, data, center);
            refill(level, data, centers);
            if (now % 20 == 0) forgetSaved(level, data);
            // Write it down soon, the chunks can be saved at any time
            if (data.isDirty() && (now % 20 == 0 || first && !data.removed.isEmpty())) level.getDataStorage().save();
            busy |= !data.removed.isEmpty() || !data.returned.isEmpty();
        }
        idle = !busy;
    }

    private static List<Vec3> centers(Level level) {
        List<Vec3> centers = new ArrayList<>();
        for (Bubble bubble : bubbles.values()) {
            if (bubble.level != level.dimension()) continue;
            centers.add(bubble.center);
            // The game looks for water on the way of everything that is fast, and would end the fall there
            if (bubble.step.lengthSqr() < 1) continue;
            centers.add(bubble.center.add(bubble.step));
            centers.add(bubble.center.add(bubble.step.scale(2)));
        }
        return centers;
    }

    private static boolean isInside(BlockPos pos, Vec3 center, double radius) {
        return center.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) <= radius * radius;
    }

    private static boolean isInsideAny(BlockPos pos, List<Vec3> centers) {
        for (Vec3 center : centers) {
            if (isInside(pos, center, KEEP_RADIUS)) return true;
        }
        return false;
    }

    // ── Taking the water away ──────────────────────────────────────────────

    private static void dry(ServerLevel level, AirBubbleData data, Vec3 center) {
        for (BlockPos pos : BlockPos.betweenClosed(new BlockPos(center.subtract(RADIUS, RADIUS, RADIUS)),
                new BlockPos(center.add(RADIUS, RADIUS, RADIUS)))) {
            if (!isInside(pos, center, RADIUS) || !level.isLoaded(pos)) continue;
            BlockState state = level.getBlockState(pos);
            FluidState fluid = state.getFluidState();
            if (fluid.isEmpty() || !fluid.getType().isSame(Fluids.WATER)) continue;
            BlockState dry = dried(level, pos, state);
            if (dry == null) continue;

            // Water that flowed in later does not replace what was there first
            boolean flowedIn = state.getBlock() instanceof LiquidBlock && !fluid.isSource();
            if (!flowedIn || !data.removed.containsKey(pos.asLong())) data.remember(pos.asLong(), state);
            level.setBlock(pos, dry, QUIET);
        }
    }

    /** The same block without water; air for water itself and for plants that need it. Null: cannot be dried. */
    private static BlockState dried(Level level, BlockPos pos, BlockState state) {
        if (staysWithoutWater(state)) return state.setValue(BlockStateProperties.WATERLOGGED, false);
        boolean plantOrWater = !state.getBlock().isEntityBlock() && state.getCollisionShape(level, pos).isEmpty();
        return plantOrWater ? Blocks.AIR.defaultBlockState() : null;
    }

    /** Corals would die without water, so they disappear for a while like seagrass. */
    private static boolean staysWithoutWater(BlockState state) {
        return state.hasProperty(BlockStateProperties.WATERLOGGED) && !(state.getBlock() instanceof BaseCoralPlantTypeBlock);
    }

    // ── Bringing it back ───────────────────────────────────────────────────

    private static void refill(ServerLevel level, AirBubbleData data, List<Vec3> centers) {
        if (data.removed.isEmpty()) return;
        LongArrayList places = new LongArrayList();
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (long place : data.removed.keySet()) {
            pos.set(place);
            if (!isInsideAny(pos, centers) && level.isLoaded(pos)) places.add(place);
        }
        // From the ground up, so that every plant finds the one below it
        long[] order = places.toLongArray();
        LongArrays.mergeSort(order, (long a, long b) -> Integer.compare(BlockPos.getY(a), BlockPos.getY(b)));
        for (long place : order) {
            BlockState before = data.removed.get(place);
            refill(level, data, BlockPos.of(place), before);
            data.giveBack(place);
        }
    }

    private static void refill(ServerLevel level, AirBubbleData data, BlockPos pos, BlockState before) {
        BlockState now = level.getBlockState(pos);
        if (now == before) return;

        if (staysWithoutWater(before) && now.is(before.getBlock())) {
            if (now.getValue(BlockStateProperties.WATERLOGGED)) return;
            BlockState wet = now.setValue(BlockStateProperties.WATERLOGGED, true);
            // A campfire or candle that was lit in the bubble goes out
            if (wet.hasProperty(BlockStateProperties.LIT)) wet = wet.setValue(BlockStateProperties.LIT, false);
            level.setBlock(pos, wet, QUIET);
            level.getLiquidTicks().scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
            return;
        }
        boolean flowedIn = now.getBlock() instanceof LiquidBlock && now.getFluidState().getType() == Fluids.FLOWING_WATER;
        if (!now.isAir() && !flowedIn) return; // built by a player: the water has to make room, as always

        boolean plant = !(before.getBlock() instanceof LiquidBlock) && !staysWithoutWater(before);
        // Tall seagrass only grows where there is water already
        if (plant) level.setBlock(pos, Blocks.WATER.defaultBlockState(), QUIET);
        // The block that was full of water, or the ground below the plant, is gone: only the water is left
        boolean lost = staysWithoutWater(before)
            || plant && !data.removed.containsKey(pos.below().asLong()) && !before.canSurvive(level, pos);
        BlockState back = lost ? Blocks.WATER.defaultBlockState() : before;
        level.setBlock(pos, back, QUIET);
        // Lets the column above it rise again, in case it has changed meanwhile
        if (back.is(Blocks.BUBBLE_COLUMN)) level.getBlockTicks().scheduleTick(pos, Blocks.BUBBLE_COLUMN, WAIT);
    }

    /** Water that is back is safe once its chunk was saved. */
    private static void forgetSaved(ServerLevel level, AirBubbleData data) {
        if (data.returned.isEmpty()) return;
        Map<Long, Boolean> saved = new HashMap<>();
        boolean changed = data.returned.keySet().removeIf((long place) -> saved.computeIfAbsent(
            Long.valueOf(SectionPos.asLong(BlockPos.getX(place) >> 4, 0, BlockPos.getZ(place) >> 4)), key -> {
                LevelChunk chunk = level.getChunkSource().getChunkNow(BlockPos.getX(place) >> 4, BlockPos.getZ(place) >> 4);
                return chunk == null || !chunk.isUnsaved();
            }));
        if (changed) data.setDirty();
    }

    // ── Fluids next to a bubble ────────────────────────────────────────────

    /** True if a fluid must not flow to this place now. It tries again later. */
    public static boolean stopsFlow(LevelAccessor world, BlockPos to, Direction direction) {
        if (idle || !(world instanceof ServerLevel)) return false;
        ServerLevel level = (ServerLevel) world;
        BlockPos from = to.relative(direction.getOpposite());
        FluidState fluid = level.getFluidState(from);
        boolean water = fluid.getType().isSame(Fluids.WATER);
        if (!AirBubbleData.get(level).removed.containsKey(to.asLong()) && !(water && isInsideAny(to, centers(level)))) return false;
        if (!fluid.isEmpty()) level.getLiquidTicks().scheduleTick(from, fluid.getType(), WAIT);
        return true;
    }

    /** True if a fluid touches a place whose water is missing. It would dry up or look for a new way, so it waits. */
    public static boolean holdsStill(Level world, BlockPos pos, FluidState fluid) {
        if (idle || !(world instanceof ServerLevel)) return false;
        ServerLevel level = (ServerLevel) world;
        Long2ObjectMap<BlockState> removed = AirBubbleData.get(level).removed;
        if (removed.isEmpty()) return false;
        for (Direction side : Direction.values()) {
            if (removed.containsKey(pos.relative(side).asLong())) {
                level.getLiquidTicks().scheduleTick(pos, fluid.getType(), WAIT);
                return true;
            }
        }
        return false;
    }

    /** True if the water below a bubble column is missing. The column would turn into plain water, so it waits. */
    public static boolean holdsColumn(LevelAccessor world, BlockPos pos) {
        if (idle || !(world instanceof ServerLevel)) return false;
        ServerLevel level = (ServerLevel) world;
        if (!AirBubbleData.get(level).removed.containsKey(pos.below().asLong())) return false;
        level.getBlockTicks().scheduleTick(pos, Blocks.BUBBLE_COLUMN, WAIT);
        return true;
    }

    private AirBubble() {}
}
