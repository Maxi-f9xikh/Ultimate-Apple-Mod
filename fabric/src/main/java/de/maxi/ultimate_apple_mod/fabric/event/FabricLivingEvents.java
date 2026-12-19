package de.maxi.ultimate_apple_mod.fabric.event;

import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.event.EventFactory;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;

/**
 * Death events. Fabric API 0.77 for 1.18.2 has no {@code ServerLivingEntityEvents},
 * so the two events the mod needs are fired from {@code LivingEntityDeathMixin}.
 */
public final class FabricLivingEvents {

    private FabricLivingEvents() {}

    /** Return false to stop the death (health must then be set by the listener). */
    public interface AllowDeath {
        boolean allowDeath(LivingEntity entity, DamageSource source);
    }

    public interface AfterDeath {
        void afterDeath(LivingEntity entity, DamageSource source);
    }

    public static final Event<AllowDeath> ALLOW_DEATH = EventFactory.createArrayBacked(AllowDeath.class,
        listeners -> (entity, source) -> {
            for (AllowDeath l : listeners) {
                if (!l.allowDeath(entity, source)) return false;
            }
            return true;
        });

    public static final Event<AfterDeath> AFTER_DEATH = EventFactory.createArrayBacked(AfterDeath.class,
        listeners -> (entity, source) -> {
            for (AfterDeath l : listeners) l.afterDeath(entity, source);
        });
}
