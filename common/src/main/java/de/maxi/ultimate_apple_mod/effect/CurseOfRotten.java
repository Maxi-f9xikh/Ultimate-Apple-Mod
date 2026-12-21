package de.maxi.ultimate_apple_mod.effect;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeMap;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;

public class CurseOfRotten extends MobEffect {

    /** Check sun-burn once per second — same cadence Minecraft uses for zombie sunburn. */
    @Override
    public boolean isDurationEffectTick(int duration, int amplifier) {
        return duration % 20 == 0;
    }

    /**
     * While the curse is active and the sun is shining directly on the entity,
     * ignite them for 8 seconds — exactly like a zombie in daylight.
     * Checks: daytime, clear sky above, not in water, no helmet equipped.
     */
    @Override
    public void applyEffectTick(LivingEntity entity, int amplifier) {
        Level level = entity.level;
        if (level.isClientSide()) return;
        // Replicate isSunBurnTick(): daytime, sky visible, not in water, no helmet
        if (level.isDay()
                && level.canSeeSky(entity.blockPosition())
                && !entity.isInWater()
                && entity.getItemBySlot(EquipmentSlot.HEAD).isEmpty()) {
            entity.setSecondsOnFire(8);
        }
    }

    public CurseOfRotten() {
        super(MobEffectCategory.HARMFUL, 0x7e5c3d);

        this.addAttributeModifier(
            Attributes.MOVEMENT_SPEED,
            "7107DE5E-7CE8-4030-940E-514C1F160890",
            1.5D,
            AttributeModifier.Operation.MULTIPLY_TOTAL
        );
        this.addAttributeModifier(
            Attributes.MAX_HEALTH,
            "5D6F0BA2-1186-46AC-B896-C61C5CEE99CC",
            20.0D,
            AttributeModifier.Operation.ADDITION
        );
        this.addAttributeModifier(
            Attributes.ATTACK_SPEED,
            "3FA243A0-4953-4B13-801F-79B0F5D6A093",
            2.0D,
            AttributeModifier.Operation.ADDITION
        );
    }

    @Override
    public void addAttributeModifiers(LivingEntity entity, AttributeMap attributeMap, int amplifier) {
        super.addAttributeModifiers(entity, attributeMap, amplifier);
        // The size is refreshed by the per-tick handlers of each loader. Doing it here as well
        // left the player small when the curse was added and cleared within the same tick.
        // Witch particles on application
        if (!entity.level.isClientSide() && entity.level instanceof ServerLevel) {
            ServerLevel serverLevel = (ServerLevel) entity.level;
            serverLevel.sendParticles(ParticleTypes.WITCH,
                entity.getX(), entity.getY() + 1.0, entity.getZ(),
                6, 0.3, 0.5, 0.3, 0.1);
        }
    }
}
