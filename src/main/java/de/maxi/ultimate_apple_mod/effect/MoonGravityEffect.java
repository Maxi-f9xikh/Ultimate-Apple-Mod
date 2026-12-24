package de.maxi.ultimate_apple_mod.effect;

import de.maxi.ultimate_apple_mod.ModRegistries;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.MobEffects;

import java.util.Map;
import java.util.WeakHashMap;

/**
 * Moon Gravity: a sixth of the normal gravity in the air. The game calls this on both sides just before the
 * entity moves. It only acts where the entity is moved (players: on their own client), so no motion packets
 * are needed and the sideways speed survives.
 */
public class MoonGravityEffect extends UamPotion {
    public static final double GRAVITY = 1 / 6.0;
    private static final double VANILLA_GRAVITY = 0.08;

    /** Faster launches (Void Apple) are slowed by normal gravity first: servers kick after 80 ticks of rising. */
    private static final double MAX_RISE = 0.45;

    /** Sideways speed kept per tick (vanilla 0.91), only below about sprinting speed so that nobody gets faster and faster. */
    private static final double GLIDE = 0.965;
    private static final double MAX_GLIDE = 0.25;

    /** The fall distance after the last tick. Only used on the server. */
    private static final Map<Entity, Float> FALLEN = new WeakHashMap<>();

    public MoonGravityEffect() {
        super("moon_gravity", false, 0xC8C8FF);
    }

    @Override
    public boolean isReady(int duration, int amplifier) {
        return true;
    }

    @Override
    public void performEffect(EntityLivingBase entity, int amplifier) {
        if (!entity.world.isRemote) softenFall(entity);
        // Mobs are moved by the server, unless a player steers them (canPassengerSteer is false for all other mobs)
        Entity mover = entity instanceof EntityPlayer ? entity : entity.getControllingPassenger();
        boolean movedHere = mover instanceof EntityPlayer ? ((EntityPlayer) mover).isUser() : !entity.world.isRemote;
        if (movedHere) glide(entity);
    }

    /** Has the effect and nothing else decides how it moves (water, ladder, Elytra, creative flight). */
    public static boolean applies(EntityLivingBase entity) {
        return entity.isPotionActive(ModRegistries.MOON_GRAVITY.get())
            && !entity.isInWater() && !entity.isInLava() && !entity.isOnLadder() && !entity.isElytraFlying()
            && !(entity instanceof EntityPlayer && ((EntityPlayer) entity).capabilities.isFlying);
    }

    /** Before the entity moves: gives back most of what gravity and air drag take per tick. */
    private static void glide(EntityLivingBase entity) {
        if (entity.onGround || entity.hasNoGravity() || entity.isPotionActive(MobEffects.LEVITATION) || !applies(entity)) return;

        // Slow Falling is already lighter than the moon
        boolean slowFall = entity.motionY <= 0 && entity.isPotionActive(ModRegistries.SLOW_FALLING.get());
        if (entity.motionY < MAX_RISE && !slowFall) entity.motionY += VANILLA_GRAVITY * (1 - GRAVITY) * 0.98;

        double speed = Math.sqrt(entity.motionX * entity.motionX + entity.motionZ * entity.motionZ);
        if (speed > 0 && speed < MAX_GLIDE) {
            double keep = Math.min(GLIDE / 0.91, MAX_GLIDE / speed);
            entity.motionX *= keep;
            entity.motionZ *= keep;
        }
    }

    /** A fall on the moon counts a sixth, but only the part of it that was on the moon. */
    private static void softenFall(EntityLivingBase entity) {
        Float before = FALLEN.get(entity);
        if (before != null && entity.fallDistance > before && applies(entity)) {
            entity.fallDistance = (float) (before + (entity.fallDistance - before) * GRAVITY);
        }
        if (entity.getActivePotionEffect(ModRegistries.MOON_GRAVITY.get()).getDuration() > 1) FALLEN.put(entity, entity.fallDistance);
        else FALLEN.remove(entity);
    }
}
