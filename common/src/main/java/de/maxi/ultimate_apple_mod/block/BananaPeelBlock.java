package de.maxi.ultimate_apple_mod.block;

import de.maxi.ultimate_apple_mod.ModRegistries;
import de.maxi.ultimate_apple_mod.config.ModOption;
import de.maxi.ultimate_apple_mod.item.TntAppleItem;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.material.Material;
import net.minecraft.world.level.material.MaterialColor;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Lies flat on the ground. Whoever walks over it slips once, then the peel is gone. */
public class BananaPeelBlock extends Block {

    /** What a foot has to touch to slip. */
    private static final VoxelShape SHAPE = box(2, 0, 2, 14, 2, 14);
    private static final VoxelShape OUTLINE = box(2, 0, 2, 14, 7, 14);

    /** Slower movement (blocks per tick) does not slip. */
    private static final double MIN_SPEED = 0.03;
    private static final double SLIDE = 0.9;
    private static final double HOP = 0.32;
    /** Mobs lie dazed for a moment after the fall. */
    private static final int DAZED_TICKS = 40;

    /** Just dropped by someone eating a banana: nobody slips until they have stepped off it. */
    public static final BooleanProperty FRESH = BooleanProperty.create("fresh");
    private static final int FRESH_TICKS = 30;

    public BananaPeelBlock() {
        // This material also breaks when a piston pushes it
        super(BlockBehaviour.Properties.of(Material.DECORATION, MaterialColor.COLOR_YELLOW)
            .noCollission().instabreak().sound(SoundType.SLIME_BLOCK));
        registerDefaultState(stateDefinition.any().setValue(HorizontalDirectionalBlock.FACING, Direction.NORTH).setValue(FRESH, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(HorizontalDirectionalBlock.FACING, FRESH);
    }

    /** Puts a peel on the ground below the player; false if there is no room for it. */
    public static boolean drop(ServerPlayer player) {
        if (!player.mayBuild()) return false;
        ServerLevel level = player.getLevel();
        BlockState state = Block.byItem(ModRegistries.BANANA_PEEL_ITEM.get()).defaultBlockState()
            .setValue(HorizontalDirectionalBlock.FACING, player.getDirection()).setValue(FRESH, true);
        BlockPos pos = PuddleBlock.findPlace(level, player, state);
        if (pos == null) return false;

        level.setBlock(pos, state, 3);
        level.getBlockTicks().scheduleTick(pos, state.getBlock(), FRESH_TICKS);
        level.playSound(null, pos, SoundEvents.SLIME_SQUISH_SMALL, SoundSource.PLAYERS, 0.6f, 1.4f);
        return true;
    }

    @Override
    public void tick(BlockState state, ServerLevel level, BlockPos pos, java.util.Random random) {
        if (!state.getValue(FRESH)) return;
        if (level.getEntitiesOfClass(Player.class, SHAPE.bounds().move(pos)).isEmpty()) {
            level.setBlock(pos, state.setValue(FRESH, false), 3);
        } else {
            level.getBlockTicks().scheduleTick(pos, this, FRESH_TICKS / 3);
        }
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, context.getHorizontalDirection());
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return OUTLINE;
    }

    @Override
    public boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return canSupportCenter(level, pos.below(), Direction.UP);
    }

    @Override
    public BlockState updateShape(BlockState state, Direction direction, BlockState neighbor,
                                  LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        return direction == Direction.DOWN && !state.canSurvive(level, pos)
            ? Blocks.AIR.defaultBlockState()
            : super.updateShape(state, direction, neighbor, level, pos, neighborPos);
    }

    @Override
    public void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
        if (level.isClientSide() || state.getValue(FRESH) || !ModOption.BANANA_PEEL.isOn()) return;
        if (!(entity instanceof LivingEntity)) return;
        LivingEntity victim = (LivingEntity) entity;
        if (victim.isSpectator() || victim.isPassenger()) return;
        if (victim.isSteppingCarefully() || victim instanceof Player && ((Player) victim).abilities.flying) return;
        // The game also calls this when only the empty part of the block is touched
        if (!victim.getBoundingBox().intersects(SHAPE.bounds().move(pos))) return;

        // Movement since the last tick: the stored speed of a player is always 0 on the server
        double x = victim.getX() - victim.xo;
        double z = victim.getZ() - victim.zo;
        double speed = Math.sqrt(x * x + z * z);
        if (speed < MIN_SPEED) return;

        level.destroyBlock(pos, false);
        level.playSound(null, pos, SoundEvents.SLIME_JUMP, SoundSource.BLOCKS, 1.0f, 1.5f);
        victim.setDeltaMovement(x / speed * SLIDE, HOP, z / speed * SLIDE);
        victim.hurtMarked = true; // also sends the new speed to a player
        if (victim instanceof ServerPlayer) {
            ServerPlayer player = (ServerPlayer) victim;
            TntAppleItem.grantAdvancement(player, "slip_yourself");
        } else {
            victim.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, DAZED_TICKS, 6, false, false));
            if (level.getNearestPlayer(victim, 16) instanceof ServerPlayer) {
                ServerPlayer player = (ServerPlayer) level.getNearestPlayer(victim, 16);
                TntAppleItem.grantAdvancement(player, "slip_mob");
            }
        }
    }
}
