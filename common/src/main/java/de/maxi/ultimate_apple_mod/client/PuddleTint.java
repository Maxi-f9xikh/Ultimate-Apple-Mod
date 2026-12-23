package de.maxi.ultimate_apple_mod.client;

import de.maxi.ultimate_apple_mod.block.PuddleBlockEntity;
import net.minecraft.client.color.block.BlockTintSource;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;

/** Colour of a puddle, tint index 0 in its block model. */
public final class PuddleTint {

    private PuddleTint() {}

    private static final BlockTintSource LIQUID = new BlockTintSource() {
        @Override
        public int color(BlockState state) {
            return PuddleBlockEntity.tint(null, null, 0);
        }

        @Override
        public int colorInWorld(BlockState state, BlockAndTintGetter level, BlockPos pos) {
            return PuddleBlockEntity.tint(level, pos, 0);
        }
    };

    public static final List<BlockTintSource> SOURCES = List.of(LIQUID);
}
