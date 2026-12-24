package de.maxi.ultimate_apple_mod.block;

import de.maxi.ultimate_apple_mod.ModRegistries;
import net.minecraft.block.Block;
import net.minecraft.block.BlockLiquid;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.EnumPushReaction;
import net.minecraft.block.material.MapColor;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import javax.annotation.Nullable;
import java.util.List;
import java.util.Random;

/**
 * What lava becomes under the feet of somebody with the Magma Apple's effect. It looks like a
 * magma block, but burns nobody, and turns back into lava when no one with the effect is near.
 *
 * It only ever replaces lava sources, so it needs no memory of what was there. The waiting time
 * is a block tick, which is saved with the chunk: leaving or a crash leaves no holes in a lake.
 * It cannot be mined, blown up or pushed for the same reason.
 */
public class CooledLavaBlock extends Block {
    private static final double RADIUS = 2.5;
    /** How far away somebody with the effect keeps it from melting. */
    private static final double KEEP_RADIUS = 4;
    /** Higher falls end in the lava. A jump from a block up is 2.25. */
    private static final float MAX_FALL = 2.5f;

    public CooledLavaBlock() {
        super(Material.ROCK, MapColor.NETHERRACK);
        setRegistryName("cooled_lava");
        setTranslationKey("magma");
        setBlockUnbreakable();
        setResistance(6000000.0f);
        setSoundType(SoundType.STONE);
        setLightLevel(1.0f);
    }

    /** Called by the effect on every tick. */
    public static void coolBelow(EntityLivingBase entity) {
        World world = entity.world;
        if (world.isRemote || !entity.isEntityAlive() || isSpectator(entity)) return;
        if (entity.isInLava() || !walks(entity)) return;

        IBlockState cooled = ModRegistries.COOLED_LAVA.get().getDefaultState();
        BlockPos feet = new BlockPos(entity);
        int reach = MathHelper.ceil(RADIUS);
        boolean any = false;
        // Two layers: a step down from the shore must not end in the lava
        for (BlockPos pos : BlockPos.getAllInBox(feet.add(-reach, -2, -reach), feet.add(reach, -1, reach))) {
            double x = pos.getX() + 0.5 - entity.posX, z = pos.getZ() + 0.5 - entity.posZ;
            if (x * x + z * z > RADIUS * RADIUS || !world.isBlockLoaded(pos) || !isLavaSource(world.getBlockState(pos))) continue;
            if (!world.isAirBlock(pos.up()) || !world.checkNoEntityCollision(new AxisAlignedBB(pos))) continue;
            world.setBlockState(pos, cooled);
            world.scheduleUpdate(pos, cooled.getBlock(), 40 + world.rand.nextInt(40));
            any = true;
        }
        if (any && world.rand.nextInt(3) == 0) {
            world.playSound(null, feet, SoundEvents.BLOCK_LAVA_POP, SoundCategory.PLAYERS, 0.5f, 0.8f + world.rand.nextFloat() * 0.3f);
        }
    }

    private static boolean isSpectator(Entity entity) {
        return entity instanceof EntityPlayer && ((EntityPlayer) entity).isSpectator();
    }

    /** On foot and not falling from high up. */
    private static boolean walks(EntityLivingBase entity) {
        return !entity.isRiding() && !entity.isElytraFlying() && entity.fallDistance <= MAX_FALL
            && !(entity instanceof EntityPlayer && ((EntityPlayer) entity).capabilities.isFlying);
    }

    private static boolean hasEffect(EntityLivingBase entity) {
        return entity.isEntityAlive() && entity.isPotionActive(ModRegistries.MAGMA_WALKER.get());
    }

    /** Whether lava itself is solid ground for this entity. Asked on both sides. */
    public static boolean carries(@Nullable Entity entity) {
        if (!(entity instanceof EntityLivingBase)) return false;
        EntityLivingBase living = (EntityLivingBase) entity;
        return hasEffect(living) && !isSpectator(living) && walks(living);
    }

    /**
     * Lava carries whoever may walk on it, also before the server has cooled it. A player moves on their
     * own screen, so without this they would sink into the lava ahead whenever the server stutters.
     */
    public static void addFloor(World world, @Nullable Entity entity, AxisAlignedBB area, List<AxisAlignedBB> boxes) {
        if (!carries(entity)) return;
        double feet = entity.getEntityBoundingBox().minY;
        for (BlockPos pos : BlockPos.getAllInBox(MathHelper.floor(area.minX), MathHelper.floor(area.minY), MathHelper.floor(area.minZ),
                MathHelper.floor(area.maxX), MathHelper.floor(area.maxY), MathHelper.floor(area.maxZ))) {
            if (feet < pos.getY() + 1 - 1.0E-5 || !world.isBlockLoaded(pos) || !isLavaSource(world.getBlockState(pos))) continue;
            if (world.getBlockState(pos.up()).getMaterial().isLiquid()) continue;
            AxisAlignedBB box = new AxisAlignedBB(pos);
            if (box.intersects(area)) boxes.add(box);
        }
    }

    public static boolean isLavaSource(IBlockState state) {
        return (state.getBlock() == Blocks.LAVA || state.getBlock() == Blocks.FLOWING_LAVA) && state.getValue(BlockLiquid.LEVEL) == 0;
    }

    @Override
    public void updateTick(World world, BlockPos pos, IBlockState state, Random random) {
        if (world.isRemote) return;
        boolean needed = !world.getEntitiesWithinAABB(EntityLivingBase.class, new AxisAlignedBB(pos).grow(KEEP_RADIUS),
            CooledLavaBlock::hasEffect).isEmpty();
        if (needed) world.scheduleUpdate(pos, this, 20 + random.nextInt(10));
        else world.setBlockState(pos, Blocks.LAVA.getDefaultState());
    }

    // -- Neither loot nor building material -------------------------------------------

    @Override public int quantityDropped(Random random) { return 0; }
    @Override public Item getItemDropped(IBlockState state, Random random, int fortune) { return Items.AIR; }
    @Override protected boolean canSilkHarvest() { return false; }
    @Override public EnumPushReaction getPushReaction(IBlockState state) { return EnumPushReaction.BLOCK; }
    @Override public boolean canEntitySpawn(IBlockState state, Entity entity) { return false; }

    @Override
    public boolean canEntityDestroy(IBlockState state, IBlockAccess world, BlockPos pos, Entity entity) {
        return false;
    }

    @Override
    public ItemStack getItem(World world, BlockPos pos, IBlockState state) {
        return new ItemStack(Blocks.MAGMA);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public int getPackedLightmapCoords(IBlockState state, IBlockAccess source, BlockPos pos) {
        return 15728880;
    }
}
