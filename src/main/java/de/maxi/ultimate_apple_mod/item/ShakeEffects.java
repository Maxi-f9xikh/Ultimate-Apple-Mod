package de.maxi.ultimate_apple_mod.item;

import java.util.Arrays;
import de.maxi.ultimate_apple_mod.RewindPositionCache;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.MobEffects;
import net.minecraft.init.SoundEvents;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.DamageSource;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraftforge.fml.common.registry.ForgeRegistries;

import javax.annotation.Nullable;

/** What a shake does to a target: shared by drinking and by throwing a shake bomb. */
public final class ShakeEffects {
    /** Adds the effects stored in the shake. */
    public static void applyPotionEffects(NBTTagCompound tag, EntityLivingBase target) {
        applyPotionEffects(tag, target, new ResourceLocation[0]);
    }

    /** The same without some of the effects. */
    static void applyPotionEffects(NBTTagCompound tag, EntityLivingBase target, ResourceLocation... without) {
        if (tag.getBoolean("clearsEffects")) target.clearActivePotions();
        NBTTagList list = tag.getTagList("effects", 10);
        for (int i = 0; i < list.tagCount(); i++) {
            NBTTagCompound et = list.getCompoundTagAt(i);
            ResourceLocation id = new ResourceLocation(et.getString("id"));
            if (Arrays.asList(without).contains(id)) continue;
            Potion potion = ForgeRegistries.POTIONS.getValue(id);
            if (potion != null) target.addPotionEffect(new PotionEffect(potion, et.getInteger("duration"), et.getInteger("amplifier")));
        }
    }

    /** The Ender Pearl Apple's teleport along the line of sight, costs 2.5 hearts. */
    public static void enderTeleport(EntityPlayerMP player, int range) {
        World world = player.world;
        Vec3d start = player.getPositionEyes(1.0f);
        Vec3d end = start.add(player.getLookVec().scale(range));
        RayTraceResult hit = world.rayTraceBlocks(start, end, false, true, false);
        if (hit == null || hit.typeOfHit != RayTraceResult.Type.BLOCK) return;
        BlockPos target = findSafe(world, hit.getBlockPos().offset(hit.sideHit));
        if (target == null) return;
        player.setPositionAndUpdate(target.getX() + 0.5, target.getY(), target.getZ() + 0.5);
        player.fallDistance = 0;
        player.attackEntityFrom(DamageSource.FALL, 5.0f);
        world.playSound(null, target, SoundEvents.ENTITY_ENDERMEN_TELEPORT, SoundCategory.PLAYERS, 1.0f, 1.0f);
    }

    @Nullable
    private static BlockPos findSafe(World world, BlockPos start) {
        if (isSafe(world, start)) return start;
        for (int y = -3; y <= 3; y++)
            for (int x = -1; x <= 1; x++)
                for (int z = -1; z <= 1; z++) {
                    BlockPos p = start.add(x, y, z);
                    if (isSafe(world, p)) return p;
                }
        return null;
    }

    private static boolean isSafe(World world, BlockPos pos) {
        return world.isAirBlock(pos) && world.isAirBlock(pos.up()) && !world.isAirBlock(pos.down());
    }

    /** Back to the position of 10 seconds ago; true if there was one. */
    public static boolean rewind(EntityPlayerMP player) {
        Vec3d old = RewindPositionCache.getPositionTenSecondsAgo(player);
        if (old == null) return false;
        player.setPositionAndUpdate(old.x, old.y, old.z);
        player.fallDistance = 0;
        player.motionY = 0;
        player.velocityChanged = true;
        return true;
    }

    private ShakeEffects() {}
}
