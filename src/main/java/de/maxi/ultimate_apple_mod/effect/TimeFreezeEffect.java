package de.maxi.ultimate_apple_mod.effect;

import de.maxi.ultimate_apple_mod.FrozenMobCache;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.MobEffects;
import net.minecraft.potion.PotionEffect;

import java.util.List;

/**
 * Time Freeze: the caster moves at 3x speed while everything in 40 blocks stops. Mobs lose their
 * AI (NoAI) and are tracked per caster in {@link FrozenMobCache}; players get maximum Slowness.
 * The AI comes back when the effect has gone (server tick handler) or the player logs out.
 */
public class TimeFreezeEffect extends UamPotion {
    private static final double RADIUS = 40.0;

    public TimeFreezeEffect() {
        super("time_freeze", false, 0x00CCFF);
        registerPotionAttributeModifier(SharedMonsterAttributes.MOVEMENT_SPEED, "F9E6F56B-C834-4E6C-9A80-E453F49A3D3A", 2.0D, 2);
        registerPotionAttributeModifier(SharedMonsterAttributes.ATTACK_SPEED, "B2D6B491-E5A7-4B92-A31E-C9F79B7FAD4A", 1.5D, 2);
    }

    @Override
    public boolean isReady(int duration, int amplifier) {
        return true;
    }

    @Override
    public void performEffect(EntityLivingBase caster, int amplifier) {
        if (caster.world.isRemote || !caster.isEntityAlive()) return;
        FrozenMobCache.keepActive(caster.getServer(), caster.getUniqueID());
        List<EntityLivingBase> targets = caster.world.getEntitiesWithinAABB(EntityLivingBase.class,
            caster.getEntityBoundingBox().grow(RADIUS), e -> e != caster);
        for (EntityLivingBase target : targets) {
            if (target.motionX * target.motionX + target.motionY * target.motionY + target.motionZ * target.motionZ > 0.0001) {
                target.motionX = 0;
                target.motionY = 0;
                target.motionZ = 0;
            }
            if (target instanceof EntityLiving) {
                EntityLiving mob = (EntityLiving) target;
                if (!mob.isAIDisabled() && !FrozenMobCache.isFrozen(mob.getUniqueID())) {
                    mob.setNoAI(true);
                    mob.addTag(FrozenMobCache.PERSIST_TAG);
                    FrozenMobCache.freeze(caster.getUniqueID(), mob.getUniqueID());
                }
            } else if (target instanceof EntityPlayer) {
                target.addPotionEffect(new PotionEffect(MobEffects.SLOWNESS, 10, 127, false, false));
            }
        }
    }
}
