package de.maxi.ultimate_apple_mod.item;

import de.maxi.ultimate_apple_mod.ModRegistries;
import de.maxi.ultimate_apple_mod.util.Advancements;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.entity.projectile.EntityThrowable;
import net.minecraft.init.MobEffects;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.Item;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;

public class AppleBombEntity extends EntityThrowable {
    public AppleBombEntity(World world) {
        super(world);
    }

    public AppleBombEntity(World world, EntityLivingBase thrower) {
        super(world, thrower);
    }

    public Item item() {
        return ModRegistries.APPLE_BOMB.get();
    }

    @Override
    protected void onImpact(RayTraceResult result) {
        if (world.isRemote) return;
        // Advancement when the bomb hits any living entity (mob or player)
        if (result.entityHit instanceof EntityLivingBase && getThrower() instanceof EntityPlayerMP) {
            Advancements.grant((EntityPlayerMP) getThrower(), "apple_bomb");
        }
        WorldServer server = (WorldServer) world;
        for (EntityLivingBase entity : server.getEntitiesWithinAABB(EntityLivingBase.class, getEntityBoundingBox().grow(4.0))) {
            entity.addPotionEffect(new PotionEffect(MobEffects.REGENERATION, 200, 0));
            entity.addPotionEffect(new PotionEffect(MobEffects.SPEED, 100, 0));
            entity.addPotionEffect(new PotionEffect(MobEffects.STRENGTH, 60, 0));
        }
        server.spawnParticle(EnumParticleTypes.CRIT, posX, posY, posZ, 20, 0.5, 0.5, 0.5, 0.3);
        server.spawnParticle(EnumParticleTypes.VILLAGER_HAPPY, posX, posY, posZ, 15, 0.5, 0.5, 0.5, 0.1);
        world.playSound(null, posX, posY, posZ, SoundEvents.ENTITY_GENERIC_EXPLODE, SoundCategory.PLAYERS, 0.5f, 2.0f);
        setDead();
    }
}
