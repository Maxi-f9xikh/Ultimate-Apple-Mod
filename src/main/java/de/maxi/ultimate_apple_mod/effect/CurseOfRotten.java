package de.maxi.ultimate_apple_mod.effect;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.attributes.AbstractAttributeMap;
import net.minecraft.inventory.EntityEquipmentSlot;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.world.WorldServer;

public class CurseOfRotten extends UamPotion {
    public CurseOfRotten() {
        super("curse_of_rotten", true, 0x7e5c3d);
        registerPotionAttributeModifier(SharedMonsterAttributes.MOVEMENT_SPEED, "7107DE5E-7CE8-4030-940E-514C1F160890", 1.5D, 2);
        registerPotionAttributeModifier(SharedMonsterAttributes.MAX_HEALTH, "5D6F0BA2-1186-46AC-B896-C61C5CEE99CC", 20.0D, 0);
        registerPotionAttributeModifier(SharedMonsterAttributes.ATTACK_SPEED, "3FA243A0-4953-4B13-801F-79B0F5D6A093", 2.0D, 0);
    }

    /** Sun-burn check once per second, like a zombie. */
    @Override
    public boolean isReady(int duration, int amplifier) {
        return duration % 20 == 0;
    }

    /** Daytime, open sky, not in water, no helmet: burns for 8 seconds. */
    @Override
    public void performEffect(EntityLivingBase entity, int amplifier) {
        if (entity.world.isRemote) return;
        if (entity.world.isDaytime()
                && entity.world.canSeeSky(entity.getPosition())
                && !entity.isInWater()
                && entity.getItemStackFromSlot(EntityEquipmentSlot.HEAD).isEmpty()) {
            entity.setFire(8);
        }
    }

    @Override
    public void applyAttributesModifiersToEntity(EntityLivingBase entity, AbstractAttributeMap map, int amplifier) {
        super.applyAttributesModifiersToEntity(entity, map, amplifier);
        if (!entity.world.isRemote && entity.world instanceof WorldServer) {
            ((WorldServer) entity.world).spawnParticle(EnumParticleTypes.SPELL_WITCH,
                entity.posX, entity.posY + 1.0, entity.posZ, 6, 0.3, 0.5, 0.3, 0.1);
        }
    }
}
