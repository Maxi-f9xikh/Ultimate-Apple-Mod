package de.maxi.ultimate_apple_mod.forge.block;
import java.util.function.Supplier;

import static de.maxi.ultimate_apple_mod.ultimate_apple_mod.MOD_ID;

import com.mojang.serialization.MapCodec;
import de.maxi.ultimate_apple_mod.block.BananaPeelBlock;
import de.maxi.ultimate_apple_mod.block.CooledLavaBlock;
import de.maxi.ultimate_apple_mod.block.MixerBlock;
import de.maxi.ultimate_apple_mod.item.AppleProperties;
import de.maxi.ultimate_apple_mod.block.PuddleBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

public class ModBlocks {

    public static final DeferredRegister<Block> BLOCKS =
            DeferredRegister.create(Registries.BLOCK, MOD_ID);

    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(Registries.ITEM, MOD_ID);

    // ── Mixer ──────────────────────────────────────────────────────────────

    public static final Supplier<Block> MIXER =
        BLOCKS.register("mixer", id -> new MixerBlock(id) {
            @Override
            public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
                return new MixerBlockEntity(pos, state);
            }

            @Override
            protected MapCodec<? extends BaseEntityBlock> codec() {
                // Codec not needed for this modded block; serialization uses the registry key.
                throw new UnsupportedOperationException("MixerBlock codec not supported");
            }
        });

    /** Block item that places the mixer — goes in all item registries. */
    public static final Supplier<Item> MIXER_ITEM =
        ITEMS.register("mixer", id -> new BlockItem(MIXER.get(), new AppleProperties(id).useBlockDescriptionPrefix()));

    // ── Banana Peel ────────────────────────────────────────────────────────

    public static final Supplier<Block> BANANA_PEEL = BLOCKS.register("banana_peel", BananaPeelBlock::new);

    public static final Supplier<Item> BANANA_PEEL_ITEM =
        ITEMS.register("banana_peel", id -> new BlockItem(BANANA_PEEL.get(), new AppleProperties(id).useBlockDescriptionPrefix()));

    // ── Puddle of a banana shake (has no item) ─────────────────────────────

    public static final Supplier<Block> PUDDLE = BLOCKS.register("puddle", PuddleBlock::new);

    // ── Lava under a Magma Apple eater (has no item) ───────────────────────

    public static final Supplier<Block> COOLED_LAVA = BLOCKS.register("cooled_lava", CooledLavaBlock::new);

    // ── Register both DeferredRegisters ───────────────────────────────────

    public static void register(IEventBus eventBus) {
        BLOCKS.register(eventBus);
        ITEMS.register(eventBus);
    }
}
