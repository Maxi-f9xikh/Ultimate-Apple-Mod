package de.maxi.ultimate_apple_mod.item;

import net.minecraft.network.chat.TranslatableComponent;
import de.maxi.ultimate_apple_mod.DragonChargesCache;
import de.maxi.ultimate_apple_mod.Amber;
import de.maxi.ultimate_apple_mod.Magnet;
import de.maxi.ultimate_apple_mod.ModRegistries;
import de.maxi.ultimate_apple_mod.util.Give;
import de.maxi.ultimate_apple_mod.RewindPositionCache;
import de.maxi.ultimate_apple_mod.config.ModOption;
import de.maxi.ultimate_apple_mod.item.OrchardCallerItem;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.Registry;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * A throwable shake produced by mixing any apple with the Apple Bomb.
 *
 * The shake's NBT (effects, dragonCharges, special flags) is stored in the
 * carried ItemStack via ThrowableItemProjectile's built-in item persistence.
 *
 * On direct entity hit → effects applied to that entity only.
 * On block hit       → effects applied to all living entities within 4 blocks.
 *
 * Special flags behave as follows when applied to a target:
 *  - voidLaunch   : launches the hit entity upward (any LivingEntity)
 *  - orchardSpawn : plants up to 6 trees at the impact location (ServerLevel)
 *  - rewindEffect : teleports the hit player back 10 s in position history
 *  - enderTeleport: teleports the hit player in their current look direction
 *  - witherCurse  : applies Wither II to the hit entity
 *  - lifesteal    : grants Lifesteal to the THROWER (the entity that owns this)
 *  - dragonCharges: gives charges to the THROWER
 *  - appleCore    : gives an empty Apple Core to the THROWER
 *
 * A shake with a Magnet Apple stays where it landed for a moment and pulls the items around
 * it there. The Magnet effect itself is only for those who drink such a shake.
 */
public class ShakeBombEntity extends ThrowableItemProjectile {

    private static final int MAGNET_TICKS = 60;
    private static final int MAX_DROP = 16;

    /** Above 0: it has landed and pulls items. On the client such a shake only has no gravity. */
    private int magnetTicks = 0;

    /** In 1.16 kennt der Client nur die Spawn-Pakete der Vanilla-Arten; Architectury baut das passende Paket fuer Fabric und Forge. */
    @Override
    public net.minecraft.network.protocol.Packet<?> getAddEntityPacket() {
        return me.shedaniel.architectury.networking.NetworkManager.createAddEntityPacket(this);
    }

    public ShakeBombEntity(EntityType<? extends ShakeBombEntity> type, Level level) {
        super(type, level);
    }

    /** Called from ShakeItem.use() when throwing a bomb shake. */
    public ShakeBombEntity(LivingEntity thrower, Level level, ItemStack shakeStack) {
        super(ModRegistries.SHAKE_BOMB_ENTITY.get(), thrower, level);
        setItem(shakeStack);
    }

    @Override
    protected Item getDefaultItem() {
        return ModRegistries.SHAKE_ITEM.get();
    }

    // ── Magnet on the ground ─────────────────────────────────────────────────

    @Override
    public void tick() {
        if (!isNoGravity()) {
            super.tick();
        } else if (!level.isClientSide()) {
            Magnet.pullTo(level, position(), getOwner());
            if (--magnetTicks <= 0) remove();
        }
    }

    /** Puts the shake on the ground below the impact, which may be a crater by now. */
    private void becomeMagnet(Vec3 impact) {
        Vec3 start = impact.add(0, 0.1, 0);
        BlockHitResult ground = level.clip(new ClipContext(start, start.subtract(0, MAX_DROP, 0),
            ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
        Vec3 place = ground.getType() == HitResult.Type.BLOCK ? ground.getLocation() : start;
        setNoGravity(true);
        setDeltaMovement(Vec3.ZERO);
        setPos(place.x, place.y + 0.1, place.z);
        hasImpulse = true;
        magnetTicks = MAGNET_TICKS;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("MagnetTicks", magnetTicks);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        magnetTicks = tag.getInt("MagnetTicks");
    }

    // ── Impact handlers ──────────────────────────────────────────────────────

    @Override
    protected void onHitEntity(EntityHitResult result) {
        super.onHitEntity(result);
        if (level.isClientSide()) return;
        Entity hit = result.getEntity();
        if (hit instanceof LivingEntity) {
            LivingEntity living = (LivingEntity) hit;
            applyToTarget(living, getShakeTag());
        }
        applyOnImpact(getShakeTag(), result.getLocation());
        explode(result.getLocation());
    }

    @Override
    protected void onHitBlock(BlockHitResult result) {
        super.onHitBlock(result);
        if (level.isClientSide()) return;
        // AOE splash — apply to every living entity within 4 blocks
        CompoundTag tag = getShakeTag();
        double cx = getX(), cy = getY(), cz = getZ();
        level.getEntitiesOfClass(LivingEntity.class, new AABB(cx, cy, cz, cx, cy, cz).inflate(4.0))
            .forEach(e -> applyToTarget(e, tag));
        applyOnImpact(tag, result.getLocation());
        explode(result.getLocation());
    }

    // ── Effect application ───────────────────────────────────────────────────

    /**
     * Applies all effects stored in the shake tag to the given target.
     * Special-flag effects (voidLaunch, rewindEffect, …) are handled here too.
     */
    private void applyToTarget(LivingEntity target, @Nullable CompoundTag tag) {
        if (tag == null) return;

        // ── clearsEffects ────────────────────────────────────────────────────
        // Cleanse first; the shake's OWN stored effects (e.g. Honey's Slowness)
        // are still applied below — same behaviour as drinking via ShakeItem.
        // Special flags were already zeroed by the Mixer when clearsEffects is set.
        if (tag.getBoolean("clearsEffects")) {
            target.removeAllEffects();
        }

        // ── Regular mob effects ──────────────────────────────────────────────
        ListTag effectsList = tag.getList("effects", 10);
        for (int i = 0; i < effectsList.size(); i++) {
            CompoundTag et = effectsList.getCompound(i);
            ResourceLocation id = ResourceLocation.tryParse(et.getString("id"));
            if (id == null || id.equals(Magnet.ID)) continue;
            if (id.equals(Amber.ID) && !(target instanceof ServerPlayer)) continue; // useless for mobs
            MobEffect effect = Registry.MOB_EFFECT.get(id);
            if (effect != null) {
                target.addEffect(new MobEffectInstance(
                    effect, et.getInt("duration"), et.getInt("amplifier")));
            }
        }

        // ── Wither curse ─────────────────────────────────────────────────────
        if (tag.getBoolean("witherCurse")) {
            target.addEffect(new MobEffectInstance(MobEffects.WITHER, 20 * 30, 1));
        }

        // ── Void launch — launch the hit entity upward ───────────────────────
        if (tag.getBoolean("voidLaunch")) {
            Vec3 motion = target.getDeltaMovement();
            boolean falling = VoidAppleItem.isFalling(target);
            if (falling) {
                target.setDeltaMovement(motion.x * 0.2, 6.5, motion.z * 0.2);
            } else {
                target.setDeltaMovement(motion.x, 2.5, motion.z);
            }
            target.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 20 * 15, 0));
            if (target instanceof ServerPlayer) {
                ServerPlayer sp = (ServerPlayer) target;
                sp.connection.send(new ClientboundSetEntityMotionPacket(
                    sp.getId(), target.getDeltaMovement()));
            }
        }

        // ── Player-only effects ──────────────────────────────────────────────
        if (target instanceof ServerPlayer) {
            ServerPlayer player = (ServerPlayer) target;

            // Rewind: teleport back 10 seconds
            if (tag.getBoolean("rewindEffect")) {
                Vec3 oldPos = RewindPositionCache.getPositionTenSecondsAgo(player);
                if (oldPos != null) {
                    player.teleportTo(oldPos.x, oldPos.y, oldPos.z);
                    // Forget the fall that happened before the rewind
                    player.fallDistance = 0;
                    player.setDeltaMovement(player.getDeltaMovement().x, 0,
                        player.getDeltaMovement().z);
                    player.displayClientMessage(
                        new net.minecraft.network.chat.TranslatableComponent(
                            "message.ultimate_apple_mod.rewind"), true);
                }
            }

            // Ender teleport: teleport in look direction (range from NBT, default 256)
            if (tag.getBoolean("enderTeleport")) {
                int range = tag.contains("enderTeleportRange") ? tag.getInt("enderTeleportRange") : 256;
                performEnderTeleport(player, range);
            }
        }
    }

    /**
     * Effects that happen once per throw, no matter how many entities were hit:
     * the orchard at the impact location and the rewards for the thrower.
     */
    private void applyOnImpact(@Nullable CompoundTag tag, Vec3 impact) {
        if (tag == null || !(level instanceof ServerLevel)) return;
        ServerLevel serverLevel = (ServerLevel) level;

        // ── Orchard spawn — plant trees at impact location ───────────────────
        if (tag.getBoolean("orchardSpawn")) {
            OrchardCallerItem.plantTrees(serverLevel,
                new BlockPos(impact.x, impact.y, impact.z), serverLevel.getRandom(), 6);
        }

        // ── Thrower-only rewards ─────────────────────────────────────────────
        Entity owner = getOwner();
        if (owner instanceof ServerPlayer) {
            ServerPlayer thrower = (ServerPlayer) owner;
            int dragonCharges = tag.getInt("dragonCharges");
            if (dragonCharges > 0) {
                DragonChargesCache.addCharges(thrower.getUUID(), dragonCharges);
            }
            if (tag.getBoolean("appleCore")) Give.orDrop(thrower, AppleCoreItem.empty());
            if (tag.getBoolean("lifesteal")) {
                thrower.addEffect(new MobEffectInstance(
                    ModRegistries.LIFESTEAL.get(), 20 * 60, 0));
            }
        }
    }

    // ── Ender teleport helper ────────────────────────────────────────────────
    // Mirrors EnderPearlAppleItem — teleports the player up to {@code range} blocks
    // in their current look direction to the nearest safe standing spot.

    /** Convenience overload with default range of 256 blocks. */
    public static void performEnderTeleport(ServerPlayer player) {
        performEnderTeleport(player, 256);
    }

    public static void performEnderTeleport(ServerPlayer player, int range) {
        Level level = player.level;
        Vec3 start = player.getEyePosition(1.0F);
        Vec3 look  = player.getLookAngle();
        Vec3 end   = start.add(look.scale(range));

        BlockHitResult hit = level.clip(new ClipContext(
            start, end,
            ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));

        if (hit.getType() == HitResult.Type.BLOCK) {
            BlockPos hitPos   = hit.getBlockPos();
            BlockPos teleportPos = findSafe(level, hitPos.relative(hit.getDirection()), hit.getDirection());
            if (teleportPos != null) {
                player.teleportTo(
                    teleportPos.getX() + 0.5,
                    teleportPos.getY(),
                    teleportPos.getZ() + 0.5);
                player.fallDistance = 0;
                player.hurt(DamageSource.FALL, 5.0f);
                level.playSound(null, player.blockPosition(),
                    SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 1.0f, 1.0f);
            }
        }
    }

    private static @Nullable BlockPos findSafe(Level level, BlockPos start,
                                                net.minecraft.core.Direction dir) {
        if (isSafe(level, start)) return start;
        for (int y = -3; y <= 3; y++)
            for (int x = -1; x <= 1; x++)
                for (int z = -1; z <= 1; z++) {
                    BlockPos p = start.offset(x, y, z);
                    if (isSafe(level, p)) return p;
                }
        return null;
    }

    private static boolean isSafe(Level level, BlockPos pos) {
        return level.isEmptyBlock(pos)
            && level.isEmptyBlock(pos.above())
            && !level.isEmptyBlock(pos.below());
    }

    // ── Impact VFX / Detonation ──────────────────────────────────────────────

    private void explode(Vec3 impact) {
        if (!(level instanceof ServerLevel)) return;
        ServerLevel sl = (ServerLevel) level;

        CompoundTag tag = getShakeTag();
        boolean isTntExplosion = tag != null && tag.getBoolean("isTntExplosion");
        boolean isMagnet = Magnet.isIn(tag);

        if (isTntExplosion) {
            // Real TNT explosion — power from NBT (4.8 standard, 8.0 with Longevity).
            // Effects from the other ingredient were already applied in applyToTarget().
            float power = (tag != null && tag.contains("tntExplosionPower"))
                ? tag.getFloat("tntExplosionPower") : 4.8f;
            // What lies there already is attracted as well, so the explosion must not destroy it
            List<Entity> attracted = isMagnet ? Magnet.around(level, impact, getOwner()) : new ArrayList<>();
            attracted.removeIf(Entity::isInvulnerable);
            attracted.forEach(entity -> entity.setInvulnerable(true));
            level.explode(this, getX(), getY(), getZ(), power, ModOption.tntInteraction());
            attracted.forEach(entity -> entity.setInvulnerable(false));
        } else {
            // Normal shake bomb splash VFX
            sl.sendParticles(ParticleTypes.SPLASH,
                getX(), getY(), getZ(), 40, 0.5, 0.5, 0.5, 0.15);
            sl.sendParticles(ParticleTypes.HAPPY_VILLAGER,
                getX(), getY(), getZ(), 12, 0.4, 0.4, 0.4, 0.08);
            level.playSound(null, getX(), getY(), getZ(),
                SoundEvents.SPLASH_POTION_BREAK, SoundSource.PLAYERS, 1.0f, 1.0f);
        }
        if (isMagnet) becomeMagnet(impact);
        else remove();
    }

    // ── NBT helpers ──────────────────────────────────────────────────────────

    @Nullable
    private CompoundTag getShakeTag() {
        ItemStack stack = getItem();
        return stack.hasTag() ? stack.getTag() : null;
    }
}
