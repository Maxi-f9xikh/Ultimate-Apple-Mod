package de.maxi.ultimate_apple_mod.block;

import java.util.List;
import net.minecraft.util.Rotation;
import net.minecraft.util.Mirror;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.Entity;
import net.minecraft.block.properties.PropertyDirection;
import net.minecraft.block.BlockHorizontal;
import de.maxi.ultimate_apple_mod.ModTab;
import de.maxi.ultimate_apple_mod.ultimate_apple_mod;
import net.minecraft.block.Block;
import net.minecraft.block.ITileEntityProvider;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.Material;
import net.minecraft.block.properties.PropertyBool;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.inventory.InventoryHelper;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.BlockRenderLayer;
import net.minecraft.util.EnumBlockRenderType;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.CapabilityItemHandler;

import javax.annotation.Nullable;

public class MixerBlock extends Block implements ITileEntityProvider {
    /** Where the front looks. Looks at the player who placed it. */
    public static final PropertyDirection FACING = BlockHorizontal.FACING;
    public static final PropertyBool HAS_JAR   = PropertyBool.create("has_jar");
    public static final PropertyBool HAS_SHAKE = PropertyBool.create("has_shake");
    /** The Mixer is running: the world does not show its model then, the renderer draws the shaking block. */
    public static final PropertyBool MIXING    = PropertyBool.create("mixing");

    public static final int GUI_ID = 1;

    private static final AxisAlignedBB FOOT = box(1.5, 0, 14.5, 5.5), BODY = box(2.5, 5.5, 13.5, 8.5), JAR = box(3.5, 8.5, 12.5, 22.5);
    private static final AxisAlignedBB SHAPE_BASE = box(1.5, 0, 14.5, 8.5), SHAPE_WITH_JAR = box(1.5, 0, 14.5, 22.5);

    /** What is in the Mixer, as saved in the world. While it runs, the cup is always in it. */
    private static final int EMPTY = 0, CUP = 1, SHAKE = 2, RUNNING = 3;

    private static AxisAlignedBB box(double from, double low, double to, double high) {
        return new AxisAlignedBB(from / 16, low / 16, from / 16, to / 16, high / 16, to / 16);
    }

    public MixerBlock() {
        super(Material.IRON);
        setRegistryName("mixer");
        setTranslationKey("ultimate_apple_mod.mixer");
        setCreativeTab(ModTab.TAB);
        setHardness(3.5f);
        setResistance(6.0f);
        setSoundType(SoundType.METAL);
        setHarvestLevel("pickaxe", 0);
        setDefaultState(blockState.getBaseState().withProperty(FACING, EnumFacing.NORTH).withProperty(HAS_JAR, false).withProperty(HAS_SHAKE, false).withProperty(MIXING, false));
    }

    @Override
    protected BlockStateContainer createBlockState() {
        return new BlockStateContainer(this, FACING, HAS_JAR, HAS_SHAKE, MIXING);
    }

    /**
     * Two bits for what is in the Mixer and two for the direction. 0 is north, the way all Mixers
     * from before 1.2.1 looked. The block entity knows the rest and corrects the state.
     */
    @Override
    public IBlockState getStateFromMeta(int meta) {
        int kind = meta & 3;
        return getDefaultState().withProperty(FACING, EnumFacing.byHorizontalIndex((meta >> 2) + EnumFacing.NORTH.getHorizontalIndex()))
            .withProperty(HAS_JAR, kind == CUP || kind == RUNNING).withProperty(HAS_SHAKE, kind == SHAKE).withProperty(MIXING, kind == RUNNING);
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        int kind = state.getValue(MIXING) ? RUNNING : state.getValue(HAS_SHAKE) ? SHAKE : state.getValue(HAS_JAR) ? CUP : EMPTY;
        return kind | (state.getValue(FACING).getHorizontalIndex() - EnumFacing.NORTH.getHorizontalIndex() & 3) << 2;
    }

    @Override
    public IBlockState getStateForPlacement(World world, BlockPos pos, EnumFacing facing, float hitX, float hitY, float hitZ,
                                            int meta, EntityLivingBase placer, EnumHand hand) {
        return getDefaultState().withProperty(FACING, placer.getHorizontalFacing().getOpposite());
    }

    @Override
    public IBlockState withRotation(IBlockState state, Rotation rotation) {
        return state.withProperty(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    public IBlockState withMirror(IBlockState state, Mirror mirror) {
        return state.withRotation(mirror.toRotation(state.getValue(FACING)));
    }

    @Override
    public void addCollisionBoxToList(IBlockState state, World world, BlockPos pos, AxisAlignedBB area,
                                      List<AxisAlignedBB> boxes, @Nullable Entity entity, boolean actualState) {
        addCollisionBoxToList(pos, area, boxes, FOOT);
        addCollisionBoxToList(pos, area, boxes, BODY);
        if (state.getValue(HAS_JAR) || state.getValue(HAS_SHAKE)) addCollisionBoxToList(pos, area, boxes, JAR);
    }

    @Override
    public AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess world, BlockPos pos) {
        return state.getValue(HAS_JAR) || state.getValue(HAS_SHAKE) ? SHAPE_WITH_JAR : SHAPE_BASE;
    }

    @Override public boolean isOpaqueCube(IBlockState state) { return false; }
    @Override public boolean isFullCube(IBlockState state)   { return false; }

    @Override
    public boolean canRenderInLayer(IBlockState state, BlockRenderLayer layer) {
        return layer == BlockRenderLayer.CUTOUT;
    }

    @Override
    public EnumBlockRenderType getRenderType(IBlockState state) {
        return state.getValue(MIXING) ? EnumBlockRenderType.ENTITYBLOCK_ANIMATED : EnumBlockRenderType.MODEL;
    }

    @Override
    public boolean isSideSolid(IBlockState base, IBlockAccess world, BlockPos pos, EnumFacing side) {
        return side == EnumFacing.DOWN;
    }

    @Nullable
    @Override
    public TileEntity createNewTileEntity(World world, int meta) {
        return new MixerTileEntity();
    }

    @Override
    public boolean onBlockActivated(World world, BlockPos pos, IBlockState state, EntityPlayer player, EnumHand hand,
                                    EnumFacing facing, float hitX, float hitY, float hitZ) {
        if (!world.isRemote) player.openGui(ultimate_apple_mod.instance, GUI_ID, world, pos.getX(), pos.getY(), pos.getZ());
        return true;
    }

    @Override
    public void breakBlock(World world, BlockPos pos, IBlockState state) {
        TileEntity te = world.getTileEntity(pos);
        if (te instanceof MixerTileEntity) {
            IItemHandler items = te.getCapability(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY, null);
            if (items instanceof MixerTileEntity.Handler) {
                MixerTileEntity.Handler handler = (MixerTileEntity.Handler) items;
                for (int slot = 0; slot < handler.getSlots(); slot++) {
                    ItemStack stack = handler.getStackInSlot(slot);
                    if (!stack.isEmpty()) InventoryHelper.spawnItemStack(world, pos.getX(), pos.getY(), pos.getZ(), stack);
                }
            }
        }
        super.breakBlock(world, pos, state);
    }
}
