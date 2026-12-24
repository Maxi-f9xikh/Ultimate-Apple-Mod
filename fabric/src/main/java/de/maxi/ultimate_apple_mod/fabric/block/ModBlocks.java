package de.maxi.ultimate_apple_mod.fabric.block;

import com.mojang.serialization.MapCodec;
import de.maxi.ultimate_apple_mod.block.BananaPeelBlock;
import de.maxi.ultimate_apple_mod.block.CooledLavaBlock;
import de.maxi.ultimate_apple_mod.block.MixerBlock;
import de.maxi.ultimate_apple_mod.block.PuddleBlock;
import de.maxi.ultimate_apple_mod.ultimate_apple_mod;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public class ModBlocks {

    public static Block MIXER;
    public static Item  MIXER_ITEM;
    public static Block BANANA_PEEL;
    public static Item  BANANA_PEEL_ITEM;
    public static Block PUDDLE;
    public static Block COOLED_LAVA;

    public static void register() {
        MIXER = Registry.register(BuiltInRegistries.BLOCK,
            ResourceLocation.fromNamespaceAndPath(ultimate_apple_mod.MOD_ID, "mixer"),
            new MixerBlock() {
                @Override
                public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
                    return new de.maxi.ultimate_apple_mod.fabric.block.MixerBlockEntity(pos, state);
                }

                @Override
                protected MapCodec<? extends BaseEntityBlock> codec() {
                    throw new UnsupportedOperationException("MixerBlock codec not supported");
                }
            });
        MIXER_ITEM = Registry.register(BuiltInRegistries.ITEM,
            ResourceLocation.fromNamespaceAndPath(ultimate_apple_mod.MOD_ID, "mixer"),
            new BlockItem(MIXER, new Item.Properties()));

        BANANA_PEEL = Registry.register(BuiltInRegistries.BLOCK, ResourceLocation.fromNamespaceAndPath(ultimate_apple_mod.MOD_ID, "banana_peel"), new BananaPeelBlock());
        BANANA_PEEL_ITEM = Registry.register(BuiltInRegistries.ITEM, ResourceLocation.fromNamespaceAndPath(ultimate_apple_mod.MOD_ID, "banana_peel"),
            new BlockItem(BANANA_PEEL, new Item.Properties()));

        PUDDLE = Registry.register(BuiltInRegistries.BLOCK, ResourceLocation.fromNamespaceAndPath(ultimate_apple_mod.MOD_ID, "puddle"), new PuddleBlock());
        COOLED_LAVA = Registry.register(BuiltInRegistries.BLOCK, ResourceLocation.fromNamespaceAndPath(ultimate_apple_mod.MOD_ID, "cooled_lava"), new CooledLavaBlock());
    }
}
