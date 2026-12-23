package de.maxi.ultimate_apple_mod.block;

import de.maxi.ultimate_apple_mod.ModRegistries;
import de.maxi.ultimate_apple_mod.ShakeBook;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import org.jetbrains.annotations.Nullable;

/**
 * What a banana shake leaves on the ground when it is drunk. Whoever walks through gets the
 * effects of the other ingredient for a moment, see {@link PuddleBlockEntity}. It cannot be
 * aimed at or picked up, and any block can be placed over it.
 */
public class PuddleBlock extends Block implements EntityBlock {

    private static final String BANANA = "ultimate_apple_mod:banana";
    /** How far below the player the ground may be, for shakes drunk while jumping. */
    private static final int MAX_DROP = 3;

    /** How often it still works; it gets smaller each time. */
    public static final IntegerProperty USES = IntegerProperty.create("uses", 1, 3);
    public static final BooleanProperty RAINBOW = BooleanProperty.create("rainbow");

    public PuddleBlock(Identifier id) {
        super(BlockBehaviour.Properties.of().setId(ResourceKey.create(Registries.BLOCK, id))
            .replaceable().noCollision().noOcclusion().instabreak().noLootTable()
            .sound(BlockSoundSets.SLIME_BLOCK).pushReaction(PushReaction.POPPED));
        registerDefaultState(stateDefinition.any().setValue(USES, 3).setValue(RAINBOW, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(USES, RAINBOW);
    }

    // ── Spilling ─────────────────────────────────────────────────────────────

    /** Called when a player drinks a shake; does nothing unless there is a banana in it. */
    public static void spill(ServerPlayer player, CompoundTag shake) {
        String other = otherIngredient(shake.getStringOr(ShakeBook.INGREDIENTS, ""));
        if (other == null) return;
        ServerLevel level = player.level();
        BlockPos pos = findPlace(level, player, ModRegistries.PUDDLE.get().defaultBlockState());
        if (pos == null) return;

        level.setBlock(pos, ModRegistries.PUDDLE.get().defaultBlockState()
            .setValue(RAINBOW, PuddleBlockEntity.isRainbow(other)), 3);
        if (level.getBlockEntity(pos) instanceof PuddleBlockEntity puddle) puddle.fill(shake, other, player);
        level.playSound(null, pos, SoundEvents.SLIME_SQUISH_SMALL, SoundSource.PLAYERS, 0.8f, 1.2f);
    }

    /** What was mixed with the banana, or null if there is none in the pair. */
    @Nullable
    private static String otherIngredient(String pair) {
        String[] ids = pair.split("\\+");
        if (ids.length != 2) return null;
        return ids[0].equals(BANANA) ? ids[1] : ids[1].equals(BANANA) ? ids[0] : null;
    }

    /** Where the block fits on the ground below the player, or right next to it if there is something in the way. */
    @Nullable
    static BlockPos findPlace(ServerLevel level, ServerPlayer player, BlockState state) {
        for (BlockPos start : BlockPos.withinBoxByManhattanDistance(player.blockPosition(), 1, 0, 1)) {
            for (int down = 0; down <= MAX_DROP; down++) {
                BlockPos pos = start.below(down);
                if (!level.isEmptyBlock(pos)) break;
                if (state.canSurvive(level, pos)) {
                    if (level.mayInteract(player, pos)) return pos;
                    break;
                }
            }
        }
        return null;
    }

    private static boolean isGround(LevelReader level, BlockPos pos) {
        return level.getBlockState(pos).isFaceSturdy(level, pos, Direction.UP);
    }

    // ── Block ────────────────────────────────────────────────────────────────

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return Shapes.empty();
    }

    @Override
    public boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return isGround(level, pos.below());
    }

    @Override
    public BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos,
                                  Direction direction, BlockPos neighborPos, BlockState neighbor, RandomSource random) {
        return direction == Direction.DOWN && !state.canSurvive(level, pos)
            ? Blocks.AIR.defaultBlockState()
            : super.updateShape(state, level, ticks, pos, direction, neighborPos, neighbor, random);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new PuddleBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null : (world, pos, current, entity) -> {
            if (entity instanceof PuddleBlockEntity puddle) puddle.tick(world, pos, current);
        };
    }
}
