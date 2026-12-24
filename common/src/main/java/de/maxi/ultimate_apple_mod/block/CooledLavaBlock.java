package de.maxi.ultimate_apple_mod.block;

import de.maxi.ultimate_apple_mod.ModRegistries;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Material;
import net.minecraft.world.level.material.MaterialColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.CollisionContext;
import org.jetbrains.annotations.Nullable;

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
        super(BlockBehaviour.Properties.of(Material.STONE, MaterialColor.NETHER)
            .strength(-1.0f, 3600000.0f).noDrops()
            .lightLevel(state -> 15).emissiveRendering((state, level, pos) -> true)
            .isValidSpawn((state, level, pos, type) -> false));
    }

    /** Called by the effect on every tick. */
    public static void coolBelow(LivingEntity entity) {
        if (!(entity.level instanceof ServerLevel) || !entity.isAlive() || entity.isSpectator()) return;
        ServerLevel level = (ServerLevel) entity.level;
        if (entity.isInLava() || !walks(entity)) return;

        BlockState cooled = ModRegistries.COOLED_LAVA.get().defaultBlockState();
        BlockPos feet = entity.blockPosition();
        int reach = (int) Math.ceil(RADIUS);
        boolean any = false;
        // Two layers: a step down from the shore must not end in the lava
        for (BlockPos pos : BlockPos.betweenClosed(feet.offset(-reach, -2, -reach), feet.offset(reach, -1, reach))) {
            double x = pos.getX() + 0.5 - entity.getX(), z = pos.getZ() + 0.5 - entity.getZ();
            if (x * x + z * z > RADIUS * RADIUS || !isLavaSource(level.getBlockState(pos))) continue;
            if (!level.getBlockState(pos.above()).isAir() || !level.isUnobstructed(cooled, pos, CollisionContext.empty())) continue;
            level.setBlockAndUpdate(pos, cooled);
            level.getBlockTicks().scheduleTick(pos.immutable(), cooled.getBlock(), 40 + level.random.nextInt(40));
            any = true;
        }
        if (any && level.random.nextInt(3) == 0) {
            level.playSound(null, feet, SoundEvents.LAVA_POP, SoundSource.PLAYERS, 0.5f, 0.8f + level.random.nextFloat() * 0.3f);
        }
    }

    /** On foot and not falling from high up. */
    private static boolean walks(LivingEntity entity) {
        return !entity.isPassenger() && !entity.isFallFlying() && entity.fallDistance <= MAX_FALL
            && !(entity instanceof Player && ((Player) entity).abilities.flying);
    }

    /** Whether lava itself is solid ground for this entity. Asked on both sides. */
    public static boolean carries(@Nullable Entity entity) {
        return entity instanceof LivingEntity && entity.isAlive() && !entity.isSpectator()
            && ((LivingEntity) entity).hasEffect(ModRegistries.MAGMA_WALKER.get()) && walks((LivingEntity) entity);
    }

    public static boolean isLavaSource(BlockState state) {
        return state.is(Blocks.LAVA) && state.getFluidState().isSource();
    }

    @Override
    public void tick(BlockState state, ServerLevel level, BlockPos pos, java.util.Random random) {
        boolean needed = !level.getEntitiesOfClass(LivingEntity.class, new AABB(pos).inflate(KEEP_RADIUS),
            entity -> entity.isAlive() && entity.hasEffect(ModRegistries.MAGMA_WALKER.get())).isEmpty();
        if (needed) level.getBlockTicks().scheduleTick(pos, this, 20 + random.nextInt(10));
        else level.setBlockAndUpdate(pos, Blocks.LAVA.defaultBlockState());
    }

    @Override
    public PushReaction getPistonPushReaction(BlockState state) {
        return PushReaction.BLOCK;
    }

    @Override
    public String getDescriptionId() {
        return Blocks.MAGMA_BLOCK.getDescriptionId();
    }
}
