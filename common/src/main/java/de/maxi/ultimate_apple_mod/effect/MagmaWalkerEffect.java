package de.maxi.ultimate_apple_mod.effect;

import net.minecraft.server.level.ServerLevel;
import de.maxi.ultimate_apple_mod.block.CooledLavaBlock;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;

/** Magma Walker: lava under the feet becomes solid, see {@link CooledLavaBlock}. */
public class MagmaWalkerEffect extends MobEffect {

    public MagmaWalkerEffect() {
        super(MobEffectCategory.BENEFICIAL, 0xF2761E);
    }

    @Override
    public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
        return true;
    }

    @Override
    public boolean applyEffectTick(ServerLevel level, LivingEntity entity, int amplifier) {
        CooledLavaBlock.coolBelow(entity);
        return true;
    }
}
