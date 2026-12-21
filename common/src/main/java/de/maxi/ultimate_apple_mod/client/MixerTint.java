package de.maxi.ultimate_apple_mod.client;

import de.maxi.ultimate_apple_mod.block.MixerBlockEntityBase;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.color.block.BlockTintSource;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;

/**
 * Colours of the liquid in the Mixer's jar. Tint index 1 is the upper layer, 2 the lower one
 * (index 0 stays untinted), the same indexes as in the block model.
 */
@Environment(EnvType.CLIENT)
public final class MixerTint {

    private MixerTint() {}

    private record Source(int index) implements BlockTintSource {
        @Override
        public int color(BlockState state) {
            return MixerBlockEntityBase.liquidTint(null, null, index);
        }

        @Override
        public int colorInWorld(BlockState state, BlockAndTintGetter level, BlockPos pos) {
            return MixerBlockEntityBase.liquidTint(level, pos, index);
        }
    }

    public static final List<BlockTintSource> SOURCES = List.of(new Source(0), new Source(1), new Source(2));
}
