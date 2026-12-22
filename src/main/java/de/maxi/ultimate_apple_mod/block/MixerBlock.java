package de.maxi.ultimate_apple_mod.block;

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
    public static final PropertyBool HAS_JAR   = PropertyBool.create("has_jar");
    public static final PropertyBool HAS_SHAKE = PropertyBool.create("has_shake");
    /** The Mixer is running: its model is empty then, the renderer draws the shaking block. */
    public static final PropertyBool MIXING    = PropertyBool.create("mixing");

    public static final int GUI_ID = 1;

    private static final AxisAlignedBB SHAPE_BASE = new AxisAlignedBB(2 / 16.0, 0, 2 / 16.0, 14 / 16.0, 12 / 16.0, 14 / 16.0);
    private static final AxisAlignedBB SHAPE_WITH_JAR = new AxisAlignedBB(2 / 16.0, 0, 2 / 16.0, 14 / 16.0, 22 / 16.0, 14 / 16.0);

    public MixerBlock() {
        super(Material.IRON);
        setRegistryName("mixer");
        setTranslationKey("ultimate_apple_mod.mixer");
        setCreativeTab(ModTab.TAB);
        setHardness(3.5f);
        setResistance(6.0f);
        setSoundType(SoundType.METAL);
        setHarvestLevel("pickaxe", 0);
        setDefaultState(blockState.getBaseState().withProperty(HAS_JAR, false).withProperty(HAS_SHAKE, false).withProperty(MIXING, false));
    }

    @Override
    protected BlockStateContainer createBlockState() {
        return new BlockStateContainer(this, HAS_JAR, HAS_SHAKE, MIXING);
    }

    @Override
    public IBlockState getStateFromMeta(int meta) {
        return getDefaultState().withProperty(HAS_JAR, (meta & 1) != 0)
            .withProperty(HAS_SHAKE, (meta & 2) != 0).withProperty(MIXING, (meta & 4) != 0);
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        return (state.getValue(HAS_JAR) ? 1 : 0) | (state.getValue(HAS_SHAKE) ? 2 : 0) | (state.getValue(MIXING) ? 4 : 0);
    }

    @Override
    public AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess world, BlockPos pos) {
        return state.getValue(HAS_JAR) || state.getValue(HAS_SHAKE) ? SHAPE_WITH_JAR : SHAPE_BASE;
    }

    @Override public boolean isOpaqueCube(IBlockState state) { return false; }
    @Override public boolean isFullCube(IBlockState state)   { return false; }

    @Override
    public boolean canRenderInLayer(IBlockState state, BlockRenderLayer layer) {
        return layer == BlockRenderLayer.CUTOUT || layer == BlockRenderLayer.TRANSLUCENT;
    }

    @Override
    public EnumBlockRenderType getRenderType(IBlockState state) {
        return EnumBlockRenderType.MODEL;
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
