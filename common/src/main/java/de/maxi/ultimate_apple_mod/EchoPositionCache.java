package de.maxi.ultimate_apple_mod;

import java.util.UUID;

/**
 * Platform-neutral access to the echo apple return point of each player.
 * Stored in {@link PlayerAppleData}, so the point survives a restart.
 */
public class EchoPositionCache {

    public static final class SavedPosition {
        public final double x, y, z;
        public final String dimension;

        public SavedPosition(double x, double y, double z, String dimension) {
            this.x = x;
            this.y = y;
            this.z = z;
            this.dimension = dimension;
        }
    }

    public static boolean hasPosition(UUID playerId) {
        return PlayerAppleData.get().echoPoints.containsKey(playerId);
    }

    public static SavedPosition getPosition(UUID playerId) {
        return PlayerAppleData.get().echoPoints.get(playerId);
    }

    public static void savePosition(UUID playerId, double x, double y, double z, String dimension) {
        PlayerAppleData data = PlayerAppleData.get();
        data.echoPoints.put(playerId, new SavedPosition(x, y, z, dimension));
        data.setDirty();
    }

    public static void clearPosition(UUID playerId) {
        PlayerAppleData data = PlayerAppleData.get();
        data.echoPoints.remove(playerId);
        data.setDirty();
    }
}
