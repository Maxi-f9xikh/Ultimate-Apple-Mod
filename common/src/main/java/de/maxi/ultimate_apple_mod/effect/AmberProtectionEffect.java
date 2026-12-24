package de.maxi.ultimate_apple_mod.effect;

import de.maxi.ultimate_apple_mod.Amber;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;

/** Marker effect of the Amber Apple, see {@link Amber}. While it is active, safe ground is remembered. */
public class AmberProtectionEffect extends MobEffect {

    public AmberProtectionEffect() {
        super(MobEffectCategory.BENEFICIAL, 0xE8920E);
    }

    @Override
    public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
        return duration % 5 == 0;
    }

    @Override
    public boolean applyEffectTick(ServerLevel level, LivingEntity entity, int amplifier) {
        if (entity instanceof ServerPlayer player) Amber.remember(player);
        return true;
    }
}
