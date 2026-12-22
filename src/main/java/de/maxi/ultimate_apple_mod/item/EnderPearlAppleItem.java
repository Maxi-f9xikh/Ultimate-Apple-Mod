package de.maxi.ultimate_apple_mod.item;

import de.maxi.ultimate_apple_mod.util.Advancements;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.monster.EntityEndermite;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.MobEffects;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import javax.annotation.Nullable;
import java.util.List;

public class EnderPearlAppleItem extends AppleFood {
    public EnderPearlAppleItem() {
        super("ender_pearl_apple", 6, 0.8f, true, 16, () -> new PotionEffect(MobEffects.HEALTH_BOOST, 20 * 30, 2));
    }

    @Override
    public ItemStack onItemUseFinish(ItemStack stack, World world, EntityLivingBase entity) {
        ItemStack result = super.onItemUseFinish(stack, world, entity);
        if (!world.isRemote && entity instanceof EntityPlayerMP) {
            EntityPlayerMP player = (EntityPlayerMP) entity;
            Vec3d start = player.getPositionEyes(1.0f);
            Vec3d end = start.add(player.getLookVec().scale(256));
            RayTraceResult hit = world.rayTraceBlocks(start, end, false, true, false);
            if (hit != null && hit.typeOfHit == RayTraceResult.Type.BLOCK) {
                BlockPos teleportPos = findSafeTeleportPosition(world, hit.getBlockPos(), hit.sideHit);
                if (teleportPos != null) {
                    player.setPositionAndUpdate(teleportPos.getX() + 0.5, teleportPos.getY(), teleportPos.getZ() + 0.5);
                    player.fallDistance = 0;
                    player.attackEntityFrom(net.minecraft.util.DamageSource.FALL, 5.0F);
                    world.playSound(null, player.getPosition(), SoundEvents.ENTITY_ENDERMEN_TELEPORT, SoundCategory.PLAYERS, 1.0F, 1.0F);
                    player.getCooldownTracker().setCooldown(this, 20);
                    if (world instanceof WorldServer && world.rand.nextFloat() < 0.05f) {
                        EntityEndermite endermite = new EntityEndermite(world);
                        endermite.setLocationAndAngles(teleportPos.getX() + 0.5, teleportPos.getY(), teleportPos.getZ() + 0.5,
                            world.rand.nextFloat() * 360.0f, 0.0f);
                        world.spawnEntity(endermite);
                        Advancements.grant(player, "ender_pearl_endermite");
                    }
                }
            }
        }
        return result;
    }

    @Nullable
    private BlockPos findSafeTeleportPosition(World world, BlockPos hitPos, EnumFacing dir) {
        BlockPos candidate = hitPos.offset(dir);
        if (isSafe(world, candidate)) return candidate;
        for (int y = -3; y <= 3; y++)
            for (int x = -1; x <= 1; x++)
                for (int z = -1; z <= 1; z++) {
                    BlockPos test = candidate.add(x, y, z);
                    if (isSafe(world, test)) return test;
                }
        for (int i = 1; i <= 5; i++) {
            BlockPos test = hitPos.add(dir.getXOffset() * i, 0, dir.getZOffset() * i);
            for (int y = 10; y >= -10; y--) {
                BlockPos finalPos = test.add(0, y, 0);
                if (isSafe(world, finalPos)) return finalPos;
            }
        }
        return null;
    }

    private boolean isSafe(World world, BlockPos pos) {
        return world.isAirBlock(pos) && world.isAirBlock(pos.up()) && !world.isAirBlock(pos.down());
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void addInformation(ItemStack stack, @Nullable World world, List<String> tooltip, ITooltipFlag flag) {
        tooltip.add(UamItem.tr(null, "tooltip.ultimate_apple_mod.ender_pearl_apple.line1"));
        tooltip.add(UamItem.tr(null, "tooltip.ultimate_apple_mod.ender_pearl_apple.line2"));
    }
}
