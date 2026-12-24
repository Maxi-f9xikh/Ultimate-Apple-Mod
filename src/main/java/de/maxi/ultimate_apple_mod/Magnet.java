package de.maxi.ultimate_apple_mod;

import net.minecraft.item.ItemStack;
import de.maxi.ultimate_apple_mod.item.AppleCoreItem;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.item.EntityXPOrb;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/**
 * What the Magnet Apple does:
 *   - items and experience around the player fly to them ({@link #pull}, every tick)
 *   - drops of blocks they mined go straight into the inventory
 *   - a thrown shake pulls everything around the place where it landed ({@link #pullTo})
 *
 * The range is always the same. Mined drops that do not fit are put at the player's feet,
 * so nothing gets lost. Items that another player threw away are left alone, and sneaking
 * switches the magnet off.
 */
public final class Magnet {
    public static final ResourceLocation ID = new ResourceLocation(ultimate_apple_mod.MOD_ID, "magnet");

    private static final double RADIUS       = 6;
    private static final double SPEED        = 0.45;
    private static final double CLIMB_SPEED  = 0.3;
    private static final double CLIMB_HEIGHT = 4;

    /** Blocks that players with a magnet broke in this tick. */
    private static final List<Mined> MINED = new ArrayList<>();

    private static final class Mined {
        final EntityPlayerMP player;
        final World world;
        final BlockPos pos;

        Mined(EntityPlayerMP player, BlockPos pos) {
            this.player = player;
            this.world = player.world;
            this.pos = pos.toImmutable();
        }
    }

    public static boolean isActive(EntityPlayer player) {
        return player.isPotionActive(ModRegistries.MAGNET.get()) && player.isEntityAlive()
            && !player.isSpectator() && !player.isSneaking();
    }

    /** True for a shake that was mixed with a Magnet Apple. */
    public static boolean isIn(@Nullable NBTTagCompound shake) {
        if (shake == null) return false;
        NBTTagList effects = shake.getTagList("effects", 10);
        for (int i = 0; i < effects.tagCount(); i++) {
            if (effects.getCompoundTagAt(i).getString("id").equals(ID.toString())) return true;
        }
        return false;
    }

    // -- Flying towards the player ----------------------------------------------

    public static void pull(EntityPlayerMP player) {
        if (!isActive(player)) return;
        AxisAlignedBB around = player.getEntityBoundingBox().grow(RADIUS);
        Vec3d target = player.getPositionVector().add(0, 0.4, 0);
        for (EntityItem item : player.world.getEntitiesWithinAABB(EntityItem.class, around,
                item -> !item.cannotPickup() && isFree(item, player))) {
            if (hasSpace(player, item)) move(item, target);
        }
        for (EntityXPOrb orb : player.world.getEntitiesWithinAABB(EntityXPOrb.class, around)) {
            if (orb.isEntityAlive()) move(orb, target);
        }
    }

    /** What a thrown magnet shake does while it lies on the ground. */
    public static void pullTo(World world, Vec3d target, @Nullable Entity thrower) {
        for (Entity entity : around(world, target, thrower)) move(entity, target);
    }

    /** Items and experience that a shake at this place attracts. */
    public static List<Entity> around(World world, Vec3d place, @Nullable Entity thrower) {
        AxisAlignedBB box = new AxisAlignedBB(place.x, place.y, place.z, place.x, place.y, place.z).grow(RADIUS);
        return world.getEntitiesWithinAABB(Entity.class, box,
            entity -> entity instanceof EntityItem ? isFree((EntityItem) entity, thrower)
                : entity instanceof EntityXPOrb && entity.isEntityAlive());
    }

    private static void move(Entity entity, Vec3d target) {
        Vec3d way = target.subtract(entity.getPositionVector());
        double distance = way.length();
        if (distance < 0.1) return;
        Vec3d motion = way.scale(Math.min(SPEED, distance) / distance);
        // Over a wall in the way
        boolean climbs = entity.collidedHorizontally && entity.posY < target.y + CLIMB_HEIGHT;
        entity.motionX = motion.x;
        entity.motionY = climbs ? CLIMB_SPEED : motion.y;
        entity.motionZ = motion.z;
        entity.isAirBorne = true;

        // Caught under a ceiling, like in the hole of an explosion: right through the blocks
        boolean ceiling = entity.collidedVertically && !entity.onGround && motion.y > 0;
        boolean stuck = ceiling && entity.getDistanceSq(entity.prevPosX, entity.prevPosY, entity.prevPosZ) < 0.0025;
        if (stuck || entity.noClip) {
            entity.setPosition(entity.posX + motion.x, entity.posY + motion.y, entity.posZ + motion.z);
        }
    }

    /** 1.12.2 only knows the name of the thrower. */
    private static boolean isFree(EntityItem item, @Nullable Entity player) {
        EntityPlayer thrower = item.getThrower() == null ? null : item.world.getPlayerEntityByName(item.getThrower());
        return item.isEntityAlive() && (thrower == null || thrower == player);
    }

    private static boolean hasSpace(EntityPlayerMP player, EntityItem item) {
        return player.inventory.getFirstEmptyStack() >= 0 || player.inventory.storeItemStack(item.getItem()) >= 0;
    }

    // -- Straight into the inventory --------------------------------------------

    /** A player is about to break a block; the drops do not exist yet. */
    public static void breaking(EntityPlayerMP player, BlockPos pos) {
        if (isActive(player)) MINED.add(new Mined(player, pos));
    }

    /** At the end of every server tick: collects the drops of the blocks broken in it. */
    public static void collectMined() {
        if (MINED.isEmpty()) return;
        List<Mined> blocks = new ArrayList<>(MINED);
        MINED.clear();
        for (Mined block : blocks) collect(block);
    }

    private static void collect(Mined block) {
        EntityPlayerMP player = block.player;
        if (player.world != block.world || !isActive(player)) return;
        // The items may already have moved for one tick
        for (EntityItem item : block.world.getEntitiesWithinAABB(EntityItem.class, new AxisAlignedBB(block.pos).grow(1),
                item -> item.ticksExisted <= 1 && isFree(item, player))) {
            // Apple Cores take their blocks first
            ItemStack left = item.getItem().copy();
            AppleCoreItem.collect(player, left);
            if (left.isEmpty()) {
                item.setDead();
                continue;
            }
            item.setItem(left);
            item.setNoPickupDelay();
            item.onCollideWithPlayer(player);
            if (item.isEntityAlive()) { // the inventory is full
                item.setPosition(player.posX, player.posY, player.posZ);
                item.motionX = 0;
                item.motionY = 0;
                item.motionZ = 0;
                item.isAirBorne = true;
            }
        }
    }

    private Magnet() {}
}
