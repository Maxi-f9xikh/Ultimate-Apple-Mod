package de.maxi.ultimate_apple_mod.effect;

import de.maxi.ultimate_apple_mod.Magnet;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;

/** Magnet: pulls items and experience to the player, see {@link Magnet}. Does nothing to mobs. */
public class MagnetEffect extends MobEffect {

    public MagnetEffect() {
        super(MobEffectCategory.BENEFICIAL, 0xD6242C);
    }

    @Override
    public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
        return true;
    }

    @Override
    public boolean applyEffectTick(ServerLevel level, LivingEntity entity, int amplifier) {
        if (entity instanceof ServerPlayer player) Magnet.pull(player);
        return true;
    }
}
