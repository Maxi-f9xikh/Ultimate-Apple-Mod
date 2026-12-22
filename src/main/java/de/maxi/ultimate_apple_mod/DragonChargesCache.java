package de.maxi.ultimate_apple_mod;

import java.util.UUID;

/** Access to the dragon breath charges of each player, saved with the world in {@link PlayerAppleData}. */
public class DragonChargesCache {
    public static int getCharges(UUID playerId) {
        Integer charges = PlayerAppleData.get().dragonCharges.get(playerId);
        return charges == null ? 0 : charges;
    }

    public static void addCharges(UUID playerId, int amount) {
        setCharges(playerId, getCharges(playerId) + amount);
    }

    public static void setCharges(UUID playerId, int amount) {
        PlayerAppleData data = PlayerAppleData.get();
        if (amount <= 0) data.dragonCharges.remove(playerId);
        else data.dragonCharges.put(playerId, amount);
        data.markDirty();
    }
}
