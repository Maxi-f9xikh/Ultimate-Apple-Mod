package de.maxi.ultimate_apple_mod.item;

import net.minecraft.block.BlockPlanks;
import net.minecraft.block.BlockOldLeaf;
import net.minecraft.block.BlockOldLog;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraft.world.gen.feature.WorldGenAbstractTree;
import net.minecraft.world.gen.feature.WorldGenBigTree;
import net.minecraft.world.gen.feature.WorldGenBirchTree;
import net.minecraft.world.gen.feature.WorldGenCanopyTree;
import net.minecraft.world.gen.feature.WorldGenMegaJungle;
import net.minecraft.world.gen.feature.WorldGenSavannaTree;
import net.minecraft.world.gen.feature.WorldGenTaiga2;
import net.minecraft.world.gen.feature.WorldGenTrees;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import javax.annotation.Nullable;
import java.util.List;
import java.util.Random;

/** Plants up to 4 trees around the player, fitting the biome. */
public class OrchardCallerItem extends AppleFood {
    public OrchardCallerItem() {
        super("orchard_apple", 4, 0.4f, true, 64);
    }

    @Override
    public ItemStack onItemUseFinish(ItemStack stack, World world, EntityLivingBase entity) {
        if (world.isRemote || !(entity instanceof EntityPlayer)) return super.onItemUseFinish(stack, world, entity);
        EntityPlayer player = (EntityPlayer) entity;
        BlockPos playerPos = player.getPosition();
        boolean hasSolidGround = false;
        outer:
        for (int dx = -5; dx <= 5; dx++) {
            for (int dz = -5; dz <= 5; dz++) {
                if (world.getBlockState(playerPos.add(dx, -1, dz)).getMaterial().isSolid()) {
                    hasSolidGround = true;
                    break outer;
                }
            }
        }
        if (!hasSolidGround) {
            player.sendStatusMessage(new TextComponentTranslation("message.ultimate_apple_mod.nothing_can_grow"), true);
            return stack;
        }
        plantTrees((WorldServer) world, playerPos, world.rand, 4);
        return super.onItemUseFinish(stack, world, entity);
    }

    private static WorldGenAbstractTree treeTypeForBiome(World world, BlockPos pos, Random rng) {
        String biome = world.getBiome(pos).getRegistryName().getPath();
        IBlockState jungleLog = Blocks.LOG.getDefaultState().withProperty(BlockOldLog.VARIANT, BlockPlanks.EnumType.JUNGLE);
        IBlockState jungleLeaf = Blocks.LEAVES.getDefaultState().withProperty(BlockOldLeaf.VARIANT, BlockPlanks.EnumType.JUNGLE);
        if (biome.contains("birch")) return new WorldGenBirchTree(true, false);
        if (biome.contains("jungle")) {
            return rng.nextFloat() < 0.6f ? new WorldGenMegaJungle(true, 10, 20, jungleLog, jungleLeaf)
                : new WorldGenTrees(true, 4 + rng.nextInt(7), jungleLog, jungleLeaf, true);
        }
        if (biome.contains("taiga") || biome.contains("ice") || biome.contains("cold")) return new WorldGenTaiga2(true);
        if (biome.contains("savanna")) return new WorldGenSavannaTree(true);
        if (biome.contains("roofed")) return rng.nextFloat() < 0.7f ? new WorldGenCanopyTree(true) : new WorldGenBigTree(true);
        if (biome.contains("forest")) return rng.nextFloat() < 0.7f ? new WorldGenTrees(true) : new WorldGenBirchTree(true, false);
        return new WorldGenTrees(true);
    }

    public static int plantTrees(WorldServer world, BlockPos center, Random rng, int maxTrees) {
        int planted = 0;
        int attempts = 0;
        int maxAttempts = maxTrees * 15;
        while (planted < maxTrees && attempts < maxAttempts) {
            attempts++;
            int dx = rng.nextInt(13) - 6;
            int dz = rng.nextInt(13) - 6;
            if (dx == 0 && dz == 0) continue;
            BlockPos base = center.add(dx, 0, dz);
            for (int dy = 2; dy >= -3; dy--) {
                BlockPos groundPos = base.add(0, dy - 1, 0);
                BlockPos treePos = base.add(0, dy, 0);
                if (!world.getBlockState(groundPos).getMaterial().isSolid()) continue;
                boolean enoughSpace = true;
                for (int h = 0; h < 7; h++) {
                    if (!world.isAirBlock(treePos.up(h))) {
                        enoughSpace = false;
                        break;
                    }
                }
                if (!enoughSpace) continue;
                net.minecraft.block.Block ground = world.getBlockState(groundPos).getBlock();
                if (ground != Blocks.DIRT && ground != Blocks.GRASS) world.setBlockState(groundPos, Blocks.GRASS.getDefaultState(), 3);
                boolean grew = treeTypeForBiome(world, treePos, rng).generate(world, rng, treePos);
                if (grew) {
                    world.spawnParticle(EnumParticleTypes.VILLAGER_HAPPY, treePos.getX() + 0.5, treePos.getY() + 1.5,
                        treePos.getZ() + 0.5, 20, 1.5, 1.5, 1.5, 0.1);
                    planted++;
                    break;
                }
            }
        }
        return planted;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void addInformation(ItemStack stack, @Nullable World world, List<String> tooltip, ITooltipFlag flag) {
        tooltip.add(UamItem.tr(TextFormatting.GREEN, "tooltip.ultimate_apple_mod.orchard_apple.line1"));
        tooltip.add(UamItem.tr(TextFormatting.GRAY, "tooltip.ultimate_apple_mod.orchard_apple.line2"));
    }
}
