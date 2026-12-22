package de.maxi.ultimate_apple_mod;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * What the Magnet Apple does:
 *   • items and experience around the player fly to them ({@link #pull}, every tick)
 *   • drops of blocks they mined or blew up go straight into the inventory
 *
 * Whatever does not fit is put at the player's feet, so nothing gets lost. Items that
 * another player threw away are left alone, and sneaking switches the magnet off.
 */
public final class Magnet {

    private static final double PULL_RADIUS   = 6;
    private static final double SHAKE_RADIUS  = 8;
    private static final double SPEED         = 0.45;
    private static final double CLIMB_SPEED   = 0.3;
    private static final double CLIMB_HEIGHT  = 4;
    /** TNT lit by redstone belongs to nobody, so the nearest magnet within this distance gets it. */
    private static final double TNT_DISTANCE  = 32;

    public static boolean isActive(Player player) {
        return player.hasEffect(ModRegistries.MAGNET.get()) && player.isAlive()
            && !player.isSpectator() && !player.isShiftKeyDown();
    }

    /** True for a shake that was mixed with a Magnet Apple. */
    public static boolean isIn(@Nullable CompoundTag shake) {
        if (shake == null) return false;
        ListTag effects = shake.getList("effects", Tag.TAG_COMPOUND);
        for (int i = 0; i < effects.size(); i++) {
            if (effects.getCompound(i).getString("id").equals("ultimate_apple_mod:magnet")) return true;
        }
        return false;
    }

    // ── Flying towards the player ──────────────────────────────────────────

    public static void pull(ServerPlayer player) {
        if (!isActive(player)) return;
        AABB around = player.getBoundingBox().inflate(PULL_RADIUS);
        Vec3 target = player.position().add(0, 0.4, 0);
        for (ItemEntity item : player.level().getEntitiesOfClass(ItemEntity.class, around,
                item -> !item.hasPickUpDelay() && isFree(item, player))) {
            if (hasSpace(player, item)) move(item, target);
        }
        for (ExperienceOrb orb : player.level().getEntitiesOfClass(ExperienceOrb.class, around, Entity::isAlive)) {
            move(orb, target);
        }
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
    }

    private static boolean isFree(ItemEntity item, Player player) {
        return item.isAlive() && !(item.getOwner() instanceof Player thrower && thrower != player);
    }

    private static boolean hasSpace(ServerPlayer player, ItemEntity item) {
        return player.getInventory().getFreeSlot() >= 0
            || player.getInventory().getSlotWithRemainingSpace(item.getItem()) >= 0;
    }

    // ── Straight into the inventory ────────────────────────────────────────

    /** Called right after a player broke a block. */
    public static void mined(ServerPlayer player, BlockPos pos) {
        if (isActive(player)) collect(player, new AABB(pos).inflate(1), true);
    }

    /** Called right after a TNT or TNT Apple exploded. */
    public static void exploded(Entity explosive, @Nullable Entity owner, float power) {
        if (!(explosive.level() instanceof ServerLevel level)) return;
        ServerPlayer player = null;
        if (owner instanceof ServerPlayer thrower) {
            if (thrower.level() == level && isActive(thrower)) player = thrower;
        } else if (owner == null) {
            double nearest = TNT_DISTANCE * TNT_DISTANCE;
            for (ServerPlayer other : level.players()) {
                double distance = other.distanceToSqr(explosive);
                if (distance <= nearest && isActive(other)) {
                    nearest = distance;
                    player = other;
                }
            }
        }
        if (player != null) collect(player, blast(explosive, power), true);
    }

    /**
     * Called before and after a thrown magnet shake hits: the thrower gets everything that
     * lies around, and after an explosion all of its drops. Works without the effect.
     */
    public static void shakeLanded(Entity shake, @Nullable Entity owner, float power) {
        if (owner instanceof ServerPlayer thrower && thrower.isAlive() && thrower.level() == shake.level()) {
            collect(thrower, power > 0 ? blast(shake, power) : shake.getBoundingBox().inflate(SHAKE_RADIUS), false);
        }
    }

    private static AABB blast(Entity explosive, float power) {
        return explosive.getBoundingBox().inflate(power * 2 + 2);
    }

    /** @param onlyNew only items that appeared in this moment, not what was lying there before */
    private static void collect(ServerPlayer player, AABB area, boolean onlyNew) {
        List<ItemEntity> items = player.level().getEntitiesOfClass(ItemEntity.class, area,
            item -> isFree(item, player) && (!onlyNew || item.tickCount == 0));
        if (items.isEmpty()) return;
        boolean far = false;
        for (ItemEntity item : items) {
            far |= item.distanceToSqr(player) > 64;
            item.setNoPickUpDelay();
            item.playerTouch(player);
            if (item.isAlive()) { // the inventory is full
                item.setPos(player.getX(), player.getY(), player.getZ());
                item.setDeltaMovement(Vec3.ZERO);
                item.hasImpulse = true;
            }
        }
        // The usual pickup sound comes from where the item was, too far away to hear
        if (far) {
            player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.3f, 1.4f);
        }
    }

    private Magnet() {}
}
