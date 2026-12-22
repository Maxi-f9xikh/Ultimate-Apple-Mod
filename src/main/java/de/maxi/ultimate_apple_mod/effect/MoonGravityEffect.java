package de.maxi.ultimate_apple_mod.effect;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.network.play.server.SPacketEntityVelocity;

/**
 * Moon Gravity: low gravity in the air, symmetric on rise and fall. 0.064 of the vanilla
 * 0.08 gravity is counteracted every tick, horizontal air drag is mostly cancelled (0.96/tick).
 */
public class MoonGravityEffect extends UamPotion {
    private static final double GRAVITY_COUNTERACTION = 0.064;
    private static final double H_FACTOR = 0.96 / 0.91;

    public MoonGravityEffect() {
        super("moon_gravity", false, 0xC8C8FF);
    }

    @Override
    public boolean isReady(int duration, int amplifier) {
        return true;
    }

    @Override
    public void performEffect(EntityLivingBase entity, int amplifier) {
        if (entity.world.isRemote || entity.onGround) return;
        entity.motionX *= H_FACTOR;
        entity.motionY += GRAVITY_COUNTERACTION;
        entity.motionZ *= H_FACTOR;
        if (entity instanceof EntityPlayerMP) {
            ((EntityPlayerMP) entity).connection.sendPacket(new SPacketEntityVelocity(entity));
        }
    }
}
