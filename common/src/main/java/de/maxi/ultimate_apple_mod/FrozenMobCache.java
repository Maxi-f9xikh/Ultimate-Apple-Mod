package de.maxi.ultimate_apple_mod;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Mob;

import java.util.Collections;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Platform-neutral store for tracking which mobs are currently frozen by TimeFreezeEffect.
 *
 * <p>Mobs are stored per caster UUID so that when the effect expires, AI is restored
 * for exactly the mobs that were frozen by that caster. A caster is not always a player:
 * mobs get the effect too, from puddles and thrown shakes.
 */
public class FrozenMobCache {

    /**
     * Vanilla command tag added to a mob's persisted NBT while it is frozen.
     * The in-memory cache dies with the JVM — after a server restart or a chunk
     * unload there would be nobody left to call setNoAi(false).  The platform
     * entity-load handlers check this tag and restore AI for orphaned mobs.
     */
    public static final String PERSIST_TAG = "uam_time_frozen";

    /** Fast "is this mob currently frozen?" lookup. */
    private static final Set<UUID> frozenMobs =
            Collections.synchronizedSet(new HashSet<>());

    /** player UUID → set of mob UUIDs frozen by that player. */
    private static final Map<UUID, Set<UUID>> byPlayer = new ConcurrentHashMap<>();

    /** caster UUID → server tick in which the effect last ran on them. */
    private static final Map<UUID, Integer> lastActive = new ConcurrentHashMap<>();

    // ── Write ────────────────────────────────────────────────────────────────

    /**
     * Mark {@code mobId} as frozen by {@code playerId}.
     * Called every tick from {@link de.maxi.ultimate_apple_mod.effect.TimeFreezeEffect}.
     */
    public static void freeze(UUID playerId, UUID mobId) {
        frozenMobs.add(mobId);
        byPlayer.computeIfAbsent(playerId, k -> ConcurrentHashMap.newKeySet()).add(mobId);
    }

    /** The effect is running on {@code casterId}. Called by the effect on every tick. */
    public static void keepActive(MinecraftServer server, UUID casterId) {
        lastActive.put(casterId, server.getTickCount());
    }

    /**
     * Restore the mobs of every caster on whom the effect did not run in this tick: it has
     * expired, or the caster has died, left or been unloaded. Called at the end of every server tick.
     */
    public static void tick(MinecraftServer server) {
        if (lastActive.isEmpty()) return;
        int now = server.getTickCount();
        lastActive.forEach((casterId, tick) -> {
            if (tick != now) releaseAll(server, casterId);
        });
    }

    /**
     * Remove a single mob from the frozen set and from its owner's player entry.
     * Rarely called directly — prefer {@link #clearPlayer(UUID)} for bulk cleanup.
     */
    public static void unfreeze(UUID mobId) {
        frozenMobs.remove(mobId);
        byPlayer.values().forEach(set -> set.remove(mobId));
    }

    /**
     * Remove all mobs frozen by {@code playerId} from the frozen set and clear
     * the player entry.  Called by the platform tick handler when the TIME_FREEZE
     * effect expires on a player.
     */
    public static void clearPlayer(UUID playerId) {
        Set<UUID> mobs = byPlayer.remove(playerId);
        if (mobs != null) {
            frozenMobs.removeAll(mobs);
        }
    }

    /**
     * Restore AI for every mob frozen by {@code playerId} and clear the tracking
     * entry.  Mobs are looked up by UUID across all dimensions, so this works no
     * matter how far the player travelled — or whether they disconnected — since
     * freezing them.  Called on effect expiry ({@link #tick}) and on
     * player logout.
     */
    public static void releaseAll(MinecraftServer server, UUID playerId) {
        lastActive.remove(playerId);
        Set<UUID> mobs = byPlayer.remove(playerId);
        if (mobs == null || mobs.isEmpty()) return;
        frozenMobs.removeAll(mobs);
        for (UUID mobId : mobs) {
            for (ServerLevel level : server.getAllLevels()) {
                if (level.getEntity(mobId) instanceof Mob mob) {
                    mob.setNoAi(false);
                    mob.removeTag(PERSIST_TAG);
                    break;
                }
            }
        }
    }

    // ── Read ─────────────────────────────────────────────────────────────────

    public static boolean isFrozen(UUID mobId) {
        return frozenMobs.contains(mobId);
    }

    /**
     * Returns the set of mob UUIDs currently frozen by {@code playerId}, or an
     * empty set if the player has no frozen mobs.  The returned set is a live
     * view — copy it before iterating if you intend to call {@link #clearPlayer}.
     */
    public static Set<UUID> getFrozenMobsForPlayer(UUID playerId) {
        return byPlayer.getOrDefault(playerId, Collections.emptySet());
    }
}
