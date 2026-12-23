package de.maxi.ultimate_apple_mod.effect;

import de.maxi.ultimate_apple_mod.Magnet;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayerMP;

/** Magnet: pulls items and experience to the player, see {@link Magnet}. Does nothing to mobs. */
public class MagnetEffect extends UamPotion {
    public MagnetEffect() {
        super("magnet", false, 0xD6242C);
    }

    @Override
    public boolean isReady(int duration, int amplifier) {
        return true;
    }

    @Override
    public void performEffect(EntityLivingBase entity, int amplifier) {
        if (entity instanceof EntityPlayerMP) Magnet.pull((EntityPlayerMP) entity);
    }
}
