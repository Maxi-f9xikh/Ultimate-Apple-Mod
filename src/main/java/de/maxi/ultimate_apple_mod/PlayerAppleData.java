package de.maxi.ultimate_apple_mod;

import net.minecraft.nbt.NBTBase;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.nbt.NBTTagString;
import net.minecraft.world.World;
import net.minecraft.world.storage.MapStorage;
import net.minecraft.world.storage.WorldSavedData;
import net.minecraftforge.common.DimensionManager;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Dragon Breath charges, Echo Apple return points and known shakes of all players. Saved with
 * the world (data/ultimate_apple_mod_players.dat), so both survive a restart and never leak
 * into another world. Use {@link DragonChargesCache} and {@link EchoPositionCache} for access.
 */
public class PlayerAppleData extends WorldSavedData {
    private static final String FILE = "ultimate_apple_mod_players";

    /** Data of the running server. An empty, unsaved one while no server runs. */
    private static volatile PlayerAppleData current = new PlayerAppleData(FILE);

    // ConcurrentHashMap: the client thread of an integrated server may read, too
    final Map<UUID, Integer> dragonCharges = new ConcurrentHashMap<>();
    final Map<UUID, EchoPositionCache.SavedPosition> echoPoints = new ConcurrentHashMap<>();
    private final Map<UUID, Set<String>> shakes = new ConcurrentHashMap<>();
    private final Set<UUID> bookGiven = ConcurrentHashMap.newKeySet();

    /** Needed by Minecraft to create the data. */
    public PlayerAppleData(String name) {
        super(name);
    }

    static PlayerAppleData get() {
        return current;
    }

    /** Every pair of ingredients this player already had as a shake, see {@link ShakeBook#pair}. */
    Set<String> shakesOf(UUID player) {
        Set<String> set = shakes.get(player);
        return set == null ? new HashSet<String>() : set;
    }

    /** False if the player already knew this shake. */
    boolean addShake(UUID player, String pair) {
        Set<String> set = shakes.get(player);
        if (set == null) {
            set = ConcurrentHashMap.newKeySet();
            shakes.put(player, set);
        }
        if (!set.add(pair)) return false;
        markDirty();
        return true;
    }

    /** False if the player already got the book of the first visit. */
    boolean markBookGiven(UUID player) {
        if (!bookGiven.add(player)) return false;
        markDirty();
        return true;
    }

    public static void onServerStarted() {
        World overworld = DimensionManager.getWorld(0);
        if (overworld == null) return;
        MapStorage storage = overworld.getMapStorage();
        PlayerAppleData data = (PlayerAppleData) storage.getOrLoadData(PlayerAppleData.class, FILE);
        if (data == null) {
            data = new PlayerAppleData(FILE);
            storage.setData(FILE, data);
        }
        current = data;
    }

    public static void onServerStopped() {
        current = new PlayerAppleData(FILE);
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        dragonCharges.clear();
        echoPoints.clear();
        shakes.clear();
        bookGiven.clear();
        NBTTagList players = tag.getTagList("players", 10);
        for (int i = 0; i < players.tagCount(); i++) {
            NBTTagCompound player = players.getCompoundTagAt(i);
            UUID id = UUID.fromString(player.getString("id"));
            int charges = player.getInteger("dragonCharges");
            if (charges > 0) dragonCharges.put(id, charges);
            if (player.getBoolean("bookGiven")) bookGiven.add(id);
            NBTTagList known = player.getTagList("shakes", 8);
            for (int j = 0; j < known.tagCount(); j++) addShake(id, known.getStringTagAt(j));
            if (player.hasKey("echoDimension")) {
                echoPoints.put(id, new EchoPositionCache.SavedPosition(
                    player.getDouble("echoX"), player.getDouble("echoY"), player.getDouble("echoZ"),
                    player.getString("echoDimension")));
            }
        }
    }

    @Override
    public NBTTagCompound writeToNBT(NBTTagCompound tag) {
        Set<UUID> ids = new HashSet<>(dragonCharges.keySet());
        ids.addAll(echoPoints.keySet());
        ids.addAll(shakes.keySet());
        ids.addAll(bookGiven);
        NBTTagList players = new NBTTagList();
        for (UUID id : ids) {
            NBTTagCompound player = new NBTTagCompound();
            player.setString("id", id.toString());
            Integer charges = dragonCharges.get(id);
            player.setInteger("dragonCharges", charges == null ? 0 : charges);
            player.setBoolean("bookGiven", bookGiven.contains(id));
            NBTTagList known = new NBTTagList();
            for (String pair : shakesOf(id)) known.appendTag(new NBTTagString(pair));
            player.setTag("shakes", known);
            EchoPositionCache.SavedPosition echo = echoPoints.get(id);
            if (echo != null) {
                player.setDouble("echoX", echo.x);
                player.setDouble("echoY", echo.y);
                player.setDouble("echoZ", echo.z);
                player.setString("echoDimension", echo.dimension);
            }
            players.appendTag(player);
        }
        tag.setTag("players", players);
        return tag;
    }
}
