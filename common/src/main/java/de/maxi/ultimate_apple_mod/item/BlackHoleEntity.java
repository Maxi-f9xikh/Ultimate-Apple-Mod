package de.maxi.ultimate_apple_mod.item;

import de.maxi.ultimate_apple_mod.ModRegistries;
import de.maxi.ultimate_apple_mod.config.ModOption;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.tags.Tag;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * The thrown Black Hole Apple, and after the impact the black hole itself.
 *
 * It hovers above the ground for {@value #LIFE} ticks: it grows, pulls creatures, items and
 * experience to itself in a spiral, swallows loose blocks if the setting allows it, and
 * hurts everything in its core when it collapses. Swallowed items stay there.
 *
 * Players are moved by their own game, because their game decides where they are. They are
 * pulled along the ground only, so that nobody hangs in the air and gets kicked for flying.
 */
public class BlackHoleEntity extends ThrowableItemProjectile {

    /** How long the hole lives, how long it grows and when it begins to collapse, in ticks. */
    public static final int LIFE = 160, GROWS = 20, COLLAPSES = 146;

    public static final double RADIUS = 16;
    private static final double CORE = 3.5;
    private static final double HOVER = 2.8;
    private static final float DAMAGE = 40, PLAYER_DAMAGE = 10;

    private static final int BLOCK_RADIUS = 7;
    private static final int BLOCKS_PER_TICK = 5, BLOCK_CHECKS_PER_TICK = 320;
    private static final float MAX_HARDNESS = 3;

    /** Flying time of a swallowed block, in ticks. */
    public static final int FLIGHT = 24;
    private static final int MAX_FLYING = 140;

    /** One name for Fabric, one for Forge. */
    private static final ResourceLocation BOSSES = new ResourceLocation("c", "bosses"), FORGE_BOSSES = new ResourceLocation("forge", "bosses");

    /** Age of the hole, 0 while the apple still flies. The game of the player counts on by itself. */
    private static final EntityDataAccessor<Integer> DATA_AGE =
        SynchedEntityData.defineId(BlackHoleEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> DATA_BLOCKS =
        SynchedEntityData.defineId(BlackHoleEntity.class, EntityDataSerializers.BOOLEAN);
    /** Entity id of the only player who is pulled (server without PvP), 0 for all players. */
    private static final EntityDataAccessor<Integer> DATA_ONLY_PLAYER =
        SynchedEntityData.defineId(BlackHoleEntity.class, EntityDataSerializers.INT);

    /** Places around the hole, the nearest first with a ragged edge. */
    private static final List<BlockPos> PLACES = places();

    private int age;
    private int nextPlace;

    // Only used in the game of the player
    private BlockState[] seen;
    private BlockPos seenAround;
    private final List<FlyingBlock> flying = new ArrayList<>();

    /** A swallowed block on its way into the hole. Only a picture, the block itself is gone. */
    public static final class FlyingBlock {
        public final BlockState state;
        /** Start, seen from the hole. */
        public final Vec3 start;
        public final int born;

        private FlyingBlock(BlockState state, Vec3 start, int born) {
            this.state = state;
            this.start = start;
            this.born = born;
        }
    }

    public BlackHoleEntity(EntityType<? extends BlackHoleEntity> type, Level level) {
        super(type, level);
    }

    public BlackHoleEntity(LivingEntity thrower, Level level) {
        super(ModRegistries.BLACK_HOLE_ENTITY.get(), thrower, level);
    }

    /** The client of 1.16 only knows vanilla's own spawn packets, Architectury builds the right one for Fabric and Forge. */
    @Override
    public net.minecraft.network.protocol.Packet<?> getAddEntityPacket() {
        return me.shedaniel.architectury.networking.NetworkManager.createAddEntityPacket(this);
    }

    @Override
    protected Item getDefaultItem() {
        return ModRegistries.BLACK_HOLE_APPLE.get();
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(DATA_AGE, 0);
        entityData.define(DATA_BLOCKS, false);
        entityData.define(DATA_ONLY_PLAYER, 0);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (DATA_AGE.equals(key) && this.level.isClientSide()) {
            int real = entityData.get(DATA_AGE);
            if (Math.abs(real - age) > 3 || age == 0) age = real; // no jumps because of a slow connection
        }
    }

    public boolean isOpen() {
        return age > 0;
    }

    public int getAge() {
        return age;
    }

    public List<FlyingBlock> getFlyingBlocks() {
        return flying;
    }

    /** Size and strength of the hole at this age, 0 to 1. */
    public static float power(float age) {
        float grown = Mth.clamp(age / GROWS, 0, 1);
        float left = Mth.clamp((LIFE - age) / (LIFE - COLLAPSES), 0, 1);
        return grown * grown * (3 - 2 * grown) * left * left * (3 - 2 * left);
    }

    @Override
    public void tick() {
        if (!isOpen()) {
            super.tick();
            if (!this.level.isClientSide() && !isOpen() && (isInWater() || isInLava())) open(position(), Vec3.ZERO);
            return;
        }
        setDeltaMovement(Vec3.ZERO);
        age++;
        if (this.level.isClientSide()) {
            pullLocalPlayer();
            watchBlocks();
            sparkle();
            return;
        }
        if (age % 20 == 0) sync();
        if (age >= LIFE) {
            collapse();
            return;
        }
        pull();
        if (ModOption.BLACK_HOLE_BLOCKS.isOn() && age > GROWS && age < COLLAPSES) swallowBlocks();
        if (age % 30 == 1) {
            this.level.playSound(null, getX(), getY(), getZ(), SoundEvents.BEACON_AMBIENT, SoundSource.BLOCKS, 2.0f, 0.5f);
        }
    }

    // ── Opening ──────────────────────────────────────────────────────────────

    @Override
    protected void onHitEntity(EntityHitResult result) {
        super.onHitEntity(result);
        open(result.getLocation(), Vec3.ZERO);
    }

    @Override
    protected void onHitBlock(BlockHitResult result) {
        super.onHitBlock(result);
        open(result.getLocation(), Vec3.atLowerCornerOf(result.getDirection().getNormal()));
    }

    private void open(Vec3 impact, Vec3 awayFromWall) {
        if (this.level.isClientSide() || isOpen()) return;
        Vec3 start = impact.add(awayFromWall.scale(0.3));
        // Away from the wall, then down to the ground and up again as far as there is room
        Vec3 free = clip(start, awayFromWall.scale(1.2));
        Vec3 ground = clip(free, new Vec3(0, -HOVER, 0));
        Vec3 place = clip(ground.add(0, 0.05, 0), new Vec3(0, HOVER, 0));

        age = 1;
        setNoGravity(true);
        setDeltaMovement(Vec3.ZERO);
        setPos(place.x, place.y, place.z);
        hasImpulse = true;
        sync();
        this.level.playSound(null, getX(), getY(), getZ(), SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 3.0f, 0.5f);
        if (getOwner() instanceof ServerPlayer) TntAppleItem.grantAdvancement((ServerPlayer) getOwner(), "black_hole_apple");
    }

    /** The end of the way, or a little before the first block on it. */
    private Vec3 clip(Vec3 from, Vec3 way) {
        if (way.lengthSqr() < 0.001) return from;
        BlockHitResult hit = this.level.clip(new ClipContext(from, from.add(way), ClipContext.Block.COLLIDER,
            ClipContext.Fluid.NONE, this));
        return hit.getType() == HitResult.Type.BLOCK ? hit.getLocation().subtract(way.normalize().scale(0.1)) : from.add(way);
    }

    private void sync() {
        entityData.set(DATA_AGE, age);
        entityData.set(DATA_BLOCKS, ModOption.BLACK_HOLE_BLOCKS.isOn());
        boolean pvp = this.level.getServer() == null || this.level.getServer().isPvpAllowed();
        Entity thrower = getOwner();
        entityData.set(DATA_ONLY_PLAYER, pvp ? 0 : thrower == null ? -1 : thrower.getId());
    }

    // ── Pulling ──────────────────────────────────────────────────────────────

    private void pull() {
        double strength = power(age);
        for (Entity entity : this.level.getEntities(this, new AABB(position(), position()).inflate(RADIUS), BlackHoleEntity::isPulled)) {
            Vec3 way = position().subtract(entity.position().add(0, entity.getBbHeight() / 2, 0));
            if (way.length() > RADIUS) continue;
            Vec3 motion = spiral(way).scale(strength);
            double lift = entity instanceof LivingEntity ? 0.08 : 0.04; // against gravity
            // Over a step in the way
            boolean climbs = entity.horizontalCollision && way.y > -1;
            motion = new Vec3(motion.x, climbs ? 0.3 : motion.y + lift * strength, motion.z);
            Vec3 before = entity.getDeltaMovement();
            entity.setDeltaMovement(before.add(motion.subtract(before).scale(0.4)));
            entity.fallDistance = 0;
            entity.hasImpulse = true;
        }
    }

    /** Around the hole and closer with every turn, in the same direction as the disc. */
    private static Vec3 spiral(Vec3 way) {
        double distance = way.length(), flat = Math.sqrt(way.x * way.x + way.z * way.z);
        if (distance < 0.05) return Vec3.ZERO;
        double in = distance < 1.2 ? 0.25 * distance : 0.16 + 0.32 * (1 - distance / RADIUS);
        double around = flat < 0.05 ? 0 : 0.36 * Math.min(1, flat / 2) * (1 - 0.6 * distance / RADIUS);
        Vec3 inward = way.scale(in / distance);
        return flat < 0.05 ? inward : inward.add(way.z / flat * around, 0, -way.x / flat * around);
    }

    private static boolean isPulled(Entity entity) {
        if (!entity.isAlive() || entity.isPassenger() || entity instanceof Player) return false;
        return entity instanceof ItemEntity || entity instanceof ExperienceOrb
            || entity instanceof LivingEntity && !isSpared((LivingEntity) entity);
    }

    /** Bosses are too strong, armor stands are decoration. */
    private static boolean isSpared(LivingEntity entity) {
        return entity instanceof WitherBoss || entity instanceof EnderDragon || entity instanceof ArmorStand
            || isIn(entity, BOSSES) || isIn(entity, FORGE_BOSSES);
    }

    private static boolean isIn(Entity entity, ResourceLocation name) {
        Tag<EntityType<?>> tag = EntityTypeTags.getAllTags().getTag(name);
        return tag != null && tag.contains(entity.getType());
    }

    /** Easy to leave from far away. Up to about 5 blocks one has to run, and closer than 3 nobody gets out on foot. */
    private void pullLocalPlayer() {
        int only = entityData.get(DATA_ONLY_PLAYER);
        for (Player player : this.level.players()) {
            if (!player.isLocalPlayer() || player.isSpectator() || player.abilities.instabuild) continue;
            if (only != 0 && player.getId() != only || player.isPassenger() || !player.isAlive()) continue;
            Vec3 way = position().subtract(player.position().add(0, player.getBbHeight() / 2, 0));
            if (way.length() > RADIUS) continue;
            double near = 1 - way.length() / RADIUS, flat = Math.sqrt(way.x * way.x + way.z * way.z);
            if (flat < 0.05) continue;
            // Blocks per tick; the ground slows the player down much more than the air
            double speed = (0.05 + 0.36 * near * near) * Math.min(1, flat) * power(age) * (player.isOnGround() ? 0.454 : 0.09);
            double around = 0.35 * speed;
            player.setDeltaMovement(player.getDeltaMovement().add((way.x * speed + way.z * around) / flat, 0,
                (way.z * speed - way.x * around) / flat));
        }
    }

    // ── Blocks ───────────────────────────────────────────────────────────────

    private static List<BlockPos> places() {
        List<BlockPos> places = new ArrayList<>();
        for (BlockPos pos : BlockPos.betweenClosed(-BLOCK_RADIUS, -BLOCK_RADIUS, -BLOCK_RADIUS, BLOCK_RADIUS, BLOCK_RADIUS, BLOCK_RADIUS)) {
            if (order(pos) <= BLOCK_RADIUS + 0.4) places.add(pos.immutable());
        }
        places.sort(Comparator.comparingDouble(BlackHoleEntity::order));
        return places;
    }

    private static double order(BlockPos pos) {
        int noise = (pos.getX() * 73 + pos.getY() * 151 + pos.getZ() * 199) & 15;
        return Math.sqrt(pos.getX() * pos.getX() + pos.getY() * pos.getY() + pos.getZ() * pos.getZ()) + noise / 16.0;
    }

    private void swallowBlocks() {
        int taken = 0;
        BlockPos center = blockPosition();
        for (int i = 0; i < BLOCK_CHECKS_PER_TICK && taken < BLOCKS_PER_TICK; i++) {
            BlockPos pos = center.offset(PLACES.get(nextPlace));
            nextPlace = (nextPlace + 1) % PLACES.size();
            if (!isLoose(pos)) continue;
            this.level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
            taken++;
        }
    }

    /** Not too hard, touches air, has no contents, holds no liquid and may be changed by the thrower. */
    private boolean isLoose(BlockPos pos) {
        if (!this.level.isLoaded(pos)) return false;
        BlockState state = this.level.getBlockState(pos);
        if (state.isAir() || this.level.getBlockEntity(pos) != null || state.getBlock().isEntityBlock() || !state.getFluidState().isEmpty()) return false;
        float hardness = state.getDestroySpeed(this.level, pos);
        if (hardness < 0 || hardness > MAX_HARDNESS) return false;
        if (getOwner() instanceof Player && !this.level.mayInteract((Player) getOwner(), pos)) return false;
        for (Direction side : Direction.values()) {
            if (this.level.getBlockState(pos.relative(side)).isAir()) return true;
        }
        return false;
    }

    /** Remembers the blocks around the hole; one that disappears is shown flying into it. */
    private void watchBlocks() {
        flying.removeIf(block -> age - block.born >= FLIGHT);
        if (!entityData.get(DATA_BLOCKS) || age >= COLLAPSES) {
            seen = null;
            return;
        }
        BlockPos center = blockPosition();
        boolean fresh = seen == null || !center.equals(seenAround);
        if (fresh) {
            seen = new BlockState[PLACES.size()];
            seenAround = center;
        }
        for (int i = 0; i < seen.length; i++) {
            BlockPos pos = center.offset(PLACES.get(i));
            BlockState now = this.level.getBlockState(pos), before = seen[i];
            seen[i] = now;
            if (fresh || !now.isAir() || before.isAir() || !before.getFluidState().isEmpty()) continue;
            if (flying.size() < MAX_FLYING) flying.add(new FlyingBlock(before, Vec3.atCenterOf(pos).subtract(position()), age));
            for (int n = 0; n < 3; n++) {
                this.level.addParticle(new BlockParticleOption(ParticleTypes.BLOCK, before), pos.getX() + random.nextDouble(),
                    pos.getY() + 1, pos.getZ() + random.nextDouble(), 0, 0.1, 0);
            }
        }
    }

    // ── End ──────────────────────────────────────────────────────────────────

    private void collapse() {
        ServerLevel world = (ServerLevel) this.level;
        for (LivingEntity entity : world.getEntitiesOfClass(LivingEntity.class, new AABB(position(), position()).inflate(CORE + 1),
                e -> e.isAlive() && !isSpared(e))) {
            Vec3 middle = entity.position().add(0, entity.getBbHeight() / 2, 0);
            if (middle.distanceTo(position()) > CORE) continue;
            entity.hurt(DamageSource.indirectMagic(this, getOwner()), entity instanceof Player ? PLAYER_DAMAGE : DAMAGE);
        }
        world.playSound(null, getX(), getY(), getZ(), SoundEvents.BEACON_DEACTIVATE, SoundSource.BLOCKS, 3.0f, 0.5f);
        world.playSound(null, getX(), getY(), getZ(), SoundEvents.GENERIC_EXPLODE, SoundSource.BLOCKS, 1.5f, 0.5f);
        world.sendParticles(ParticleTypes.REVERSE_PORTAL, getX(), getY(), getZ(), 80, 0.1, 0.1, 0.1, 0.25);
        remove();
    }

    private void sparkle() {
        if (age >= COLLAPSES) return;
        for (int i = 0; i < 2; i++) {
            this.level.addParticle(ParticleTypes.PORTAL, getX(), getY() - 0.3, getZ(),
                (random.nextDouble() - 0.5) * 11, (random.nextDouble() - 0.6) * 4, (random.nextDouble() - 0.5) * 11);
        }
    }

    @Override
    public PushReaction getPistonPushReaction() {
        return PushReaction.IGNORE;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("uamAge", age);
        tag.putInt("uamNextPlace", nextPlace);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        age = Mth.clamp(tag.getInt("uamAge"), 0, LIFE);
        nextPlace = Math.floorMod(tag.getInt("uamNextPlace"), PLACES.size());
        if (isOpen()) sync();
    }
}
