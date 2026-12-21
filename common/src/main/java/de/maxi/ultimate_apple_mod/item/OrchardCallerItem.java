package de.maxi.ultimate_apple_mod.item;

import net.minecraft.network.chat.TranslatableComponent;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.data.worldgen.Features;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import java.util.Random;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;

import org.jetbrains.annotations.Nullable;
import java.util.List;

public class OrchardCallerItem extends Item {

    public OrchardCallerItem(Properties properties) {
        super(properties);
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity livingEntity) {
        if (!(level instanceof ServerLevel) || !(livingEntity instanceof Player)) {
            return super.finishUsingItem(stack, level, livingEntity);
        }
        ServerLevel serverLevel = (ServerLevel) level;
        Player player = (Player) livingEntity;

        BlockPos playerPos = player.blockPosition();

        boolean hasSolidGround = false;
        outer:
        for (int dx = -5; dx <= 5; dx++) {
            for (int dz = -5; dz <= 5; dz++) {
                if (serverLevel.getBlockState(playerPos.offset(dx, -1, dz)).getMaterial().isSolid()) {
                    hasSolidGround = true;
                    break outer;
                }
            }
        }

        if (!hasSolidGround) {
            player.displayClientMessage(
                new TranslatableComponent("message.ultimate_apple_mod.nothing_can_grow"), true);
            return stack;
        }

        plantTrees(serverLevel, playerPos, serverLevel.getRandom(), 4);
        return super.finishUsingItem(stack, level, livingEntity);
    }

    /**
     * Picks a tree type for the given biome, using {@code rng} for biomes that
     * naturally contain multiple tree species.
     *
     * <ul>
     *   <li>birch biomes             → Birch (100 %)</li>
     *   <li>jungle biomes            → Mega Jungle (60 %) | small Jungle (40 %)</li>
     *   <li>taiga / grove / snowy    → Spruce (100 %)</li>
     *   <li>savanna                  → Acacia (100 %)</li>
     *   <li>dark_forest (Zauberwald) → Dark Oak (70 %) | Oak (30 %)</li>
     *   <li>forest / flower_forest   → Oak (70 %) | Birch (30 %)</li>
     *   <li>everything else          → Oak (100 %)</li>
     * </ul>
     */
    private static ConfiguredFeature<?, ?> treeTypeForBiome(
            ServerLevel level, BlockPos pos, Random rng) {
        Biome biomeObject = level.getBiome(pos);
        ResourceLocation biomeKey = level.registryAccess().registryOrThrow(Registry.BIOME_REGISTRY).getKey(biomeObject);
        String biome = biomeKey == null ? "" : biomeKey.getPath();

        // There are no cherry trees before 1.20. A cherry grove of another mod gets oaks;
        // it must be checked before grove — "cherry_grove" contains both substrings
        if (biome.contains("cherry"))      return Features.OAK;
        // birch must be checked before generic "forest" below
        if (biome.contains("birch"))       return Features.BIRCH;
        // jungle: big trees are iconic, but small jungle trees also spawn naturally
        if (biome.contains("jungle"))
            return rng.nextFloat() < 0.6f ? Features.MEGA_JUNGLE_TREE : Features.JUNGLE_TREE;
        // all taiga variants, plus grove and snowy_slopes, have natural spruce trees
        if (biome.contains("taiga") || biome.contains("grove")
                || biome.contains("snowy_slopes")) return Features.SPRUCE;
        if (biome.contains("savanna"))     return Features.ACACIA;
        // dark_forest (Zauberwald): dominated by dark oak but regular oak also spawns
        if (biome.contains("dark_forest"))
            return rng.nextFloat() < 0.7f ? Features.DARK_OAK : Features.OAK;
        // generic forest / flower_forest: mostly oak with occasional birch
        if (biome.contains("forest"))
            return rng.nextFloat() < 0.7f ? Features.OAK : Features.BIRCH;
        return Features.OAK;
    }

    public static int plantTrees(ServerLevel serverLevel, BlockPos center,
                                  Random rng, int maxTrees) {
        int treesPlanted = 0;
        int attempts     = 0;
        int maxAttempts  = maxTrees * 15;
        while (treesPlanted < maxTrees && attempts < maxAttempts) {
            attempts++;
            int dx = rng.nextInt(13) - 6;
            int dz = rng.nextInt(13) - 6;
            if (dx == 0 && dz == 0) continue;

            BlockPos base = center.offset(dx, 0, dz);
            for (int dy = 2; dy >= -3; dy--) {
                BlockPos groundPos = base.offset(0, dy - 1, 0);
                BlockPos treePos   = base.offset(0, dy,     0);

                if (!serverLevel.getBlockState(groundPos).getMaterial().isSolid()) continue;

                // Oak trees need at least 7 blocks of free vertical space
                boolean enoughSpace = true;
                for (int h = 0; h < 7; h++) {
                    if (!serverLevel.isEmptyBlock(treePos.above(h))) {
                        enoughSpace = false;
                        break;
                    }
                }
                if (!enoughSpace) continue;

                // TreeFeature requires dirt or grass directly below the trunk
                BlockState ground = serverLevel.getBlockState(groundPos);
                if (!(ground.is(Blocks.DIRT) || ground.is(Blocks.GRASS_BLOCK) || ground.is(Blocks.PODZOL)
                        || ground.is(Blocks.COARSE_DIRT) || ground.is(Blocks.MYCELIUM))) {
                    serverLevel.setBlock(groundPos, Blocks.GRASS_BLOCK.defaultBlockState(), 3);
                }

                // Pick the tree type fresh for each tree so mixed biomes (jungle,
                // dark_forest, forest) produce visible variety in a single eating.
                ConfiguredFeature<?, ?> feature = treeTypeForBiome(serverLevel, treePos, rng);
                if (feature == null) feature = Features.OAK;

                // Place the tree directly via ConfiguredFeature — no sapling, guaranteed growth
                boolean grew = feature.place(
                    serverLevel,
                    serverLevel.getChunkSource().getGenerator(),
                    rng,
                    treePos
                );
                if (grew) {
                    serverLevel.sendParticles(ParticleTypes.HAPPY_VILLAGER,
                        treePos.getX() + 0.5, treePos.getY() + 1.5, treePos.getZ() + 0.5,
                        20, 1.5, 1.5, 1.5, 0.1);
                    treesPlanted++;
                    break;
                }
            }
        }
        return treesPlanted;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level,
                                 List<Component> components, TooltipFlag flag) {
        components.add(new TranslatableComponent("tooltip.ultimate_apple_mod.orchard_apple.line1")
            .withStyle(ChatFormatting.GREEN));
        components.add(new TranslatableComponent("tooltip.ultimate_apple_mod.orchard_apple.line2")
            .withStyle(ChatFormatting.GRAY));
    }
}
