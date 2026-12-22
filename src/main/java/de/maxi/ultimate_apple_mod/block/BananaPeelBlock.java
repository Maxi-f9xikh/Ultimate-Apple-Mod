package de.maxi.ultimate_apple_mod.block;

import de.maxi.ultimate_apple_mod.config.ModOption;
import de.maxi.ultimate_apple_mod.util.Advancements;
import net.minecraft.block.Block;
import net.minecraft.block.BlockHorizontal;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.MobEffects;
import net.minecraft.init.SoundEvents;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;

import javax.annotation.Nullable;

/** Lies flat on the ground. Whoever walks over it slips once, then the peel is gone. */
public class BananaPeelBlock extends Block {
    public static final net.minecraft.block.properties.PropertyDirection FACING = BlockHorizontal.FACING;

    private static final AxisAlignedBB SHAPE = new AxisAlignedBB(2 / 16.0, 0, 2 / 16.0, 14 / 16.0, 2 / 16.0, 14 / 16.0);
    /** Slower movement (blocks per tick) does not slip. */
    private static final double MIN_SPEED = 0.03;
    private static final double SLIDE = 0.9;
    private static final double HOP = 0.32;
    /** Mobs lie dazed for a moment after the fall. */
    private static final int DAZED_TICKS = 40;

    public BananaPeelBlock() {
        super(Material.CIRCUITS);
        setRegistryName("banana_peel");
        setTranslationKey("ultimate_apple_mod.banana_peel");
        setHardness(0.0f);
        setSoundType(SoundType.SLIME);
        setDefaultState(blockState.getBaseState().withProperty(FACING, EnumFacing.NORTH));
    }

    @Override
    protected BlockStateContainer createBlockState() {
        return new BlockStateContainer(this, FACING);
    }

    @Override
    public IBlockState getStateFromMeta(int meta) {
        return getDefaultState().withProperty(FACING, EnumFacing.byHorizontalIndex(meta & 3));
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        return state.getValue(FACING).getHorizontalIndex();
    }

    @Override
    public IBlockState getStateForPlacement(World world, BlockPos pos, EnumFacing facing, float hitX, float hitY, float hitZ,
                                            int meta, EntityLivingBase placer, net.minecraft.util.EnumHand hand) {
        return getDefaultState().withProperty(FACING, placer.getHorizontalFacing());
    }

    @Override
    public AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess world, BlockPos pos) {
        return SHAPE;
    }

    @Nullable
    @Override
    public AxisAlignedBB getCollisionBoundingBox(IBlockState state, IBlockAccess world, BlockPos pos) {
        return NULL_AABB;
    }

    @Override public boolean isOpaqueCube(IBlockState state) { return false; }
    @Override public boolean isFullCube(IBlockState state)   { return false; }

    @Override
    public boolean canPlaceBlockAt(World world, BlockPos pos) {
        return super.canPlaceBlockAt(world, pos) && world.getBlockState(pos.down()).isSideSolid(world, pos.down(), EnumFacing.UP);
    }

    @Override
    public void neighborChanged(IBlockState state, World world, BlockPos pos, Block block, BlockPos fromPos) {
        if (!world.getBlockState(pos.down()).isSideSolid(world, pos.down(), EnumFacing.UP)) {
            world.setBlockToAir(pos);
        }
    }

    @Override
    public void onEntityCollision(World world, BlockPos pos, IBlockState state, Entity entity) {
        if (world.isRemote || !ModOption.BANANA_PEEL.isOn()) return;
        if (!(entity instanceof EntityLivingBase)) return;
        EntityLivingBase victim = (EntityLivingBase) entity;
        if (victim instanceof EntityPlayer && ((EntityPlayer) victim).isSpectator() || victim.isRiding()) return;
        if (victim.isSneaking() || victim instanceof EntityPlayer && ((EntityPlayer) victim).capabilities.isFlying) return;
        if (!victim.getEntityBoundingBox().intersects(SHAPE.offset(pos))) return;

        double x = victim.posX - victim.prevPosX;
        double z = victim.posZ - victim.prevPosZ;
        double speed = Math.sqrt(x * x + z * z);
        if (speed < MIN_SPEED) return;

        world.destroyBlock(pos, false);
        world.playSound(null, pos, SoundEvents.ENTITY_SLIME_JUMP, SoundCategory.BLOCKS, 1.0f, 1.5f);
        victim.motionX = x / speed * SLIDE;
        victim.motionY = HOP;
        victim.motionZ = z / speed * SLIDE;
        victim.velocityChanged = true;
        if (victim instanceof EntityPlayerMP) {
            ((EntityPlayerMP) victim).connection.sendPacket(new net.minecraft.network.play.server.SPacketEntityVelocity(victim));
            Advancements.grant((EntityPlayerMP) victim, "slip_yourself");
        } else {
            victim.addPotionEffect(new PotionEffect(MobEffects.SLOWNESS, DAZED_TICKS, 6, false, false));
            EntityPlayer near = world.getClosestPlayerToEntity(victim, 16);
            if (near instanceof EntityPlayerMP) Advancements.grant((EntityPlayerMP) near, "slip_mob");
        }
    }
}
