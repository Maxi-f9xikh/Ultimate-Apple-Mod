package de.maxi.ultimate_apple_mod.effect;

import de.maxi.ultimate_apple_mod.AirBubble;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayerMP;

/** Air Bubble: water stays away from the player, see {@link AirBubble}. Does nothing to mobs. */
public class AirBubbleEffect extends UamPotion {
    public AirBubbleEffect() {
        super("air_bubble", false, 0x9ADCF2);
    }

    @Override
    public boolean isReady(int duration, int amplifier) {
        return true;
    }

    @Override
    public void performEffect(EntityLivingBase entity, int amplifier) {
        if (entity instanceof EntityPlayerMP) AirBubble.keepActive((EntityPlayerMP) entity);
    }
}
