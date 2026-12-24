package de.maxi.ultimate_apple_mod.event;

import de.maxi.ultimate_apple_mod.ModRegistries;
import de.maxi.ultimate_apple_mod.config.ModOption;
import de.maxi.ultimate_apple_mod.ultimate_apple_mod;
import net.minecraft.item.Item;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.storage.loot.LootEntry;
import net.minecraft.world.storage.loot.LootEntryEmpty;
import net.minecraft.world.storage.loot.LootEntryItem;
import net.minecraft.world.storage.loot.LootPool;
import net.minecraft.world.storage.loot.RandomValueRange;
import net.minecraft.world.storage.loot.conditions.LootCondition;
import net.minecraft.world.storage.loot.functions.LootFunction;
import net.minecraft.world.storage.loot.functions.SetCount;
import net.minecraftforge.event.LootTableLoadEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/**
 * Adds the apples to the loot tables of mobs and chests. 1.12.2 has other (older) tables than
 * the newer versions: where a table does not exist, a similar one is used, see notizen/1.12.2.md.
 */
@Mod.EventBusSubscriber(modid = ultimate_apple_mod.MOD_ID)
public class LootEvents {
    private static final LootCondition[] NONE = new LootCondition[0];
    private static final LootFunction[] NO_FUNCTIONS = new LootFunction[0];

    private static class Entry {
        final Supplier<Item> item;
        final int weight, min, max;
        Entry(Supplier<Item> item, int weight, int min, int max) {
            this.item = item;
            this.weight = weight;
            this.min = min;
            this.max = max;
        }
    }

    private static Entry e(Supplier<Item> item, int weight, int min, int max) {
        return new Entry(item, weight, min, max);
    }

    @SubscribeEvent
    public static void onLootTableLoad(LootTableLoadEvent event) {
        String name = event.getName().toString();
        if (!name.startsWith("minecraft:")) return;
        String path = name.substring("minecraft:".length());
        addNewApples(event, path);

        // ---- mobs: one apple with a small chance --------------------------------------
        if (path.equals("entities/blaze")) mob(event, "uam_blaze", ModRegistries.BLAZE_APPLE, 1, 3);
        else if (path.equals("entities/enderman")) mob(event, "uam_enderman", ModRegistries.ENDER_PEARL_APPLE, 1, 3);
        else if (path.equals("entities/skeleton")) mob(event, "uam_skeleton", ModRegistries.IRON_APPLE, 2, 23);
        else if (path.equals("entities/creeper")) mob(event, "uam_creeper", ModRegistries.DIRT_APPLE, 3, 17);
        else if (path.equals("entities/witch")) mob(event, "uam_witch", ModRegistries.HONEY_APPLE, 3, 22);
        // 1.12.2 has no Phantom: the Ghast gives the Moon Apple
        else if (path.equals("entities/ghast")) mob(event, "uam_ghast", ModRegistries.MOON_APPLE, 1, 9);
        else if (path.equals("entities/iron_golem")) mob(event, "uam_iron_golem", ModRegistries.IRON_APPLE, 1, 4);
        // 1.12.2 has no Pillager: the Vindicator gives the Apple Bomb
        else if (path.equals("entities/vindication_illager")) mob(event, "uam_vindicator", ModRegistries.APPLE_BOMB, 1, 19);
        else if (path.equals("entities/shulker")) mob(event, "uam_shulker", ModRegistries.VOID_APPLE, 2, 23);
        else if (path.equals("entities/wither_skeleton")) mob(event, "uam_wither_skeleton", ModRegistries.WITHER_APPLE, 1, 14);
        else if (path.equals("entities/elder_guardian")) mob(event, "uam_elder_guardian", ModRegistries.PRISM_APPLE, 1, 1);
        // 1.12.2 has no Drowned: the Guardian gives the Prism Apple
        else if (path.equals("entities/guardian")) mob(event, "uam_guardian", ModRegistries.PRISM_APPLE, 1, 19);
        else if (path.equals("entities/parrot")) mob(event, "uam_parrot", ModRegistries.BANANA, 3, 7);
        else if (path.equals("entities/zombie")) mob(event, "uam_zombie_pear", ModRegistries.BIRNE, 1, 39);
        else if (path.equals("entities/husk")) mob(event, "uam_husk_pear", ModRegistries.BIRNE, 1, 39);
        else if (path.equals("entities/zombie_villager")) mob(event, "uam_zombie_villager_pear", ModRegistries.BIRNE, 1, 39);

        // ---- chests ------------------------------------------------------------------
        else if (path.equals("chests/simple_dungeon")) chest(event, "uam_dungeon", 13,
            e(ModRegistries.IRON_APPLE, 3, 1, 2), e(ModRegistries.ROTTEN_APPLE, 2, 1, 2), e(ModRegistries.BAKED_APPLE, 2, 1, 2));
        else if (path.equals("chests/abandoned_mineshaft")) chest(event, "uam_mineshaft", 13,
            e(ModRegistries.COPPER_APPLE, 3, 1, 2), e(ModRegistries.ROASTED_APPLE, 2, 1, 2), e(ModRegistries.IRON_APPLE, 2, 1, 1));
        // Villages: the 1.12.2 blacksmith chest takes the place of weaponsmith and armorer
        else if (path.equals("chests/village_blacksmith")) {
            chest(event, "uam_village_weaponsmith", 15, e(ModRegistries.IRON_APPLE, 3, 1, 2), e(ModRegistries.COPPER_APPLE, 2, 1, 2));
            chest(event, "uam_village_armorer", 15, e(ModRegistries.IRON_APPLE, 4, 1, 2), e(ModRegistries.DIAMOND_APPLE, 1, 1, 1));
        }
        else if (path.equals("chests/desert_pyramid")) {
            chest(event, "uam_desert_pyramid", 13, e(ModRegistries.HONEY_APPLE, 3, 1, 2), e(ModRegistries.REDSTONE_APPLE, 2, 1, 1),
                e(ModRegistries.BAKED_APPLE, 2, 1, 2));
            // 1.12.2 has no Buried Treasure: the desert pyramid takes its apples
            chest(event, "uam_buried_treasure", 5, e(ModRegistries.DIAMOND_APPLE, 2, 1, 1), e(ModRegistries.PRISM_APPLE, 3, 1, 2));
        }
        else if (path.equals("chests/jungle_temple")) chest(event, "uam_jungle_temple", 13,
            e(ModRegistries.ORCHARD_APPLE, 3, 1, 2), e(ModRegistries.ENDER_PEARL_APPLE, 2, 1, 1), e(ModRegistries.ECHO_APPLE, 2, 1, 1));
        else if (path.equals("chests/woodland_mansion")) chest(event, "uam_woodland_mansion", 13,
            e(ModRegistries.TOTEM_APPLE, 2, 1, 1), e(ModRegistries.DIAMOND_APPLE, 2, 1, 1), e(ModRegistries.MOON_APPLE, 3, 1, 1));
        // 1.12.2 has no Pillager Outpost: the igloo chest takes its apples
        else if (path.equals("chests/igloo_chest")) chest(event, "uam_pillager_outpost", 15,
            e(ModRegistries.APPLE_BOMB, 3, 1, 3), e(ModRegistries.IRON_APPLE, 2, 1, 2));
        // 1.12.2 has no Shipwreck: the bonus chest takes its apples
        else if (path.equals("chests/spawn_bonus_chest")) chest(event, "uam_shipwreck_supply", 10,
            e(ModRegistries.PRISM_APPLE, 4, 1, 2), e(ModRegistries.BANANA, 3, 1, 3), e(ModRegistries.BAKED_APPLE, 3, 1, 2));
        else if (path.equals("chests/stronghold_corridor")) chest(event, "uam_stronghold_corridor", 5,
            e(ModRegistries.EMERALD_APPLE, 2, 1, 1), e(ModRegistries.ENDER_PEARL_APPLE, 3, 1, 2));
        else if (path.equals("chests/stronghold_library")) chest(event, "uam_stronghold_library", 7,
            e(ModRegistries.DRAGON_APPLE, 1, 1, 1), e(ModRegistries.LONGEVITY_APPLE, 2, 1, 1));
        else if (path.equals("chests/stronghold_crossing")) chest(event, "uam_stronghold_crossing", 13,
            e(ModRegistries.ECHO_APPLE, 3, 1, 2), e(ModRegistries.VOID_APPLE, 2, 1, 1), e(ModRegistries.TIME_FREEZE_APPLE, 2, 1, 1));
        else if (path.equals("chests/nether_bridge")) {
            chest(event, "uam_nether_bridge", 5, e(ModRegistries.BLAZE_APPLE, 4, 1, 2), e(ModRegistries.WITHER_APPLE, 1, 1, 1));
            // 1.12.2 has no Ruined Portal and no Bastion: the nether fortress takes their apples
            chest(event, "uam_ruined_portal", 15, e(ModRegistries.BLAZE_APPLE, 4, 1, 2), e(ModRegistries.NETHERITE_APPLE, 1, 1, 1));
            chest(event, "uam_bastion_treasure", 4, e(ModRegistries.NETHERITE_APPLE, 3, 1, 1), e(ModRegistries.DRAGON_APPLE, 2, 1, 1),
                e(ModRegistries.NETHER_STAR_APPLE, 1, 1, 1));
        }
        else if (path.equals("chests/end_city_treasure")) chest(event, "uam_end_city", 3,
            e(ModRegistries.VOID_APPLE, 3, 1, 2), e(ModRegistries.DRAGON_APPLE, 2, 1, 1), e(ModRegistries.QUANTUM_APPLE, 2, 1, 1));
    }

    /** The apples from 1.2.0 have pools of their own, so the chances of the older ones stay the same. */
    private static void addNewApples(LootTableLoadEvent event, String path) {
        switch (path) {
            case "entities/iron_golem":
                mob(event, "uam_iron_golem_magnet", ModRegistries.MAGNET_APPLE, 3, 97);
                mob(event, "uam_iron_golem_compressed", ModRegistries.COMPRESSED_APPLE, 2, 98);
                break;
            case "entities/witch": mob(event, "uam_witch_amber", ModRegistries.AMBER_APPLE, 2, 98); break;
            case "entities/magma_cube": mob(event, "uam_magma_cube", ModRegistries.MAGMA_APPLE, 2, 98); break;
            case "entities/evocation_illager": mob(event, "uam_evoker_amber", ModRegistries.AMBER_APPLE, 10, 90); break;
            case "entities/elder_guardian": mob(event, "uam_elder_guardian_sponge", ModRegistries.SPONGE_APPLE, 25, 75); break;

            case "chests/abandoned_mineshaft":
                chest(event, "uam_mineshaft_new", 90, e(ModRegistries.MAGNET_APPLE, 5, 1, 1), e(ModRegistries.COMPRESSED_APPLE, 5, 1, 1));
                break;
            // Takes the place of weaponsmith and toolsmith
            case "chests/village_blacksmith":
                chest(event, "uam_village_weaponsmith_new", 95, e(ModRegistries.COMPRESSED_APPLE, 5, 1, 1));
                chest(event, "uam_village_toolsmith_new", 95, e(ModRegistries.COMPRESSED_APPLE, 5, 1, 1));
                break;
            // Its own, and what is in the Bastion of newer versions
            case "chests/nether_bridge":
                chest(event, "uam_nether_bridge_new", 95, e(ModRegistries.MAGMA_APPLE, 5, 1, 1));
                chest(event, "uam_bastion_treasure_new", 945, e(ModRegistries.MAGMA_APPLE, 50, 1, 1), e(ModRegistries.RAINBOW_APPLE, 5, 1, 1));
                break;
            case "chests/jungle_temple": chest(event, "uam_jungle_temple_new", 92, e(ModRegistries.AMBER_APPLE, 8, 1, 1)); break;
            // Its own, and what is in the Buried Treasure of newer versions
            case "chests/desert_pyramid":
                chest(event, "uam_desert_pyramid_new", 997, e(ModRegistries.RAINBOW_APPLE, 3, 1, 1));
                chest(event, "uam_buried_treasure_new", 90, e(ModRegistries.AMBER_APPLE, 10, 1, 1));
                break;
            // What is in shipwrecks and ocean ruins of newer versions
            case "chests/spawn_bonus_chest":
                chest(event, "uam_shipwreck_treasure_new", 90, e(ModRegistries.SPONGE_APPLE, 10, 1, 1));
                chest(event, "uam_ocean_ruin_big_new", 90, e(ModRegistries.SPONGE_APPLE, 10, 1, 1));
                chest(event, "uam_ocean_ruin_small_new", 95, e(ModRegistries.SPONGE_APPLE, 5, 1, 1));
                break;
            case "chests/end_city_treasure":
                chest(event, "uam_end_city_new", 975, e(ModRegistries.BLACK_HOLE_APPLE, 20, 1, 1), e(ModRegistries.RAINBOW_APPLE, 5, 1, 1));
                break;
            default:
        }
    }

    private static void mob(LootTableLoadEvent event, String name, Supplier<Item> item, int itemWeight, int emptyWeight) {
        add(event, name, ModOption.MOB_DROPS, emptyWeight, e(item, itemWeight, 1, 1));
    }

    private static void chest(LootTableLoadEvent event, String name, int emptyWeight, Entry... entries) {
        add(event, name, ModOption.CHEST_LOOT, emptyWeight, entries);
    }

    private static void add(LootTableLoadEvent event, String name, ModOption rolls, int emptyWeight, Entry... entries) {
        List<LootEntry> list = new ArrayList<>();
        for (Entry entry : entries) {
            LootFunction[] functions = entry.min == 1 && entry.max == 1 ? NO_FUNCTIONS
                : new LootFunction[] {new SetCount(NONE, new RandomValueRange(entry.min, entry.max))};
            list.add(new LootEntryItem(entry.item.get(), entry.weight, 0, functions, NONE, name + "_" + entry.item.get().getRegistryName().getPath()));
        }
        list.add(new LootEntryEmpty(emptyWeight, 0, NONE, name + "_empty"));
        event.getTable().addPool(new LootPool(list.toArray(new LootEntry[0]), NONE, new LootRolls(rolls), new RandomValueRange(0), name));
    }

    private LootEvents() {}
}
