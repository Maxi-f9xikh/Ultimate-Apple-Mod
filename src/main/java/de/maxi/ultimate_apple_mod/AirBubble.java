package de.maxi.ultimate_apple_mod;

import it.unimi.dsi.fastutil.longs.LongArrayList;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import net.minecraft.block.BlockDynamicLiquid;
import net.minecraft.block.BlockLilyPad;
import net.minecraft.block.BlockLiquid;
import net.minecraft.block.BlockReed;
import net.minecraft.block.BlockStaticLiquid;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.item.EntityBoat;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * What the Sponge Apple does: the water around the player is taken away for a while and put back
 * behind them. {@link AirBubbleData} remembers what was where, also over a restart.
 *
 * All of this happens without updates of the neighbours, so the water around the bubble does not
 * notice. Liquid that begins to flow next to a bubble for another reason is put to sleep at the end
 * of the same tick and has to wait until the bubble is gone. (Flowing takes the game at least five
 * ticks to start. In 1.12.2 a liquid that flows is another block than one that stands still.)
 */
public final class AirBubble {
    private static final double RADIUS = 4;
    /** Water comes back a little further away, so that it does not change at every step. */
    private static final double KEEP_RADIUS = 4.75;
    /** Liquid up to here may not flow. */
    private static final double SLEEP_RADIUS = 6;
    /** Faster than any fall, in blocks per tick. */
    private static final double MAX_STEP = 5;
    /** Send to the players, but no updates of the neighbours. */
    private static final int QUIET = 2 | 16;

    private static final class Bubble {
        final int dimension;
        final Vec3d center;
        /** How far the player came in the last tick. */
        final Vec3d step;
        final int tick;
        final float fall;

        Bubble(int dimension, Vec3d center, Vec3d step, int tick, float fall) {
            this.dimension = dimension;
            this.center = center;
            this.step = step;
            this.tick = tick;
            this.fall = fall;
        }
    }

    private static final Map<UUID, Bubble> BUBBLES = new HashMap<>();
    /** How deep the players had fallen when they came to a place that is or was full of water. */
    private static final Map<UUID, Float> FALLS = new HashMap<>();
    /** Liquids that wait for the end of a bubble, for each dimension. */
    private static final Map<Integer, LongOpenHashSet> ASLEEP = new HashMap<>();
    /** Plants that broke in this tick, only because the bubble has taken their water. */
    private static final Map<Integer, Map<BlockPos, IBlockState>> BROKEN_PLANTS = new HashMap<>();
    /** Nothing to do in any dimension. */
    private static boolean idle = true;

    /** Called by the effect on every tick. */
    public static void keepActive(EntityPlayerMP player) {
        if (!player.isEntityAlive() || player.isSpectator() || player.getRidingEntity() instanceof EntityBoat) return;
        Bubble last = BUBBLES.get(player.getUniqueID());
        if (last != null && last.dimension != player.dimension) last = null;
        Vec3d center = player.getPositionVector().add(0, 1, 0);
        Vec3d step = last == null ? Vec3d.ZERO : center.subtract(last.center);
        if (step.lengthSquared() > MAX_STEP * MAX_STEP) {
            step = Vec3d.ZERO; // teleported
            last = null;
        }
        // Water ends every fall in this game, but with a bubble there is no water to land in. When the
        // connection stutters, many steps arrive at once and get ahead of the drying.
        if (last != null && player.fallDistance == 0 && last.fall > 0 && !player.onGround && step.y < 0 && player.isInWater()) {
            player.fallDistance = last.fall;
        }
        limitFall(player);
        BUBBLES.put(player.getUniqueID(), new Bubble(player.dimension, center, step,
            player.server.getTickCounter(), player.fallDistance));
        idle = false;
    }

    // -- Falling --------------------------------------------------------------------

    public static boolean hasBubble(EntityPlayerMP player) {
        return BUBBLES.containsKey(player.getUniqueID());
    }

    /** Sinking to the bottom of the sea is no fall, only the way through the air above it counts. */
    public static void limitFall(EntityPlayerMP player) {
        BlockPos pos = new BlockPos(player);
        boolean sea = AirBubbleData.get(player.world).removed.containsKey(pos.toLong()) || isWater(player.world.getBlockState(pos));
        if (sea) player.fallDistance = FALLS.merge(player.getUniqueID(), player.fallDistance, Math::min);
        else FALLS.remove(player.getUniqueID());
    }

    private static boolean isWater(IBlockState state) {
        return state.getMaterial() == Material.WATER && state.getBlock() instanceof BlockLiquid;
    }

    // -- Ticks ------------------------------------------------------------------------

    public static void onServerStarted() {
        BUBBLES.clear();
        FALLS.clear();
        ASLEEP.clear();
        BROKEN_PLANTS.clear();
        idle = false; // look once for water from before a crash
    }

    /** All water is back before the world is saved for the last time. */
    public static void onServerStopping(MinecraftServer server) {
        BUBBLES.clear();
        FALLS.clear();
        for (WorldServer world : server.worlds) {
            AirBubbleData data = AirBubbleData.get(world);
            refill(world, data, Collections.<Vec3d>emptyList());
            wakeUp(world, Collections.<Vec3d>emptyList());
            if (data.returned.isEmpty()) continue;
            data.returned.clear();
            data.markDirty();
        }
        idle = true;
    }

    /** Called at the end of every server tick. */
    public static void tick(MinecraftServer server) {
        if (idle) return;
        int now = server.getTickCounter();
        // The effect did not run: it is over, or the player has died or left
        BUBBLES.values().removeIf(bubble -> bubble.tick != now);
        FALLS.keySet().retainAll(BUBBLES.keySet());

        boolean busy = !BUBBLES.isEmpty();
        for (WorldServer world : server.worlds) {
            AirBubbleData data = AirBubbleData.get(world);
            putPlantsBack(world);
            List<Vec3d> centers = centers(world);
            boolean first = data.removed.isEmpty();
            for (Vec3d center : centers) dry(world, data, center);
            refill(world, data, centers);
            for (Vec3d center : centers) putToSleep(world, center);
            wakeUp(world, centers);
            // Write it down soon, the chunks can be saved at any time
            if (data.isDirty() && (now % 20 == 0 || first && !data.removed.isEmpty())) world.getPerWorldStorage().saveAllData();
            busy |= !data.removed.isEmpty() || ASLEEP.containsKey(world.provider.getDimension());
        }
        idle = !busy;
    }

    private static List<Vec3d> centers(World world) {
        List<Vec3d> centers = new ArrayList<>();
        for (Bubble bubble : BUBBLES.values()) {
            if (bubble.dimension != world.provider.getDimension()) continue;
            centers.add(bubble.center);
            // The water would end a fall, so it has to be gone before a fast player is there
            if (bubble.step.lengthSquared() < 1) continue;
            centers.add(bubble.center.add(bubble.step));
            centers.add(bubble.center.add(bubble.step.scale(2)));
        }
        return centers;
    }

    private static boolean isInside(BlockPos pos, Vec3d center, double radius) {
        return center.squareDistanceTo(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) <= radius * radius;
    }

    private static boolean isInsideAny(BlockPos pos, List<Vec3d> centers, double radius) {
        for (Vec3d center : centers) {
            if (isInside(pos, center, radius)) return true;
        }
        return false;
    }

    private static Iterable<BlockPos> around(Vec3d center, double radius) {
        return BlockPos.getAllInBox(new BlockPos(center.subtract(radius, radius, radius)), new BlockPos(center.add(radius, radius, radius)));
    }

    // -- Taking the water away and bringing it back -------------------------------------

    private static void dry(WorldServer world, AirBubbleData data, Vec3d center) {
        for (BlockPos pos : around(center, RADIUS)) {
            if (!isInside(pos, center, RADIUS) || !world.isBlockLoaded(pos)) continue;
            IBlockState state = world.getBlockState(pos);
            if (!isWater(state)) continue;
            // Water that flowed in later does not replace what was there first
            boolean source = state.getValue(BlockLiquid.LEVEL) == 0;
            if (source || !data.removed.containsKey(pos.toLong())) data.remember(pos.toLong(), state);
            world.setBlockState(pos, Blocks.AIR.getDefaultState(), QUIET);
        }
    }

    private static void refill(WorldServer world, AirBubbleData data, List<Vec3d> centers) {
        if (data.removed.isEmpty()) return;
        LongArrayList places = new LongArrayList();
        for (long place : data.removed.keySet()) {
            BlockPos pos = BlockPos.fromLong(place);
            if (!isInsideAny(pos, centers, KEEP_RADIUS) && world.isBlockLoaded(pos)) places.add(place);
        }
        for (long place : places) {
            BlockPos pos = BlockPos.fromLong(place);
            IBlockState before = data.removed.get(place), now = world.getBlockState(pos);
            boolean flowedIn = isWater(now) && now.getValue(BlockLiquid.LEVEL) != 0;
            // Built by a player: the water has to make room, as always
            if (now != before && (now.getMaterial() == Material.AIR || flowedIn)) world.setBlockState(pos, before, QUIET);
            data.giveBack(place);
        }
        // Something was dug away in the bubble: now the water may flow there
        for (long place : places) {
            BlockPos pos = BlockPos.fromLong(place);
            IBlockState state = world.getBlockState(pos);
            if (!(state.getBlock() instanceof BlockStaticLiquid)) continue;
            for (EnumFacing side : EnumFacing.VALUES) {
                BlockPos next = pos.offset(side);
                if (side == EnumFacing.UP || data.removed.containsKey(next.toLong())) continue;
                if (!world.isBlockLoaded(next) || !world.isAirBlock(next)) continue;
                flow(world, pos, state);
                break;
            }
        }
    }

    /** Water that is back is safe once its chunk was saved. */
    public static void onChunkSaved(World world, ChunkPos chunk) {
        if (world.isRemote || !(world instanceof WorldServer) || world.getPerWorldStorage() == null) return;
        AirBubbleData data = AirBubbleData.get(world);
        if (data.returned.isEmpty()) return;
        boolean changed = data.returned.keySet().removeIf((Long place) -> {
            BlockPos pos = BlockPos.fromLong(place);
            return pos.getX() >> 4 == chunk.x && pos.getZ() >> 4 == chunk.z;
        });
        if (changed) data.markDirty();
    }

    // -- Plants that need the water --------------------------------------------------------

    /**
     * Lily pads and sugar cane look for their water at random ticks, so without this they would break next to a
     * bubble. True: the plant drops nothing and is back at the end of the tick.
     */
    public static boolean savePlant(World world, BlockPos pos, IBlockState state) {
        if (idle || !(world instanceof WorldServer)) return false;
        AirBubbleData data = AirBubbleData.get(world);
        if (data.removed.isEmpty()) return false;
        Map<BlockPos, IBlockState> broken = BROKEN_PLANTS.computeIfAbsent(world.provider.getDimension(), key -> new LinkedHashMap<>());
        if (!missesOnlyWater(world, data, pos, state) && !(state.getBlock() instanceof BlockReed && broken.containsKey(pos.down()))) return false;
        broken.put(pos.toImmutable(), state);
        return true;
    }

    private static boolean missesOnlyWater(World world, AirBubbleData data, BlockPos pos, IBlockState state) {
        BlockPos below = pos.down();
        if (state.getBlock() instanceof BlockLilyPad) return isDried(world, data, below);
        if (!(state.getBlock() instanceof BlockReed)) return false;
        Material ground = world.getBlockState(below).getMaterial();
        if (ground != Material.GRASS && ground != Material.GROUND && ground != Material.SAND) return false;
        for (EnumFacing side : EnumFacing.Plane.HORIZONTAL) {
            if (isDried(world, data, below.offset(side))) return true;
        }
        return false;
    }

    private static boolean isDried(World world, AirBubbleData data, BlockPos pos) {
        return data.removed.containsKey(pos.toLong()) && world.isAirBlock(pos);
    }

    private static void putPlantsBack(WorldServer world) {
        Map<BlockPos, IBlockState> broken = BROKEN_PLANTS.remove(world.provider.getDimension());
        if (broken == null) return;
        for (Map.Entry<BlockPos, IBlockState> plant : broken.entrySet()) {
            if (world.isAirBlock(plant.getKey())) world.setBlockState(plant.getKey(), plant.getValue(), QUIET);
        }
    }

    // -- Liquids next to a bubble ---------------------------------------------------------

    private static void putToSleep(WorldServer world, Vec3d center) {
        for (BlockPos pos : around(center, SLEEP_RADIUS)) {
            if (!isInside(pos, center, SLEEP_RADIUS) || !world.isBlockLoaded(pos)) continue;
            IBlockState state = world.getBlockState(pos);
            if (!(state.getBlock() instanceof BlockDynamicLiquid)) continue;
            BlockLiquid still = BlockLiquid.getStaticBlock(state.getMaterial());
            world.setBlockState(pos, still.getDefaultState().withProperty(BlockLiquid.LEVEL, state.getValue(BlockLiquid.LEVEL)), QUIET);
            ASLEEP.computeIfAbsent(world.provider.getDimension(), key -> new LongOpenHashSet()).add(pos.toLong());
        }
    }

    private static void wakeUp(WorldServer world, List<Vec3d> centers) {
        LongOpenHashSet asleep = ASLEEP.get(world.provider.getDimension());
        if (asleep == null) return;
        LongArrayList awake = new LongArrayList();
        for (long place : asleep) {
            if (!isInsideAny(BlockPos.fromLong(place), centers, SLEEP_RADIUS)) awake.add(place);
        }
        for (long place : awake) {
            asleep.remove(place);
            BlockPos pos = BlockPos.fromLong(place);
            if (!world.isBlockLoaded(pos)) continue;
            IBlockState state = world.getBlockState(pos);
            if (state.getBlock() instanceof BlockStaticLiquid) flow(world, pos, state);
        }
        if (asleep.isEmpty()) ASLEEP.remove(world.provider.getDimension());
    }

    /** The liquid looks for its way again. */
    private static void flow(World world, BlockPos pos, IBlockState state) {
        BlockLiquid flowing = BlockLiquid.getFlowingBlock(state.getMaterial());
        world.setBlockState(pos, flowing.getDefaultState().withProperty(BlockLiquid.LEVEL, state.getValue(BlockLiquid.LEVEL)), QUIET);
        world.scheduleUpdate(pos, flowing, flowing.tickRate(world));
    }

    private AirBubble() {}
}
