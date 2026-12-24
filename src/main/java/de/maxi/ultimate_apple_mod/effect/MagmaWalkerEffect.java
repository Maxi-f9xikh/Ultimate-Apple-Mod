package de.maxi.ultimate_apple_mod.effect;

import de.maxi.ultimate_apple_mod.block.CooledLavaBlock;
import net.minecraft.entity.EntityLivingBase;

/** Magma Walker: lava under the feet becomes solid, see {@link CooledLavaBlock}. */
public class MagmaWalkerEffect extends UamPotion {
    public MagmaWalkerEffect() {
        super("magma_walker", false, 0xF2761E);
    }

    @Override
    public boolean isReady(int duration, int amplifier) {
        return true;
    }

    @Override
    public void performEffect(EntityLivingBase entity, int amplifier) {
        CooledLavaBlock.coolBelow(entity);
    }
}
