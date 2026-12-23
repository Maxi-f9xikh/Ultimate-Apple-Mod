package de.maxi.ultimate_apple_mod.block;

import de.maxi.ultimate_apple_mod.ModRegistries;
import de.maxi.ultimate_apple_mod.ShakeBook;
import net.minecraft.block.Block;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.MapColor;
import net.minecraft.block.material.Material;
import net.minecraft.block.material.MaterialLogic;
import net.minecraft.block.properties.PropertyBool;
import net.minecraft.block.properties.PropertyInteger;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Items;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.Item;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.BlockRenderLayer;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import javax.annotation.Nullable;
import java.util.Random;

/**
 * What a banana shake leaves on the ground when it is drunk. Whoever walks through gets the
 * effects of the other ingredient for a moment, see {@link PuddleTileEntity}. It cannot be
 * aimed at or picked up, and any block can be placed over it.
 */
public class PuddleBlock extends Block {
    private static final String BANANA = "ultimate_apple_mod:banana";
    /** How far below the player the ground may be, for shakes drunk while jumping. */
    private static final int MAX_DROP = 3;
    /** The place below the player first, then the ones next to it. */
    private static final int[][] PLACES = {{0, 0}, {1, 0}, {-1, 0}, {0, 1}, {0, -1}, {1, 1}, {1, -1}, {-1, 1}, {-1, -1}};
    private static final AxisAlignedBB SHAPE = new AxisAlignedBB(0, 0, 0, 1, 1 / 32.0, 1);

    /** How often it still works; it gets smaller each time. */
    public static final PropertyInteger USES = PropertyInteger.create("uses", 1, 3);
    public static final PropertyBool RAINBOW = PropertyBool.create("rainbow");

    /** Can be replaced, does not burn and breaks when a piston pushes it. */
    private static final class PuddleMaterial extends MaterialLogic {
        PuddleMaterial() {
            super(MapColor.AIR);
            setReplaceable();
            setNoPushMobility();
        }
    }

    private static final Material PUDDLE = new PuddleMaterial();

    public PuddleBlock() {
        super(PUDDLE);
        setRegistryName("puddle");
        setTranslationKey("ultimate_apple_mod.puddle");
        setHardness(0.0f);
        setSoundType(SoundType.SLIME);
        setDefaultState(blockState.getBaseState().withProperty(USES, 3).withProperty(RAINBOW, false));
    }

    @Override
    protected BlockStateContainer createBlockState() {
        return new BlockStateContainer(this, USES, RAINBOW);
    }

    @Override
    public IBlockState getStateFromMeta(int meta) {
        return getDefaultState().withProperty(USES, Math.min(meta & 3, 2) + 1).withProperty(RAINBOW, (meta & 4) != 0);
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        return state.getValue(USES) - 1 | (state.getValue(RAINBOW) ? 4 : 0);
    }

    // -- Spilling ---------------------------------------------------------------

    /** Called when a player drinks a shake; does nothing unless there is a banana in it. */
    public static void spill(EntityPlayerMP player, NBTTagCompound shake) {
        String other = otherIngredient(shake.getString(ShakeBook.INGREDIENTS));
        if (other == null) return;
        World world = player.world;
        BlockPos pos = findPlace(world, player);
        if (pos == null) return;

        world.setBlockState(pos, ModRegistries.PUDDLE.get().getDefaultState()
            .withProperty(RAINBOW, PuddleTileEntity.isRainbow(other)), 3);
        TileEntity tile = world.getTileEntity(pos);
        if (tile instanceof PuddleTileEntity) ((PuddleTileEntity) tile).fill(shake, other, player);
        world.playSound(null, pos, SoundEvents.ENTITY_SMALL_SLIME_SQUISH, SoundCategory.PLAYERS, 0.8f, 1.2f);
    }

    /** What was mixed with the banana, or null if there is none in the pair. */
    @Nullable
    private static String otherIngredient(String pair) {
        String[] ids = pair.split("\\+");
        if (ids.length != 2) return null;
        return ids[0].equals(BANANA) ? ids[1] : ids[1].equals(BANANA) ? ids[0] : null;
    }

    /** The free place on the ground below the player, or right next to it if there is something in the way. */
    @Nullable
    static BlockPos findPlace(World world, EntityPlayerMP player) {
        for (int[] place : PLACES) {
            BlockPos start = new BlockPos(player).add(place[0], 0, place[1]);
            for (int down = 0; down <= MAX_DROP; down++) {
                BlockPos pos = start.down(down);
                if (!world.isAirBlock(pos)) break;
                if (isGround(world, pos.down())) {
                    if (world.isBlockModifiable(player, pos)) return pos;
                    break;
                }
            }
        }
        return null;
    }

    private static boolean isGround(World world, BlockPos pos) {
        return world.getBlockState(pos).isSideSolid(world, pos, EnumFacing.UP);
    }

    // -- Block ------------------------------------------------------------------

    @Override
    public boolean canCollideCheck(IBlockState state, boolean hitIfLiquid) {
        return false;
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
    @SideOnly(Side.CLIENT)
    public BlockRenderLayer getRenderLayer() {
        return BlockRenderLayer.CUTOUT;
    }

    @Override
    public Item getItemDropped(IBlockState state, Random random, int fortune) {
        return Items.AIR;
    }

    @Override
    public void neighborChanged(IBlockState state, World world, BlockPos pos, Block block, BlockPos fromPos) {
        if (!isGround(world, pos.down())) world.setBlockToAir(pos);
    }

    @Override
    public boolean hasTileEntity(IBlockState state) {
        return true;
    }

    @Override
    public TileEntity createTileEntity(World world, IBlockState state) {
        return new PuddleTileEntity();
    }
}
