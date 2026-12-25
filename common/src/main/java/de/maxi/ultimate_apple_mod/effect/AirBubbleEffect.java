package de.maxi.ultimate_apple_mod.effect;

import de.maxi.ultimate_apple_mod.AirBubble;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;

/** Air Bubble: water stays away from the player, see {@link AirBubble}. Does nothing to mobs. */
public class AirBubbleEffect extends MobEffect {

    public AirBubbleEffect() {
        super(MobEffectCategory.BENEFICIAL, 0x9ADCF2);
    }

    @Override
    public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
        return true;
    }

    @Override
    public boolean applyEffectTick(ServerLevel level, LivingEntity entity, int amplifier) {
        if (entity instanceof ServerPlayer player) AirBubble.keepActive(player);
        return true;
    }
}
