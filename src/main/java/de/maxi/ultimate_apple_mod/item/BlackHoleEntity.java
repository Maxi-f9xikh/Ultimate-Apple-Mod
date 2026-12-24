package de.maxi.ultimate_apple_mod.item;

import de.maxi.ultimate_apple_mod.config.ModOption;
import de.maxi.ultimate_apple_mod.util.Advancements;
import net.minecraft.block.Block;
import net.minecraft.block.material.EnumPushReaction;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.item.EntityArmorStand;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.item.EntityXPOrb;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.entity.projectile.EntityThrowable;
import net.minecraft.init.Blocks;
import net.minecraft.init.SoundEvents;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.datasync.DataParameter;
import net.minecraft.network.datasync.DataSerializers;
import net.minecraft.network.datasync.EntityDataManager;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;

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
public class BlackHoleEntity extends EntityThrowable {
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

    /** Age of the hole, 0 while the apple still flies. The game of the player counts on by itself. */
    private static final DataParameter<Integer> DATA_AGE =
        EntityDataManager.createKey(BlackHoleEntity.class, DataSerializers.VARINT);
    private static final DataParameter<Boolean> DATA_BLOCKS =
        EntityDataManager.createKey(BlackHoleEntity.class, DataSerializers.BOOLEAN);
    /** Entity id of the only player who is pulled (server without PvP), 0 for all players. */
    private static final DataParameter<Integer> DATA_ONLY_PLAYER =
        EntityDataManager.createKey(BlackHoleEntity.class, DataSerializers.VARINT);

    /** Places around the hole, the nearest first with a ragged edge. */
    private static final List<BlockPos> PLACES = places();

    private int age;
    private int nextPlace;

    // Only used in the game of the player
    private IBlockState[] seen;
    private BlockPos seenAround;
    private final List<FlyingBlock> flying = new ArrayList<>();

    /** A swallowed block on its way into the hole. Only a picture, the block itself is gone. */
    public static final class FlyingBlock {
        public final IBlockState state;
        /** Start, seen from the hole. */
        public final Vec3d start;
        public final int born;

        private FlyingBlock(IBlockState state, Vec3d start, int born) {
            this.state = state;
            this.start = start;
            this.born = born;
        }
    }

    public BlackHoleEntity(World world) {
        super(world);
        ignoreFrustumCheck = true; // the hole is much bigger than the box of the entity
    }

    public BlackHoleEntity(World world, EntityLivingBase thrower) {
        super(world, thrower);
        ignoreFrustumCheck = true;
    }

    @Override
    protected void entityInit() {
        dataManager.register(DATA_AGE, 0);
        dataManager.register(DATA_BLOCKS, false);
        dataManager.register(DATA_ONLY_PLAYER, 0);
    }

    @Override
    public void notifyDataManagerChange(DataParameter<?> key) {
        super.notifyDataManagerChange(key);
        if (DATA_AGE.equals(key) && world.isRemote) {
            int real = dataManager.get(DATA_AGE);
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
        float grown = MathHelper.clamp(age / GROWS, 0, 1);
        float left = MathHelper.clamp((LIFE - age) / (LIFE - COLLAPSES), 0, 1);
        return grown * grown * (3 - 2 * grown) * left * left * (3 - 2 * left);
    }

    @Override
    public void onUpdate() {
        if (!isOpen()) {
            super.onUpdate();
            if (!world.isRemote && !isDead && !isOpen() && (isInWater() || isInLava())) open(getPositionVector(), Vec3d.ZERO);
            return;
        }
        lastTickPosX = prevPosX = posX;
        lastTickPosY = prevPosY = posY;
        lastTickPosZ = prevPosZ = posZ;
        motionX = motionY = motionZ = 0;
        age++;
        if (world.isRemote) {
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
            world.playSound(null, posX, posY, posZ, SoundEvents.BLOCK_PORTAL_AMBIENT, SoundCategory.BLOCKS, 1.0f, 0.5f);
        }
    }

    // -- Opening ------------------------------------------------------------------------

    @Override
    protected void onImpact(RayTraceResult result) {
        Vec3d away = result.typeOfHit == RayTraceResult.Type.BLOCK ? new Vec3d(result.sideHit.getDirectionVec()) : Vec3d.ZERO;
        open(result.hitVec == null ? getPositionVector() : result.hitVec, away);
    }

    private void open(Vec3d impact, Vec3d awayFromWall) {
        if (world.isRemote || isOpen()) return;
        Vec3d start = impact.add(awayFromWall.scale(0.3));
        // Away from the wall, then down to the ground and up again as far as there is room
        Vec3d free = clip(start, awayFromWall.scale(1.2));
        Vec3d ground = clip(free, new Vec3d(0, -HOVER, 0));
        Vec3d place = clip(ground.add(0, 0.05, 0), new Vec3d(0, HOVER, 0));

        age = 1;
        setNoGravity(true);
        motionX = motionY = motionZ = 0;
        setPosition(place.x, place.y, place.z);
        isAirBorne = true;
        sync();
        // The beacon has no sounds in 1.12.2
        world.playSound(null, posX, posY, posZ, SoundEvents.BLOCK_END_PORTAL_FRAME_FILL, SoundCategory.BLOCKS, 3.0f, 0.5f);
        if (getThrower() instanceof EntityPlayerMP) Advancements.grant((EntityPlayerMP) getThrower(), "black_hole_apple");
    }

    /** The end of the way, or a little before the first block on it. */
    private Vec3d clip(Vec3d from, Vec3d way) {
        if (way.lengthSquared() < 0.001) return from;
        RayTraceResult hit = world.rayTraceBlocks(from, from.add(way), false, true, false);
        return hit != null && hit.typeOfHit == RayTraceResult.Type.BLOCK
            ? hit.hitVec.subtract(way.normalize().scale(0.1)) : from.add(way);
    }

    private void sync() {
        dataManager.set(DATA_AGE, age);
        dataManager.set(DATA_BLOCKS, ModOption.BLACK_HOLE_BLOCKS.isOn());
        boolean pvp = world.getMinecraftServer() == null || world.getMinecraftServer().isPVPEnabled();
        Entity thrower = getThrower();
        dataManager.set(DATA_ONLY_PLAYER, pvp ? 0 : thrower == null ? -1 : thrower.getEntityId());
    }

    // -- Pulling ------------------------------------------------------------------------

    private static Vec3d middle(Entity entity) {
        return entity.getPositionVector().add(0, entity.height / 2, 0);
    }

    private AxisAlignedBB around(double radius) {
        return new AxisAlignedBB(posX, posY, posZ, posX, posY, posZ).grow(radius);
    }

    private void pull() {
        double strength = power(age);
        for (Entity entity : world.getEntitiesInAABBexcluding(this, around(RADIUS), BlackHoleEntity::isPulled)) {
            Vec3d way = getPositionVector().subtract(middle(entity));
            if (way.length() > RADIUS) continue;
            Vec3d motion = spiral(way).scale(strength);
            double lift = entity instanceof EntityLivingBase ? 0.08 : 0.04; // against gravity
            // Over a step in the way
            boolean climbs = entity.collidedHorizontally && way.y > -1;
            double up = climbs ? 0.3 : motion.y + lift * strength;
            entity.motionX += (motion.x - entity.motionX) * 0.4;
            entity.motionY += (up - entity.motionY) * 0.4;
            entity.motionZ += (motion.z - entity.motionZ) * 0.4;
            entity.fallDistance = 0;
            entity.isAirBorne = true;
        }
    }

    /** Around the hole and closer with every turn, in the same direction as the disc. */
    private static Vec3d spiral(Vec3d way) {
        double distance = way.length(), flat = Math.sqrt(way.x * way.x + way.z * way.z);
        if (distance < 0.05) return Vec3d.ZERO;
        double in = distance < 1.2 ? 0.25 * distance : 0.16 + 0.32 * (1 - distance / RADIUS);
        double around = flat < 0.05 ? 0 : 0.36 * Math.min(1, flat / 2) * (1 - 0.6 * distance / RADIUS);
        Vec3d inward = way.scale(in / distance);
        return flat < 0.05 ? inward : inward.add(way.z / flat * around, 0, -way.x / flat * around);
    }

    private static boolean isPulled(Entity entity) {
        if (!entity.isEntityAlive() || entity.isRiding() || entity instanceof EntityPlayer) return false;
        return entity instanceof EntityItem || entity instanceof EntityXPOrb
            || entity instanceof EntityLivingBase && !isSpared(entity);
    }

    /** Bosses are too strong, armor stands are decoration. */
    private static boolean isSpared(Entity entity) {
        return !entity.isNonBoss() || entity instanceof EntityArmorStand;
    }

    /** Easy to leave from far away. Up to about 5 blocks one has to run, and closer than 3 nobody gets out on foot. */
    private void pullLocalPlayer() {
        int only = dataManager.get(DATA_ONLY_PLAYER);
        for (EntityPlayer player : world.playerEntities) {
            if (!player.isUser() || player.isSpectator() || player.capabilities.isCreativeMode) continue;
            if (only != 0 && player.getEntityId() != only || player.isRiding() || !player.isEntityAlive()) continue;
            Vec3d way = getPositionVector().subtract(middle(player));
            if (way.length() > RADIUS) continue;
            double near = 1 - way.length() / RADIUS, flat = Math.sqrt(way.x * way.x + way.z * way.z);
            if (flat < 0.05) continue;
            // Blocks per tick; the ground slows the player down much more than the air
            double speed = (0.05 + 0.36 * near * near) * Math.min(1, flat) * power(age) * (player.onGround ? 0.454 : 0.09);
            double around = 0.35 * speed;
            player.motionX += (way.x * speed + way.z * around) / flat;
            player.motionZ += (way.z * speed - way.x * around) / flat;
        }
    }

    // -- Blocks ---------------------------------------------------------------------------

    private static List<BlockPos> places() {
        List<BlockPos> places = new ArrayList<>();
        for (BlockPos pos : BlockPos.getAllInBox(-BLOCK_RADIUS, -BLOCK_RADIUS, -BLOCK_RADIUS, BLOCK_RADIUS, BLOCK_RADIUS, BLOCK_RADIUS)) {
            if (order(pos) <= BLOCK_RADIUS + 0.4) places.add(pos);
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
        BlockPos center = new BlockPos(this);
        for (int i = 0; i < BLOCK_CHECKS_PER_TICK && taken < BLOCKS_PER_TICK; i++) {
            BlockPos pos = center.add(PLACES.get(nextPlace));
            nextPlace = (nextPlace + 1) % PLACES.size();
            if (!isLoose(pos)) continue;
            world.setBlockState(pos, Blocks.AIR.getDefaultState(), 3);
            taken++;
        }
    }

    /** Not too hard, touches air, has no contents, holds no liquid and may be changed by the thrower. */
    private boolean isLoose(BlockPos pos) {
        if (!world.isBlockLoaded(pos) || world.isAirBlock(pos)) return false;
        IBlockState state = world.getBlockState(pos);
        if (state.getBlock().hasTileEntity(state) || state.getMaterial().isLiquid()) return false;
        float hardness = state.getBlockHardness(world, pos);
        if (hardness < 0 || hardness > MAX_HARDNESS) return false;
        if (getThrower() instanceof EntityPlayer && !world.isBlockModifiable((EntityPlayer) getThrower(), pos)) return false;
        for (EnumFacing side : EnumFacing.VALUES) {
            if (world.isAirBlock(pos.offset(side))) return true;
        }
        return false;
    }

    /** Remembers the blocks around the hole; one that disappears is shown flying into it. */
    private void watchBlocks() {
        flying.removeIf(block -> age - block.born >= FLIGHT);
        if (!dataManager.get(DATA_BLOCKS) || age >= COLLAPSES) {
            seen = null;
            return;
        }
        BlockPos center = new BlockPos(this);
        boolean fresh = seen == null || !center.equals(seenAround);
        if (fresh) {
            seen = new IBlockState[PLACES.size()];
            seenAround = center;
        }
        for (int i = 0; i < seen.length; i++) {
            BlockPos pos = center.add(PLACES.get(i));
            IBlockState now = world.getBlockState(pos), before = seen[i];
            seen[i] = now;
            if (fresh || now.getMaterial() != Material.AIR || before.getMaterial() == Material.AIR || before.getMaterial().isLiquid()) continue;
            if (flying.size() < MAX_FLYING) {
                flying.add(new FlyingBlock(before, new Vec3d(pos).add(0.5, 0.5, 0.5).subtract(getPositionVector()), age));
            }
            for (int n = 0; n < 3; n++) {
                world.spawnParticle(EnumParticleTypes.BLOCK_CRACK, pos.getX() + rand.nextDouble(),
                    pos.getY() + 1, pos.getZ() + rand.nextDouble(), 0, 0.1, 0, Block.getStateId(before));
            }
        }
    }

    // -- End --------------------------------------------------------------------------------

    private void collapse() {
        for (EntityLivingBase entity : world.getEntitiesWithinAABB(EntityLivingBase.class, around(CORE + 1),
                e -> e.isEntityAlive() && !isSpared(e))) {
            if (middle(entity).distanceTo(getPositionVector()) > CORE) continue;
            entity.attackEntityFrom(DamageSource.causeIndirectMagicDamage(this, getThrower()),
                entity instanceof EntityPlayer ? PLAYER_DAMAGE : DAMAGE);
        }
        world.playSound(null, posX, posY, posZ, SoundEvents.ENTITY_ENDERMEN_TELEPORT, SoundCategory.BLOCKS, 3.0f, 0.5f);
        world.playSound(null, posX, posY, posZ, SoundEvents.ENTITY_GENERIC_EXPLODE, SoundCategory.BLOCKS, 1.5f, 0.5f);
        ((WorldServer) world).spawnParticle(EnumParticleTypes.PORTAL, posX, posY, posZ, 80, 0.1, 0.1, 0.1, 1.5);
        setDead();
    }

    private void sparkle() {
        if (age >= COLLAPSES) return;
        for (int i = 0; i < 2; i++) {
            world.spawnParticle(EnumParticleTypes.PORTAL, posX, posY - 0.3, posZ,
                (rand.nextDouble() - 0.5) * 11, (rand.nextDouble() - 0.6) * 4, (rand.nextDouble() - 0.5) * 11);
        }
    }

    @Override
    public EnumPushReaction getPushReaction() {
        return EnumPushReaction.IGNORE;
    }

    @Override
    public boolean isInRangeToRenderDist(double distance) {
        return distance < 128 * 128;
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound tag) {
        super.writeEntityToNBT(tag);
        tag.setInteger("uamAge", age);
        tag.setInteger("uamNextPlace", nextPlace);
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound tag) {
        super.readEntityFromNBT(tag);
        age = MathHelper.clamp(tag.getInteger("uamAge"), 0, LIFE);
        nextPlace = Math.floorMod(tag.getInteger("uamNextPlace"), PLACES.size());
        if (isOpen()) sync();
    }
}
