package de.maxi.ultimate_apple_mod;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayDeque;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Position history of the players, one position per second for 10 seconds. It is only valid
 * within one dimension: the history is cleared when the player changes dimension, and lookups
 * in a different dimension return null (otherwise rewinding right after a portal would bring
 * the player to overworld coordinates inside the nether).
 */
public class RewindPositionCache {
    private static final Map<UUID, ArrayDeque<Vec3d>> history = new ConcurrentHashMap<>();
    private static final Map<UUID, Integer> historyDimension = new ConcurrentHashMap<>();

    /** Called once per second by the server tick handler. */
    public static void recordAll(Iterable<? extends EntityPlayer> players) {
        for (EntityPlayer player : players) {
            UUID id = player.getUniqueID();
            int dim = player.dimension;
            ArrayDeque<Vec3d> q = history.get(id);
            if (q == null) {
                q = new ArrayDeque<>();
                history.put(id, q);
            }
            Integer old = historyDimension.put(id, dim);
            if (old == null || old != dim) q.clear();
            q.addLast(new Vec3d(player.posX, player.posY, player.posZ));
            while (q.size() > 10) q.removeFirst();
        }
    }

    /** The position about 10 seconds ago, or null without history or after a dimension change. */
    public static Vec3d getPositionTenSecondsAgo(EntityPlayer player) {
        Integer dim = historyDimension.get(player.getUniqueID());
        if (dim == null || dim != player.dimension) return null;
        ArrayDeque<Vec3d> q = history.get(player.getUniqueID());
        if (q == null || q.isEmpty()) return null;
        return q.peekFirst();
    }

    /** Drops a player's history when the player disconnects. */
    public static void clearPlayer(UUID playerId) {
        history.remove(playerId);
        historyDimension.remove(playerId);
    }
}
