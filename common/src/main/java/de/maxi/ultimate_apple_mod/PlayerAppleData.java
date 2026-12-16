package de.maxi.ultimate_apple_mod;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Dragon Breath charges, Echo Apple return points and known shakes of all players. Saved with
 * the world ({@code data/ultimate_apple_mod_players.dat}), so both survive a
 * restart and never leak into another world.
 *
 * Use {@link DragonChargesCache} and {@link EchoPositionCache} for access.
 */
public class PlayerAppleData extends SavedData {

    private static final String FILE = "ultimate_apple_mod_players";

    /** Data of the running server. An empty, unsaved one while no server runs. */
    private static volatile PlayerAppleData current = new PlayerAppleData();

    // ConcurrentHashMap: the client thread of an integrated server may read, too
    final Map<UUID, Integer> dragonCharges = new ConcurrentHashMap<>();
    final Map<UUID, EchoPositionCache.SavedPosition> echoPoints = new ConcurrentHashMap<>();
    private final Map<UUID, Set<String>> shakes = new ConcurrentHashMap<>();
    private final Set<UUID> bookGiven = ConcurrentHashMap.newKeySet();

    static PlayerAppleData get() {
        return current;
    }

    /** Every pair of ingredients this player already had as a shake, see {@link ShakeBook#pair}. */
    Set<String> shakesOf(UUID player) {
        return shakes.getOrDefault(player, Set.of());
    }

    /** False if the player already knew this shake. */
    boolean addShake(UUID player, String pair) {
        if (!shakes.computeIfAbsent(player, id -> ConcurrentHashMap.newKeySet()).add(pair)) return false;
        setDirty();
        return true;
    }

    /** False if the player already got the book of the first visit. */
    boolean markBookGiven(UUID player) {
        if (!bookGiven.add(player)) return false;
        setDirty();
        return true;
    }

    public static void onServerStarted(MinecraftServer server) {
        current = server.overworld().getDataStorage().computeIfAbsent(
            new SavedData.Factory<>(PlayerAppleData::new, (tag, registries) -> load(tag),
                DataFixTypes.SAVED_DATA_COMMAND_STORAGE), FILE);
    }

    public static void onServerStopped(MinecraftServer server) {
        current = new PlayerAppleData();
    }

    private static PlayerAppleData load(CompoundTag tag) {
        PlayerAppleData data = new PlayerAppleData();
        ListTag players = tag.getList("players", Tag.TAG_COMPOUND);
        for (int i = 0; i < players.size(); i++) {
            CompoundTag player = players.getCompound(i);
            UUID id = player.getUUID("id");
            int charges = player.getInt("dragonCharges");
            if (charges > 0) data.dragonCharges.put(id, charges);
            if (player.getBoolean("bookGiven")) data.bookGiven.add(id);
            for (Tag shake : player.getList("shakes", Tag.TAG_STRING)) data.addShake(id, shake.getAsString());
            if (player.contains("echoDimension")) {
                data.echoPoints.put(id, new EchoPositionCache.SavedPosition(
                    player.getDouble("echoX"), player.getDouble("echoY"), player.getDouble("echoZ"),
                    player.getString("echoDimension")));
            }
        }
        data.setDirty(false);
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        Set<UUID> ids = new HashSet<>(dragonCharges.keySet());
        ids.addAll(echoPoints.keySet());
        ids.addAll(shakes.keySet());
        ids.addAll(bookGiven);
        ListTag players = new ListTag();
        for (UUID id : ids) {
            CompoundTag player = new CompoundTag();
            player.putUUID("id", id);
            player.putInt("dragonCharges", dragonCharges.getOrDefault(id, 0));
            player.putBoolean("bookGiven", bookGiven.contains(id));
            ListTag known = new ListTag();
            for (String pair : shakesOf(id)) known.add(StringTag.valueOf(pair));
            player.put("shakes", known);
            EchoPositionCache.SavedPosition echo = echoPoints.get(id);
            if (echo != null) {
                player.putDouble("echoX", echo.x);
                player.putDouble("echoY", echo.y);
                player.putDouble("echoZ", echo.z);
                player.putString("echoDimension", echo.dimension);
            }
            players.add(player);
        }
        tag.put("players", players);
        return tag;
    }
}
