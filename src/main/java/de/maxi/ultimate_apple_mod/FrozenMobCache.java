package de.maxi.ultimate_apple_mod;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.WorldServer;

import java.util.Collections;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Which mobs are frozen by the Time Freeze effect. Mobs are kept per player, so that the AI of
 * exactly these mobs comes back when the effect ends.
 */
public class FrozenMobCache {
    /**
     * Tag in the mob's saved data while it is frozen. The in-memory cache dies with the JVM: after a
     * restart there would be nobody left to give the AI back, so the join handler checks this tag.
     */
    public static final String PERSIST_TAG = "uam_time_frozen";

    private static final Set<UUID> frozenMobs = Collections.synchronizedSet(new HashSet<UUID>());
    private static final Map<UUID, Set<UUID>> byPlayer = new ConcurrentHashMap<>();

    public static void freeze(UUID playerId, UUID mobId) {
        frozenMobs.add(mobId);
        Set<UUID> set = byPlayer.get(playerId);
        if (set == null) {
            set = ConcurrentHashMap.newKeySet();
            byPlayer.put(playerId, set);
        }
        set.add(mobId);
    }

    public static void unfreeze(UUID mobId) {
        frozenMobs.remove(mobId);
        for (Set<UUID> set : byPlayer.values()) set.remove(mobId);
    }

    public static void clearPlayer(UUID playerId) {
        Set<UUID> mobs = byPlayer.remove(playerId);
        if (mobs != null) frozenMobs.removeAll(mobs);
    }

    /**
     * Gives back the AI of every mob this player froze. The mobs are looked up by UUID in all
     * dimensions, so this works wherever the player went, and also after a logout.
     */
    public static void releaseAll(MinecraftServer server, UUID playerId) {
        Set<UUID> mobs = byPlayer.remove(playerId);
        if (mobs == null || mobs.isEmpty()) return;
        frozenMobs.removeAll(mobs);
        for (UUID mobId : mobs) {
            for (WorldServer level : server.worlds) {
                Entity entity = level.getEntityFromUuid(mobId);
                if (entity instanceof EntityLiving) {
                    ((EntityLiving) entity).setNoAI(false);
                    entity.removeTag(PERSIST_TAG);
                    break;
                }
            }
        }
    }

    public static boolean isFrozen(UUID mobId) {
        return frozenMobs.contains(mobId);
    }

    public static Set<UUID> getFrozenMobsForPlayer(UUID playerId) {
        Set<UUID> set = byPlayer.get(playerId);
        return set == null ? Collections.<UUID>emptySet() : set;
    }

    public static boolean hasFrozenMobs(UUID playerId) {
        Set<UUID> s = byPlayer.get(playerId);
        return s != null && !s.isEmpty();
    }
}
