package de.maxi.ultimate_apple_mod.neoforge.block;

import static de.maxi.ultimate_apple_mod.ultimate_apple_mod.MOD_ID;

import de.maxi.ultimate_apple_mod.block.BananaPeelBlock;
import de.maxi.ultimate_apple_mod.block.CooledLavaBlock;
import de.maxi.ultimate_apple_mod.block.MixerBlock;
import de.maxi.ultimate_apple_mod.block.PuddleBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.DeferredHolder;

public class ModBlocks {

    public static final DeferredRegister<Block> BLOCKS =
            DeferredRegister.create(Registries.BLOCK, MOD_ID);

    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(Registries.ITEM, MOD_ID);

    // ── Mixer ──────────────────────────────────────────────────────────────

    public static final DeferredHolder<Block, Block> MIXER =
        BLOCKS.register("mixer", () -> new MixerBlock() {
            @Override
            public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
                return new MixerBlockEntity(pos, state);
            }
        });

    /** Block item that places the mixer — goes in all item registries. */
    public static final DeferredHolder<Item, Item> MIXER_ITEM =
        ITEMS.register("mixer", () -> new BlockItem(MIXER.get(), new Item.Properties()));

    // ── Banana Peel ────────────────────────────────────────────────────────

    public static final DeferredHolder<Block, Block> BANANA_PEEL = BLOCKS.register("banana_peel", BananaPeelBlock::new);

    public static final DeferredHolder<Item, Item> BANANA_PEEL_ITEM =
        ITEMS.register("banana_peel", () -> new BlockItem(BANANA_PEEL.get(), new Item.Properties()));

    // ── Puddle of a banana shake (has no item) ─────────────────────────────

    public static final DeferredHolder<Block, Block> PUDDLE = BLOCKS.register("puddle", PuddleBlock::new);

    // ── Lava under a Magma Apple eater (has no item) ───────────────────────

    public static final DeferredHolder<Block, Block> COOLED_LAVA = BLOCKS.register("cooled_lava", CooledLavaBlock::new);

    // ── Register both DeferredRegisters ───────────────────────────────────

    public static void register(IEventBus eventBus) {
        BLOCKS.register(eventBus);
        ITEMS.register(eventBus);
    }
}
