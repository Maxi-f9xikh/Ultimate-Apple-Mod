package de.maxi.ultimate_apple_mod.fabric.block;

import com.mojang.serialization.MapCodec;
import de.maxi.ultimate_apple_mod.block.BananaPeelBlock;
import de.maxi.ultimate_apple_mod.block.CooledLavaBlock;
import de.maxi.ultimate_apple_mod.block.MixerBlock;
import de.maxi.ultimate_apple_mod.item.AppleProperties;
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
        ResourceLocation mixer = ResourceLocation.fromNamespaceAndPath(ultimate_apple_mod.MOD_ID, "mixer");
        MIXER = Registry.register(BuiltInRegistries.BLOCK, mixer,
            new MixerBlock(mixer) {
                @Override
                public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
                    return new de.maxi.ultimate_apple_mod.fabric.block.MixerBlockEntity(pos, state);
                }

                @Override
                protected MapCodec<? extends BaseEntityBlock> codec() {
                    throw new UnsupportedOperationException("MixerBlock codec not supported");
                }
            });
        MIXER_ITEM = Registry.register(BuiltInRegistries.ITEM, mixer,
            new BlockItem(MIXER, new AppleProperties(mixer).useBlockDescriptionPrefix()));

        ResourceLocation peel = ResourceLocation.fromNamespaceAndPath(ultimate_apple_mod.MOD_ID, "banana_peel");
        BANANA_PEEL = Registry.register(BuiltInRegistries.BLOCK, peel, new BananaPeelBlock(peel));
        BANANA_PEEL_ITEM = Registry.register(BuiltInRegistries.ITEM, peel,
            new BlockItem(BANANA_PEEL, new AppleProperties(peel).useBlockDescriptionPrefix()));

        ResourceLocation puddle = ResourceLocation.fromNamespaceAndPath(ultimate_apple_mod.MOD_ID, "puddle");
        PUDDLE = Registry.register(BuiltInRegistries.BLOCK, puddle, new PuddleBlock(puddle));

        ResourceLocation lava = ResourceLocation.fromNamespaceAndPath(ultimate_apple_mod.MOD_ID, "cooled_lava");
        COOLED_LAVA = Registry.register(BuiltInRegistries.BLOCK, lava, new CooledLavaBlock(lava));
    }
}
