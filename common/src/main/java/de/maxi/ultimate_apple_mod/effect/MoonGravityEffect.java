package de.maxi.ultimate_apple_mod.effect;

import de.maxi.ultimate_apple_mod.ModRegistries;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/**
 * Moon Gravity: a sixth of the normal gravity in the air. Runs in MoonGravityMixin wherever the entity is
 * moved (players: on their own client), so no motion packets are needed and the sideways speed survives.
 */
public class MoonGravityEffect extends MobEffect {

    public static final double GRAVITY = 1 / 6.0;

    /** Faster launches (Void Apple) are slowed by normal gravity first, otherwise they would go up hundreds of blocks. */
    private static final double MAX_RISE = 0.45;

    /** Sideways speed kept per tick (vanilla 0.91), only below about sprinting speed so that nobody gets faster and faster. */
    private static final double GLIDE = 0.965;
    private static final double MAX_GLIDE = 0.25;

    public MoonGravityEffect() {
        super(MobEffectCategory.BENEFICIAL, 0xC8C8FF); // pale blue-white
    }

    /** Has the effect and nothing else decides how it moves (water, ladder, Elytra, creative flight). */
    public static boolean applies(LivingEntity entity) {
        return ModRegistries.MOON_GRAVITY != null && entity.hasEffect(ModRegistries.MOON_GRAVITY.get())
            && !entity.isInWater() && !entity.isInLava() && !entity.onClimbable() && !entity.isFallFlying()
            && !(entity instanceof Player player && player.getAbilities().flying);
    }

    /** Before the entity moves: gives back most of what gravity and air drag take per tick. */
    public static void glide(LivingEntity entity) {
        if (entity.onGround() || entity.isNoGravity() || entity.hasEffect(MobEffects.LEVITATION) || !applies(entity)) return;

        Vec3 v = entity.getDeltaMovement();
        double up = v.y;
        boolean slowFall = v.y <= 0 && entity.hasEffect(MobEffects.SLOW_FALLING); // already lighter than the moon
        if (v.y < MAX_RISE && !slowFall) up += entity.getGravity() * (1 - GRAVITY) * 0.98;

        double speed = v.horizontalDistance();
        double keep = speed > 0 && speed < MAX_GLIDE ? Math.min(GLIDE / 0.91, MAX_GLIDE / speed) : 1;
        entity.setDeltaMovement(v.x * keep, up, v.z * keep);
    }
}
