package de.maxi.ultimate_apple_mod.block;

import de.maxi.ultimate_apple_mod.ModRegistries;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import com.mojang.serialization.MapCodec;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import org.jetbrains.annotations.Nullable;

public abstract class MixerBlock extends BaseEntityBlock {

    public static final BooleanProperty HAS_JAR   = BooleanProperty.create("has_jar");
    public static final BooleanProperty HAS_SHAKE  = BooleanProperty.create("has_shake");
    /** The Mixer is running: the world does not show its model then, MixerRenderer draws the shaking block. */
    public static final BooleanProperty MIXING     = BooleanProperty.create("mixing");
    /** Where the front with the knob looks. */
    public static final DirectionProperty FACING   = BlockStateProperties.HORIZONTAL_FACING;

    // Motor block up to the collar
    private static final VoxelShape SHAPE_BASE = Shapes.or(
        box(1.5, 0, 1.5, 14.5, 5.5, 14.5),
        box(2.5, 5.5, 2.5, 13.5, 8.5, 13.5)
    );

    // With jar or shake: the glass with its lid, and the handle on one side
    private static final VoxelShape SHAPE_JAR = Shapes.or(SHAPE_BASE, box(3.5, 8.5, 3.5, 12.5, 22.5, 12.5));
    private static final VoxelShape HANDLE_WEST  = Shapes.or(SHAPE_JAR, box(0, 9.5, 7, 3.5, 19, 9));
    private static final VoxelShape HANDLE_NORTH = Shapes.or(SHAPE_JAR, box(7, 9.5, 0, 9, 19, 3.5));
    private static final VoxelShape HANDLE_EAST  = Shapes.or(SHAPE_JAR, box(12.5, 9.5, 7, 16, 19, 9));
    private static final VoxelShape HANDLE_SOUTH = Shapes.or(SHAPE_JAR, box(7, 9.5, 12.5, 9, 19, 16));

    public MixerBlock() {
        super(BlockBehaviour.Properties.of()
            .mapColor(MapColor.METAL)
            .strength(3.5f, 6.0f)   // destroyTime=3.5 (like iron block), blastResistance=6
            .sound(SoundType.METAL)
            .noOcclusion()
            .requiresCorrectToolForDrops());
        registerDefaultState(stateDefinition.any()
            .setValue(HAS_JAR,  false)
            .setValue(HAS_SHAKE, false)
            .setValue(MIXING,    false)
            .setValue(FACING,    Direction.NORTH));
    }

    // ── Block state ────────────────────────────────────────────────────────

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(HAS_JAR, HAS_SHAKE, MIXING, FACING);
    }

    /** The front looks at the player who places it. */
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    public BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    public BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        if (!state.getValue(HAS_JAR) && !state.getValue(HAS_SHAKE)) return SHAPE_BASE;
        return switch (state.getValue(FACING)) {
            case EAST  -> HANDLE_NORTH;
            case SOUTH -> HANDLE_EAST;
            case WEST  -> HANDLE_SOUTH;
            default    -> HANDLE_WEST;
        };
    }

    // ── Rendering: the block model, or only MixerRenderer while it runs ──

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return state.getValue(MIXING) ? RenderShape.ENTITYBLOCK_ANIMATED : RenderShape.MODEL;
    }

    // ── Block entity ───────────────────────────────────────────────────────

    @Nullable
    @Override
    public abstract BlockEntity newBlockEntity(BlockPos pos, BlockState state);

    @Nullable
    @Override
    @SuppressWarnings("unchecked")
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(
            Level level, BlockState state, BlockEntityType<T> type) {
        return createTickerHelper(type,
            (BlockEntityType<MixerBlockEntityBase>) ModRegistries.MIXER_BLOCK_ENTITY.get(),
            level.isClientSide ? MixerBlockEntityBase::clientTick : MixerBlockEntityBase::serverTick);
    }

    // ── Interaction: open GUI ──────────────────────────────────────────────

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos,
                                 Player player, InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide) return InteractionResult.SUCCESS;
        BlockEntity be = level.getBlockEntity(pos);
        if (be instanceof MixerBlockEntityBase mixer) {
            player.openMenu(mixer);
        }
        return InteractionResult.CONSUME;
    }

    // ── Codec (required by BaseEntityBlock in MC 1.20.4) ──────────────────

    @Override
    public MapCodec<? extends BaseEntityBlock> codec() {
        throw new UnsupportedOperationException("MixerBlock is not serializable via codec");
    }

    // ── Drop inventory on block break ──────────────────────────────────────

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos,
                         BlockState newState, boolean isMoving) {
        if (!state.is(newState.getBlock())) {
            BlockEntity be = level.getBlockEntity(pos);
            if (be instanceof MixerBlockEntityBase mixer) {
                Containers.dropContents(level, pos, mixer);
            }
        }
        super.onRemove(state, level, pos, newState, isMoving);
    }
}
