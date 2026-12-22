package de.maxi.ultimate_apple_mod.effect;

import net.minecraft.entity.EntityLivingBase;

/**
 * Replacement for Dolphin's Grace (not in 1.12.2): in water the entity keeps more of its speed,
 * so swimming is about 3 times faster.
 */
public class DolphinsGraceEffect extends UamPotion {
    public DolphinsGraceEffect() {
        super("dolphins_grace", false, 0x88A3BE);
    }

    @Override
    public boolean isReady(int duration, int amplifier) {
        return true;
    }

    @Override
    public void performEffect(EntityLivingBase entity, int amplifier) {
        if (!entity.isInWater()) return;
        if (entity.moveForward != 0 || entity.moveStrafing != 0) {
            entity.motionX *= 1.14;
            entity.motionZ *= 1.14;
            if (Math.abs(entity.motionY) > 0.001) entity.motionY *= 1.06;
        }
    }
}
