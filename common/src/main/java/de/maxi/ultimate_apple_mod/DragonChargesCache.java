package de.maxi.ultimate_apple_mod;

import java.util.UUID;

/**
 * Platform-neutral access to the dragon breath charges of each player.
 * Stored in {@link PlayerAppleData}, so charges survive a restart.
 */
public class DragonChargesCache {

    public static int getCharges(UUID playerId) {
        return PlayerAppleData.get().dragonCharges.getOrDefault(playerId, 0);
    }

    public static void addCharges(UUID playerId, int amount) {
        setCharges(playerId, getCharges(playerId) + amount);
    }

    public static void setCharges(UUID playerId, int amount) {
        PlayerAppleData data = PlayerAppleData.get();
        if (amount <= 0) data.dragonCharges.remove(playerId);
        else data.dragonCharges.put(playerId, amount);
        data.setDirty();
    }
}
