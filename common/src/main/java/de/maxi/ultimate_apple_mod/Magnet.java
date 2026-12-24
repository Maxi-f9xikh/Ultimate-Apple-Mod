package de.maxi.ultimate_apple_mod;

import de.maxi.ultimate_apple_mod.item.AppleCoreItem;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * What the Magnet Apple does:
 *   • items and experience around the player fly to them ({@link #pull}, every tick)
 *   • drops of blocks they mined go straight into the inventory, blocks first into an Apple Core
 *   • a thrown shake pulls everything around the place where it landed ({@link #pullTo})
 *
 * The range is always the same. Mined drops that do not fit are put at the player's feet,
 * so nothing gets lost. Items that another player threw away are left alone, and sneaking
 * switches the magnet off.
 */
public final class Magnet {

    public static final ResourceLocation ID = ResourceLocation.tryParse("ultimate_apple_mod:magnet");

    private static final double RADIUS        = 6;
    private static final double SPEED         = 0.45;
    private static final double CLIMB_SPEED   = 0.3;
    private static final double CLIMB_HEIGHT  = 4;

    public static boolean isActive(Player player) {
        return player.hasEffect(ModRegistries.MAGNET.get()) && player.isAlive()
            && !player.isSpectator() && !player.isShiftKeyDown();
    }

    /** True for a shake that was mixed with a Magnet Apple. */
    public static boolean isIn(@Nullable CompoundTag shake) {
        if (shake == null) return false;
        ListTag effects = shake.getList("effects", 10);
        for (int i = 0; i < effects.size(); i++) {
            if (effects.getCompound(i).getString("id").equals(ID.toString())) return true;
        }
        return false;
    }

    // ── Flying towards the player ──────────────────────────────────────────

    public static void pull(ServerPlayer player) {
        if (!isActive(player)) return;
        AABB around = player.getBoundingBox().inflate(RADIUS);
        Vec3 target = player.position().add(0, 0.4, 0);
        for (ItemEntity item : player.level.getEntitiesOfClass(ItemEntity.class, around,
                item -> !item.hasPickUpDelay() && isFree(item, player))) {
            if (hasSpace(player, item)) move(item, target);
        }
        for (ExperienceOrb orb : player.level.getEntitiesOfClass(ExperienceOrb.class, around, Entity::isAlive)) {
            move(orb, target);
        }
    }

    /** What a thrown magnet shake does while it lies on the ground. */
    public static void pullTo(Level level, Vec3 target, @Nullable Entity thrower) {
        for (Entity entity : around(level, target, thrower)) move(entity, target);
    }

    /** Items and experience that a shake at this place attracts. */
    public static List<Entity> around(Level level, Vec3 place, @Nullable Entity thrower) {
        return level.getEntitiesOfClass(Entity.class, new AABB(place, place).inflate(RADIUS),
            entity -> entity instanceof ItemEntity ? isFree((ItemEntity) entity, thrower)
                : entity instanceof ExperienceOrb && entity.isAlive());
    }

    private static void move(Entity entity, Vec3 target) {
        Vec3 way = target.subtract(entity.position());
        double distance = way.length();
        if (distance < 0.1) return;
        Vec3 motion = way.scale(Math.min(SPEED, distance) / distance);
        // Over a wall in the way
        boolean climbs = entity.horizontalCollision && entity.getY() < target.y + CLIMB_HEIGHT;
        entity.setDeltaMovement(climbs ? new Vec3(motion.x, CLIMB_SPEED, motion.z) : motion);
        entity.hasImpulse = true;

        // Caught under a ceiling, like in the hole of an explosion: right through the blocks
        boolean ceiling = entity.verticalCollision && !entity.isOnGround() && motion.y > 0;
        boolean stuck = ceiling && entity.position().distanceToSqr(entity.xo, entity.yo, entity.zo) < 0.0025;
        if (stuck || entity.noPhysics) entity.setPos(entity.getX() + motion.x, entity.getY() + motion.y, entity.getZ() + motion.z);
    }

    private static boolean isFree(ItemEntity item, @Nullable Entity player) {
        Entity thrower = item.getThrower() != null && item.level instanceof ServerLevel ? ((ServerLevel) item.level).getEntity(item.getThrower()) : null;
        return item.isAlive() && !(thrower instanceof Player && thrower != player);
    }

    private static boolean hasSpace(ServerPlayer player, ItemEntity item) {
        return player.inventory.getFreeSlot() >= 0
            || player.inventory.getSlotWithRemainingSpace(item.getItem()) >= 0;
    }

    // ── Straight into the inventory ────────────────────────────────────────

    /** Called right after a player broke a block. */
    public static void mined(ServerPlayer player, BlockPos pos) {
        if (!isActive(player)) return;
        for (ItemEntity item : player.level.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(1),
                item -> item.tickCount == 0 && isFree(item, player))) {
            ItemStack left = item.getItem().copy();
            AppleCoreItem.collect(player, left);
            if (left.isEmpty()) {
                item.remove();
                continue;
            }
            item.setItem(left);
            item.setNoPickUpDelay();
            item.playerTouch(player);
            if (item.isAlive()) { // the inventory is full
                item.setPos(player.getX(), player.getY(), player.getZ());
                item.setDeltaMovement(Vec3.ZERO);
                item.hasImpulse = true;
            }
        }
    }

    private Magnet() {}
}
