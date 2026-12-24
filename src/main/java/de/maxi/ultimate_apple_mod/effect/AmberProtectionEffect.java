package de.maxi.ultimate_apple_mod.effect;

import de.maxi.ultimate_apple_mod.Amber;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayerMP;

/** Marker effect of the Amber Apple, see {@link Amber}. While it is active, safe ground is remembered. */
public class AmberProtectionEffect extends UamPotion {
    public AmberProtectionEffect() {
        super("amber_protection", false, 0xE8920E);
    }

    @Override
    public boolean isReady(int duration, int amplifier) {
        return duration % 5 == 0;
    }

    @Override
    public void performEffect(EntityLivingBase entity, int amplifier) {
        if (entity instanceof EntityPlayerMP) Amber.remember((EntityPlayerMP) entity);
    }
}
