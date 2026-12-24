package de.maxi.ultimate_apple_mod;

import de.maxi.ultimate_apple_mod.item.AmberEntity;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.InventoryCrafting;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.PotionEffect;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.world.World;
import net.minecraft.world.border.WorldBorder;

import javax.annotation.Nullable;
import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * What the Amber Apple does: when a protected player dies, everything they carry goes into an
 * {@link AmberEntity} instead of falling on the ground.
 *
 * {@link #preserve} is called when Forge asks what a dead player drops. At that point the death is
 * final (no totem, no other mod stopped it), keepInventory is off and items with the Curse of
 * Vanishing are already gone. Where each thing was is remembered just before, in {@link #dying}.
 */
public final class Amber {
    public static final ResourceLocation ID = new ResourceLocation(ultimate_apple_mod.MOD_ID, "amber_protection");
    public static final int DURATION = 20 * 60 * 60;

    private static final int SEARCH_RADIUS = 16, SEARCH_HEIGHT = 48;
    /** Where the amber hangs if there is no ground at all: this far above the lowest block. */
    private static final int VOID_HEIGHT = 60;
    /** In lava only the foot of the amber is covered, orange on orange would be hard to find. */
    private static final double LAVA_DEPTH = 0.45;

    private static final class Ground {
        final WeakReference<World> world;
        final Vec3d place;

        Ground(World world, Vec3d place) {
            this.world = new WeakReference<>(world);
            this.place = place;
        }
    }

    /** Where each protected player last stood safely. */
    private static final Map<UUID, Ground> LAST_GROUND = new ConcurrentHashMap<>();
    /** The slots of the things of a player who is dying right now. */
    private static final Map<UUID, IdentityHashMap<ItemStack, Integer>> SLOTS = new HashMap<>();
    /** The protection of players who were hurt in this tick. */
    private static final Map<UUID, PotionEffect> HURT = new HashMap<>();

    // -- Effect ---------------------------------------------------------------------

    public static boolean isProtected(EntityLivingBase entity) {
        return entity.isPotionActive(ModRegistries.AMBER_PROTECTION.get());
    }

    /** A copy of the effect with the time that is left, or null. */
    @Nullable
    public static PotionEffect protection(EntityLivingBase entity) {
        PotionEffect amber = entity.getActivePotionEffect(ModRegistries.AMBER_PROTECTION.get());
        return amber == null ? null : new PotionEffect(amber);
    }

    public static void protect(EntityLivingBase entity) {
        // no particles, but an icon
        entity.addPotionEffect(new PotionEffect(ModRegistries.AMBER_PROTECTION.get(), DURATION, 0, false, false));
    }

    /** For everything that saves a player from death: the amber was not needed, so it stays. */
    public static void removeOtherEffects(EntityLivingBase entity) {
        PotionEffect amber = protection(entity);
        entity.clearActivePotions();
        if (amber != null) entity.addPotionEffect(amber);
    }

    /** Called a few times per second while the effect is active. */
    public static void remember(EntityPlayerMP player) {
        if (player.onGround && player.isEntityAlive() && !player.isInLava()) {
            LAST_GROUND.put(player.getUniqueID(), new Ground(player.world, player.getPositionVector()));
        }
    }

    // -- Totem of Undying -------------------------------------------------------------

    /** Before every damage: a totem may take the effect away in a moment. */
    public static void hurt(EntityPlayerMP player) {
        PotionEffect amber = protection(player);
        if (amber != null) HURT.put(player.getUniqueID(), amber);
    }

    /** At the end of the tick: a Totem of Undying has removed all effects, but this one was not used up. */
    public static void afterDamage(MinecraftServer server) {
        if (HURT.isEmpty()) return;
        for (Map.Entry<UUID, PotionEffect> entry : HURT.entrySet()) {
            EntityPlayerMP player = server.getPlayerList().getPlayerByUUID(entry.getKey());
            if (player != null && player.isEntityAlive() && !isProtected(player)) player.addPotionEffect(entry.getValue());
        }
        HURT.clear();
    }

    // -- Death ------------------------------------------------------------------------

    /** Remembers where everything is, the drops do not know it. */
    public static void dying(EntityPlayerMP player) {
        HURT.remove(player.getUniqueID());
        if (!isProtected(player)) return;
        IdentityHashMap<ItemStack, Integer> slots = new IdentityHashMap<>();
        for (int slot = 0; slot < player.inventory.getSizeInventory(); slot++) {
            ItemStack stack = player.inventory.getStackInSlot(slot);
            if (!stack.isEmpty()) slots.put(stack, slot);
        }
        SLOTS.put(player.getUniqueID(), slots);
    }

    /** Takes the drops of a protected player. */
    public static void preserve(EntityPlayerMP player, List<EntityItem> drops) {
        IdentityHashMap<ItemStack, Integer> slots = SLOTS.remove(player.getUniqueID());
        if (!isProtected(player)) return;
        player.removePotionEffect(ModRegistries.AMBER_PROTECTION.get());

        List<AmberEntity.Kept> things = new ArrayList<>();
        for (EntityItem drop : drops) {
            Integer slot = slots == null ? null : slots.get(drop.getItem());
            keep(things, slot == null ? AmberEntity.NO_SLOT : slot, drop.getItem());
        }
        // The hotbar first, as in the inventory
        things.sort((a, b) -> Integer.compare(a.slot & 0xFFFF, b.slot & 0xFFFF));
        // On the mouse pointer and in the crafting grid, vanilla would drop these later
        List<Slot> grid = craftingSlots(player);
        keep(things, AmberEntity.NO_SLOT, player.inventory.getItemStack());
        for (Slot slot : grid) keep(things, AmberEntity.NO_SLOT, slot.getStack());

        if (!things.isEmpty()) {
            AmberEntity amber = new AmberEntity(player, findPlace(player), things);
            // If another mod does not allow the amber, vanilla drops everything as usual
            if (player.world.spawnEntity(amber)) {
                drops.clear();
                player.inventory.setItemStack(ItemStack.EMPTY);
                for (Slot slot : grid) slot.putStack(ItemStack.EMPTY);
                BlockPos place = new BlockPos(amber);
                player.sendMessage(new TextComponentTranslation("message.ultimate_apple_mod.amber_placed",
                    place.getX(), place.getY(), place.getZ()));
            }
        }
        LAST_GROUND.remove(player.getUniqueID());
    }

    private static void keep(List<AmberEntity.Kept> things, int slot, ItemStack stack) {
        // A copy, so nothing that still holds the old stack can change what is in the amber
        if (!stack.isEmpty()) things.add(new AmberEntity.Kept(slot, stack.copy()));
    }

    private static List<Slot> craftingSlots(EntityPlayer player) {
        List<Slot> result = new ArrayList<>();
        addCraftingSlots(player.inventoryContainer, result);
        if (player.openContainer != player.inventoryContainer) addCraftingSlots(player.openContainer, result);
        return result;
    }

    private static void addCraftingSlots(Container container, List<Slot> result) {
        for (Slot slot : container.inventorySlots) {
            if (slot.inventory instanceof InventoryCrafting && slot.getHasStack()) result.add(slot);
        }
    }

    // -- A place that can be reached ------------------------------------------------------

    /** As near to the death as possible, but not in the void or in a wall. In lava it swims where the player died. */
    private static Vec3d findPlace(EntityPlayerMP player) {
        World world = player.world;
        WorldBorder border = world.getWorldBorder();
        Vec3d death = new Vec3d(MathHelper.clamp(player.posX, border.minX() + 1, border.maxX() - 1), player.posY,
            MathHelper.clamp(player.posZ, border.minZ() + 1, border.maxZ() - 1));

        Vec3d place = landing(world, death);
        Ground ground = LAST_GROUND.get(player.getUniqueID());
        if (place == null && ground != null && ground.world.get() == world && border.contains(new BlockPos(ground.place))) {
            place = landing(world, ground.place);
        }
        if (place == null) place = nearby(world, death);
        if (place == null) place = new Vec3d(death.x, Math.max(death.y, VOID_HEIGHT), death.z);
        return place;
    }

    /** Down to the ground or up to the surface of the water or lava. Null: there is only the void. */
    @Nullable
    private static Vec3d landing(World world, Vec3d from) {
        int top = world.getHeight();
        BlockPos start = new BlockPos(from);
        if (start.getY() < 0) return null;

        BlockPos pos = new BlockPos(start.getX(), Math.min(start.getY(), top - 1), start.getZ());
        while (isFull(world, pos)) { // buried under sand, stuck in a wall
            pos = pos.up();
            if (pos.getY() >= top || pos.getY() > start.getY() + SEARCH_HEIGHT) return null;
        }
        if (isWater(world, pos)) {
            while (isWater(world, pos)) pos = pos.up();
            // Under ice or in a flooded cave it stays where it is
            return isFull(world, pos) ? from : at(from, pos.getY());
        }
        if (isLava(world, pos)) return inLava(world, pos, from);
        for (; pos.getY() >= 0; pos = pos.down()) {
            if (isLava(world, pos)) return at(from, pos.getY() + LAVA_DEPTH);
            if (isWater(world, pos) || isFull(world, pos)) return at(from, pos.getY() + 1);
            AxisAlignedBB shape = world.getBlockState(pos).getCollisionBoundingBox(world, pos);
            if (shape != null && shape.maxY > shape.minY) {
                double height = pos.getY() + shape.maxY;
                // In a doorway or on a slab: not higher than the player was
                return at(from, pos.getY() == start.getY() ? Math.min(height, from.y) : height);
            }
        }
        return null;
    }

    private static boolean isWater(World world, BlockPos pos) {
        return world.getBlockState(pos).getMaterial() == Material.WATER;
    }

    private static boolean isLava(World world, BlockPos pos) {
        return world.getBlockState(pos).getMaterial() == Material.LAVA;
    }

    /** In the uppermost lava of a lake, so that the top looks out. In a lava fall it stays where it is. */
    private static Vec3d inLava(World world, BlockPos pos, Vec3d from) {
        while (de.maxi.ultimate_apple_mod.block.CooledLavaBlock.isLavaSource(world.getBlockState(pos.up()))) pos = pos.up();
        return isFull(world, pos.up()) ? from : at(from, pos.getY() + LAVA_DEPTH);
    }

    /** Blocks that would hide the amber. */
    private static boolean isFull(World world, BlockPos pos) {
        IBlockState state = world.getBlockState(pos);
        return !state.getMaterial().isLiquid() && state.isFullCube() && state.getMaterial() != Material.AIR;
    }

    private static Vec3d at(Vec3d column, double y) {
        return new Vec3d(column.x, y, column.z);
    }

    /** The nearest ground around the death, in rings outwards. */
    @Nullable
    private static Vec3d nearby(World world, Vec3d death) {
        BlockPos center = new BlockPos(death);
        for (int ring = 0; ring <= SEARCH_RADIUS; ring++) {
            for (int dx = -ring; dx <= ring; dx++) {
                for (int dz = -ring; dz <= ring; dz++) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) != ring) continue;
                    BlockPos column = center.add(dx, 0, dz);
                    if (!world.isBlockLoaded(new BlockPos(column.getX(), 64, column.getZ())) || !world.getWorldBorder().contains(column)) continue;
                    Vec3d place = world.provider.isNether() ? inCave(world, column) : onSurface(world, column);
                    if (place != null) return place;
                }
            }
        }
        return null;
    }

    @Nullable
    private static Vec3d onSurface(World world, BlockPos column) {
        BlockPos top = world.getPrecipitationHeight(column);
        Vec3d place = top.getY() <= 0 ? null : landing(world, new Vec3d(top.getX() + 0.5, top.getY(), top.getZ() + 0.5));
        return place == null || isLava(world, new BlockPos(place)) ? null : place;
    }

    /** In the Nether the surface is the roof, so the search goes up and down from the death. */
    @Nullable
    private static Vec3d inCave(World world, BlockPos column) {
        for (int distance = 0; distance <= SEARCH_HEIGHT; distance++) {
            for (int sign = -1; sign <= 1; sign += 2) {
                BlockPos feet = column.up(distance * sign);
                if (feet.getY() <= 0 || feet.getY() >= world.getActualHeight() - 1) continue;
                if (isFull(world, feet.offset(EnumFacing.DOWN)) && world.isAirBlock(feet) && world.isAirBlock(feet.up())) {
                    return new Vec3d(feet.getX() + 0.5, feet.getY(), feet.getZ() + 0.5);
                }
            }
        }
        return null;
    }

    private Amber() {}
}
