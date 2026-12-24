package de.maxi.ultimate_apple_mod.forge.block;

import static de.maxi.ultimate_apple_mod.ultimate_apple_mod.MOD_ID;

import de.maxi.ultimate_apple_mod.ModTab;
import de.maxi.ultimate_apple_mod.block.BananaPeelBlock;
import de.maxi.ultimate_apple_mod.block.CooledLavaBlock;
import de.maxi.ultimate_apple_mod.block.MixerBlock;
import de.maxi.ultimate_apple_mod.block.PuddleBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModBlocks {

    public static final DeferredRegister<Block> BLOCKS =
            DeferredRegister.create(ForgeRegistries.BLOCKS, MOD_ID);

    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, MOD_ID);

    // ── Mixer ──────────────────────────────────────────────────────────────

    public static final RegistryObject<Block> MIXER =
        BLOCKS.register("mixer", () -> new MixerBlock() {
            @Override
            public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
                return new MixerBlockEntity(pos, state);
            }
        });

    /** Block item that places the mixer — goes in all item registries. */
    public static final RegistryObject<Item> MIXER_ITEM =
        ITEMS.register("mixer", () -> new BlockItem(MIXER.get(), new Item.Properties().tab(ModTab.TAB)));

    // ── Banana Peel ────────────────────────────────────────────────────────

    public static final RegistryObject<Block> BANANA_PEEL = BLOCKS.register("banana_peel", BananaPeelBlock::new);

    public static final RegistryObject<Item> BANANA_PEEL_ITEM =
        ITEMS.register("banana_peel", () -> new BlockItem(BANANA_PEEL.get(), new Item.Properties().tab(ModTab.TAB)));

    // ── Puddle of a banana shake (has no item) ─────────────────────────────

    public static final RegistryObject<Block> PUDDLE = BLOCKS.register("puddle", PuddleBlock::new);

    // ── Lava under a Magma Apple eater (has no item) ───────────────────────

    public static final RegistryObject<Block> COOLED_LAVA = BLOCKS.register("cooled_lava", CooledLavaBlock::new);

    // ── Register both DeferredRegisters ───────────────────────────────────

    public static void register(IEventBus eventBus) {
        BLOCKS.register(eventBus);
        ITEMS.register(eventBus);
    }
}
