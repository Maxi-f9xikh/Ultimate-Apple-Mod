package de.maxi.ultimate_apple_mod;

import java.util.UUID;

/** The return point of the Echo Apple for each player, saved with the world in {@link PlayerAppleData}. */
public class EchoPositionCache {
    public static final class SavedPosition {
        public final double x, y, z;
        /** The dimension id as text ("0" for the overworld). */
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
        data.markDirty();
    }

    public static void clearPosition(UUID playerId) {
        PlayerAppleData data = PlayerAppleData.get();
        data.echoPoints.remove(playerId);
        data.markDirty();
    }
}
