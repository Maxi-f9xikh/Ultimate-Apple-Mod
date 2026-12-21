package de.maxi.ultimate_apple_mod;

import net.minecraft.core.UUIDUtil;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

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

    private static final SavedDataType<PlayerAppleData> TYPE = new SavedDataType<>(net.minecraft.resources.Identifier.fromNamespaceAndPath("ultimate_apple_mod", "players"),
        PlayerAppleData::new, CompoundTag.CODEC.xmap(PlayerAppleData::load, PlayerAppleData::save),
        DataFixTypes.SAVED_DATA_COMMAND_STORAGE);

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
        current = server.overworld().getDataStorage().computeIfAbsent(TYPE);
    }

    public static void onServerStopped(MinecraftServer server) {
        current = new PlayerAppleData();
    }

    private static PlayerAppleData load(CompoundTag tag) {
        PlayerAppleData data = new PlayerAppleData();
        ListTag players = tag.getListOrEmpty("players");
        for (int i = 0; i < players.size(); i++) {
            CompoundTag player = players.getCompoundOrEmpty(i);
            UUID id = player.read("id", UUIDUtil.CODEC).orElse(null);
            if (id == null) continue;
            int charges = player.getIntOr("dragonCharges", 0);
            if (charges > 0) data.dragonCharges.put(id, charges);
            if (player.getBooleanOr("bookGiven", false)) data.bookGiven.add(id);
            for (Tag shake : player.getListOrEmpty("shakes")) shake.asString().ifPresent(pair -> data.addShake(id, pair));
            if (player.contains("echoDimension")) {
                data.echoPoints.put(id, new EchoPositionCache.SavedPosition(
                    player.getDoubleOr("echoX", 0), player.getDoubleOr("echoY", 0), player.getDoubleOr("echoZ", 0),
                    player.getStringOr("echoDimension", "")));
            }
        }
        data.setDirty(false);
        return data;
    }

    private CompoundTag save() {
        Set<UUID> ids = new HashSet<>(dragonCharges.keySet());
        ids.addAll(echoPoints.keySet());
        ids.addAll(shakes.keySet());
        ids.addAll(bookGiven);
        ListTag players = new ListTag();
        for (UUID id : ids) {
            CompoundTag player = new CompoundTag();
            player.store("id", UUIDUtil.CODEC, id);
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
        CompoundTag tag = new CompoundTag();
        tag.put("players", players);
        return tag;
    }
}
