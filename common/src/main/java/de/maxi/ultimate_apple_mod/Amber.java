package de.maxi.ultimate_apple_mod;

import de.maxi.ultimate_apple_mod.item.AmberEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.TranslatableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.border.WorldBorder;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * What the Amber Apple does: when a protected player dies, everything they carry goes into an
 * {@link AmberEntity} instead of falling on the ground.
 *
 * {@link #preserve} is called right before vanilla drops the inventory. At that point the death
 * is final (no totem, no other mod stopped it), keepInventory is off and items with the Curse
 * of Vanishing are already gone.
 */
public final class Amber {

    public static final ResourceLocation ID = ResourceLocation.tryParse("ultimate_apple_mod:amber_protection");

    public static final int DURATION = 20 * 60 * 60;

    private static final int SEARCH_RADIUS = 16, SEARCH_HEIGHT = 48;
    /** Where the amber hangs if there is no ground at all: this far above the lowest block. */
    private static final int VOID_HEIGHT = 60;
    /** In lava only the foot of the amber is covered, orange on orange would be hard to find. */
    private static final double LAVA_DEPTH = 0.45;

    private static final class Ground {
        final WeakReference<Level> level;
        final Vec3 place;

        Ground(WeakReference<Level> level, Vec3 place) {
            this.level = level; this.place = place;
        }
    }

    /** Where each protected player last stood safely. */
    private static final Map<UUID, Ground> LAST_GROUND = new ConcurrentHashMap<>();

    // ── Effect ─────────────────────────────────────────────────────────────

    public static boolean isProtected(LivingEntity entity) {
        return entity.hasEffect(ModRegistries.AMBER_PROTECTION.get());
    }

    /** A copy of the effect with the time that is left, or null. */
    @Nullable
    public static MobEffectInstance protection(LivingEntity entity) {
        MobEffectInstance amber = entity.getEffect(ModRegistries.AMBER_PROTECTION.get());
        return amber == null ? null : new MobEffectInstance(amber);
    }

    public static void protect(LivingEntity entity) {
        // no particles, but an icon
        entity.addEffect(new MobEffectInstance(ModRegistries.AMBER_PROTECTION.get(), DURATION, 0, false, false, true));
    }

    /** For everything that saves a player from death: the amber was not needed, so it stays. */
    public static void removeOtherEffects(LivingEntity entity) {
        MobEffectInstance amber = protection(entity);
        entity.removeAllEffects();
        if (amber != null) entity.addEffect(amber);
    }

    /** Called a few times per second while the effect is active. */
    public static void remember(ServerPlayer player) {
        if (player.isOnGround() && player.isAlive() && !player.isInLava()) {
            LAST_GROUND.put(player.getUUID(), new Ground(new WeakReference<>(player.level), player.position()));
        }
    }

    // ── Death ──────────────────────────────────────────────────────────────

    public static void preserve(Player dead) {
        if (!(dead instanceof ServerPlayer) || !isProtected(dead)) return;
        ServerPlayer player = (ServerPlayer) dead;
        player.removeEffect(ModRegistries.AMBER_PROTECTION.get());

        List<AmberEntity.Kept> things = new ArrayList<>();
        Inventory inventory = player.inventory;
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            keep(things, slot, inventory.getItem(slot));
        }
        // On the mouse pointer and in the crafting grid, vanilla would drop these later
        ItemStack carried = inventory.getCarried();
        List<Slot> grid = craftingSlots(player);
        keep(things, AmberEntity.NO_SLOT, carried);
        for (Slot slot : grid) keep(things, AmberEntity.NO_SLOT, slot.getItem());

        if (!things.isEmpty()) {
            AmberEntity amber = new AmberEntity(player, findPlace(player), things);
            // If another mod does not allow the amber, vanilla drops everything as usual
            if (player.level.addFreshEntity(amber)) {
                for (int slot = 0; slot < inventory.getContainerSize(); slot++) inventory.setItem(slot, ItemStack.EMPTY);
                inventory.setCarried(ItemStack.EMPTY);
                for (Slot slot : grid) slot.set(ItemStack.EMPTY);
                BlockPos place = amber.blockPosition();
                player.displayClientMessage(new TranslatableComponent("message.ultimate_apple_mod.amber_placed",
                    place.getX(), place.getY(), place.getZ()), false);
            }
        }
        LAST_GROUND.remove(player.getUUID());
    }

    private static void keep(List<AmberEntity.Kept> things, int slot, ItemStack stack) {
        // A copy, so nothing that still holds the old stack can change what is in the amber
        if (!stack.isEmpty()) things.add(new AmberEntity.Kept(slot, stack.copy()));
    }

    private static List<Slot> craftingSlots(Player player) {
        List<Slot> result = new ArrayList<>();
        addCraftingSlots(player.inventoryMenu, result);
        if (player.containerMenu != player.inventoryMenu) addCraftingSlots(player.containerMenu, result);
        return result;
    }

    private static void addCraftingSlots(AbstractContainerMenu menu, List<Slot> result) {
        for (Slot slot : menu.slots) {
            if (slot.container instanceof CraftingContainer && slot.hasItem()) result.add(slot);
        }
    }

    // ── A place that can be reached ────────────────────────────────────────

    /** As near to the death as possible, but not in the void or in a wall. In lava it swims where the player died. */
    private static Vec3 findPlace(ServerPlayer player) {
        Level level = player.level;
        WorldBorder border = level.getWorldBorder();
        Vec3 death = new Vec3(Mth.clamp(player.getX(), border.getMinX() + 1, border.getMaxX() - 1), player.getY(),
            Mth.clamp(player.getZ(), border.getMinZ() + 1, border.getMaxZ() - 1));

        Vec3 place = landing(level, death);
        Ground ground = LAST_GROUND.get(player.getUUID());
        if (place == null && ground != null && ground.level.get() == level
                && border.isWithinBounds(new BlockPos(ground.place))) {
            place = landing(level, ground.place);
        }
        if (place == null) place = nearby(level, death);
        if (place == null) place = new Vec3(death.x, Math.max(death.y, VOID_HEIGHT), death.z);
        return place;
    }

    /** Down to the ground or up to the surface of the water or lava. Null: there is only the void. */
    @Nullable
    private static Vec3 landing(Level level, Vec3 from) {
        int bottom = 0, top = level.getMaxBuildHeight();
        BlockPos start = new BlockPos(from);
        if (start.getY() < bottom) return null;
        BlockPos.MutableBlockPos pos = start.mutable();
        pos.setY(Math.min(start.getY(), top - 1));

        while (isFull(level, pos)) { // buried under sand, stuck in a wall
            pos.move(Direction.UP);
            if (pos.getY() >= top || pos.getY() > start.getY() + SEARCH_HEIGHT) return null;
        }
        if (level.getFluidState(pos).is(FluidTags.WATER)) {
            while (level.getFluidState(pos).is(FluidTags.WATER)) pos.move(Direction.UP);
            // Under ice or in a flooded cave it stays where it is
            return isFull(level, pos) ? from : at(from, pos.getY());
        }
        if (isLava(level, pos)) return inLava(level, pos, from);
        for (; pos.getY() >= bottom; pos.move(Direction.DOWN)) {
            if (isLava(level, pos)) return at(from, pos.getY() + LAVA_DEPTH);
            if (level.getFluidState(pos).is(FluidTags.WATER)) return at(from, pos.getY() + 1);
            if (isFull(level, pos)) return at(from, pos.getY() + 1);
            VoxelShape shape = level.getBlockState(pos).getCollisionShape(level, pos);
            if (!shape.isEmpty()) {
                double height = pos.getY() + shape.max(Direction.Axis.Y);
                // In a doorway or on a slab: not higher than the player was
                return at(from, pos.getY() == start.getY() ? Math.min(height, from.y) : height);
            }
        }
        return null;
    }

    private static boolean isLava(Level level, BlockPos pos) {
        return level.getFluidState(pos).is(FluidTags.LAVA);
    }

    /** In the uppermost lava of a lake, so that the top looks out. In a lava fall it stays where it is. */
    private static Vec3 inLava(Level level, BlockPos.MutableBlockPos pos, Vec3 from) {
        while (isLava(level, pos.above()) && level.getFluidState(pos.above()).isSource()) pos.move(Direction.UP);
        return isFull(level, pos.above()) ? from : at(from, pos.getY() + LAVA_DEPTH);
    }

    /** Blocks that would hide the amber. */
    private static boolean isFull(Level level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        return level.getFluidState(pos).isEmpty() && Block.isShapeFullBlock(state.getShape(level, pos));
    }

    private static Vec3 at(Vec3 column, double y) {
        return new Vec3(column.x, y, column.z);
    }

    /** The nearest ground around the death, in rings outwards. */
    @Nullable
    private static Vec3 nearby(Level level, Vec3 death) {
        BlockPos center = new BlockPos(death);
        for (int ring = 0; ring <= SEARCH_RADIUS; ring++) {
            for (int dx = -ring; dx <= ring; dx++) {
                for (int dz = -ring; dz <= ring; dz++) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) != ring) continue;
                    BlockPos column = center.offset(dx, 0, dz);
                    if (!level.hasChunkAt(column) || !level.getWorldBorder().isWithinBounds(column)) continue;
                    Vec3 place = level.dimensionType().hasCeiling() ? inCave(level, column) : onSurface(level, column);
                    if (place != null) return place;
                }
            }
        }
        return null;
    }

    @Nullable
    private static Vec3 onSurface(Level level, BlockPos column) {
        int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING, column.getX(), column.getZ());
        Vec3 place = y <= 0 ? null : landing(level, Vec3.atBottomCenterOf(new BlockPos(column.getX(), y, column.getZ())));
        return place == null || isLava(level, new BlockPos(place)) ? null : place;
    }

    /** In the Nether the surface is the roof, so the search goes up and down from the death. */
    @Nullable
    private static Vec3 inCave(Level level, BlockPos column) {
        for (int distance = 0; distance <= SEARCH_HEIGHT; distance++) {
            for (int sign = -1; sign <= 1; sign += 2) {
                BlockPos feet = column.above(distance * sign);
                if (feet.getY() <= 0) continue;
                if (feet.getY() >= level.dimensionType().logicalHeight() - 1) continue;
                if (isFull(level, feet.below()) && level.isEmptyBlock(feet) && level.isEmptyBlock(feet.above())) {
                    return Vec3.atBottomCenterOf(feet);
                }
            }
        }
        return null;
    }

    private Amber() {}
}
