package de.maxi.ultimate_apple_mod.effect;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;

/**
 * Replacement for the Slow Falling of Minecraft 1.13 (not in 1.12.2): fall speed is limited
 * to about 0.05 blocks per tick and fall damage is gone. Runs on both sides so the client
 * does not see jumps.
 */
public class SlowFallingEffect extends UamPotion {
    public SlowFallingEffect() {
        super("slow_falling", false, 0xF7F8E0);
    }

    @Override
    public boolean isReady(int duration, int amplifier) {
        return true;
    }

    @Override
    public void performEffect(EntityLivingBase entity, int amplifier) {
        if (entity instanceof EntityPlayer && ((EntityPlayer) entity).capabilities.isFlying) return;
        if (entity.motionY < -0.05) {
            entity.motionY = -0.05;
        }
        entity.fallDistance = 0;
    }
}
