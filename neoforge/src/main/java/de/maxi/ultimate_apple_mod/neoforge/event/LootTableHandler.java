package de.maxi.ultimate_apple_mod.neoforge.event;

import de.maxi.ultimate_apple_mod.ModRegistries;
import de.maxi.ultimate_apple_mod.config.ModOption;
import de.maxi.ultimate_apple_mod.event.LootRolls;
import de.maxi.ultimate_apple_mod.neoforge.ultimate_apple_modNeoForge;
import de.maxi.ultimate_apple_mod.ultimate_apple_mod;
import net.minecraft.advancements.critereon.EntityFlagsPredicate;
import net.minecraft.advancements.critereon.EntityPredicate;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.entries.EmptyLootItem;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.functions.SetItemCountFunction;
import net.minecraft.world.level.storage.loot.predicates.LootItemEntityPropertyCondition;
import net.minecraft.world.level.storage.loot.providers.number.UniformGenerator;
import net.neoforged.neoforge.event.LootTableLoadEvent;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.Mod;

/**
 * Adds custom apple drops to:
 *   (a) vanilla structure chest loot tables, and
 *   (b) vanilla entity loot tables (so JER displays them automatically).
 *
 * Mob drop summary
 * ─────────────────────────────────────────────────────────────────────────
 *  Baby Zombie    → Rotten Apple       10 %  ← loot table w/ is_baby (JER visible)
 *  Blaze          → Blaze Apple        25 %  ← loot table (JER visible)
 *  Enderman       → Ender Pearl Apple  25 %  ← loot table (JER visible)
 *  Skeleton       → Iron Apple          8 %  ← loot table (JER visible)
 *  Creeper        → Dirt Apple         15 %  ← loot table (JER visible)
 *  Witch          → Honey Apple        12 %  ← loot table (JER visible)
 *  Phantom        → Moon Apple         10 %  ← loot table (JER visible)
 *  Iron Golem     → Iron Apple         20 %  ← loot table (JER visible)
 *  Pillager       → Apple Bomb          5 %  ← loot table (JER visible)
 *  Evoker         → Totem Apple        30 %  (MobDropEventHandler, event only)
 *  Wither Skeleton→ Wither Apple      6.7 %  ← loot table (JER visible)
 *  Wither (boss)  → Wither Apple +         (MobDropEventHandler, 50 % both together)
 *                   Nether Star Apple  50 %
 *  Shulker        → Void Apple          8 %  ← loot table (JER visible)
 *  Elder Guardian → Prism Apple        50 %  ← loot table (JER visible)
 *  Drowned        → Prism Apple         5 %  ← loot table (JER visible)
 *  Parrot         → Banana             30 %  ← loot table (JER visible)
 *  Zombie (all)   → Pear Apple        2.5 %  ← loot table (JER visible)
 *  Husk           → Pear Apple        2.5 %  ← loot table (JER visible)
 *  Zombie Villager→ Pear Apple        2.5 %  ← loot table (JER visible)
 *
 * Structure chest distribution overview
 * ─────────────────────────────────────────────────────────────────────────
 *  Simple Dungeon      Iron Apple, Rotten Apple, Baked Apple  (30 %)
 *  Mineshaft           Copper Apple, Roasted Apple, Iron Apple (30 %)
 *  Village Weaponsmith Iron Apple, Copper Apple               (25 %)
 *  Village Armorer     Iron Apple, Diamond Apple              (25 %)
 *  Desert Pyramid      Honey Apple, Redstone Apple, Baked Ap. (35 %)
 *  Jungle Temple       Orchard Apple, Ender Pearl Apple,
 *                      Echo Apple                             (30 %)
 *  Woodland Mansion    Totem Apple, Diamond Apple, Moon Apple (30 %)
 *  Pillager Outpost    Apple Bomb, Iron Apple                 (25 %)
 *  Buried Treasure     Diamond Apple, Prism Apple             (50 %)
 *  Shipwreck Supply    Prism Apple, Banana, Baked Apple       (50 %)
 *  Stronghold Corridor Emerald Apple, Ender Pearl Apple       (40 %)
 *  Stronghold Library  Dragon Apple, Longevity Apple          (30 %)
 *  Ancient City        Echo Apple, Void Apple, Time Freeze Ap.(30 %)
 *  Ruined Portal       Blaze Apple, Netherite Apple (rare)    (25 %)
 *  Nether Fortress     Blaze Apple, Wither Apple              (50 %)
 *  Bastion Treasure    Netherite Apple, Dragon Apple,
 *                      Nether Star Apple (rare)               (50 %)
 *  End City            Void Apple, Dragon Apple, Quantum Apple (60 %)
 *
 * Newer apples (rolled separately, see the end of the method)
 * ─────────────────────────────────────────────────────────────────────────
 *  Black Hole Apple    Ender Dragon 10 % (MobDropEventHandler), End City 2 %
 *  Amber Apple         Evoker 10 %, Witch 2 %, Buried Treasure 10 %,
 *                      Jungle Temple 8 %
 *  Sponge Apple        Elder Guardian 25 %, Shipwreck Supply 10 %,
 *                      Underwater Ruin big 10 % / small 5 %
 *  Magma Apple         Magma Cube 2 %, Nether Fortress 5 %, Bastion Treasure 5 %
 *  Compressed Apple    Iron Golem 2 %, Mineshaft 5 %, Weaponsmith 5 %,
 *                      Toolsmith 5 %
 *  Magnet Apple        Iron Golem 3 %, Mineshaft 5 %
 *  Rainbow Apple       Bastion Treasure 2 %, End City 2 %, Desert Pyramid 1 %
 * ─────────────────────────────────────────────────────────────────────────
 */
@Mod.EventBusSubscriber(modid = ultimate_apple_mod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public class LootTableHandler {

    @SubscribeEvent
    public static void onLootTableLoad(LootTableLoadEvent event) {
        ResourceLocation name = event.getName();

        // ════════════════════════════════════════════════════════════════════
        // ENTITY DROPS  (JER reads these automatically)
        // ════════════════════════════════════════════════════════════════════

        // ── Overworld hostile ────────────────────────────────────────────────

        if (name.equals(rl("entities/blaze"))) {
            // 25 %: weight 1 item + weight 3 empty = 1/4
            event.getTable().addPool(pool("uam_blaze", 1, 3,
                item(ultimate_apple_modNeoForge.BLAZE_APPLE.get(), 1, 1, 1)));

        } else if (name.equals(rl("entities/enderman"))) {
            // 25 %
            event.getTable().addPool(pool("uam_enderman", 1, 3,
                item(ultimate_apple_modNeoForge.ENDER_PEARL_APPLE.get(), 1, 1, 1)));

        } else if (name.equals(rl("entities/skeleton"))) {
            // ~8 %: weight 2 / total 25
            event.getTable().addPool(pool("uam_skeleton", 2, 23,
                item(ultimate_apple_modNeoForge.IRON_APPLE.get(), 2, 1, 1)));

        } else if (name.equals(rl("entities/creeper"))) {
            // ~15 %: weight 3 / total 20
            event.getTable().addPool(pool("uam_creeper", 3, 17,
                item(ultimate_apple_modNeoForge.DIRT_APPLE.get(), 3, 1, 1)));

        } else if (name.equals(rl("entities/witch"))) {
            // ~12 %: weight 3 / total 25
            event.getTable().addPool(pool("uam_witch", 3, 22,
                item(ultimate_apple_modNeoForge.HONEY_APPLE.get(), 3, 1, 1)));

        } else if (name.equals(rl("entities/phantom"))) {
            // ~10 %: weight 1 / total 10
            event.getTable().addPool(pool("uam_phantom", 1, 9,
                item(ultimate_apple_modNeoForge.MOON_APPLE.get(), 1, 1, 1)));

        } else if (name.equals(rl("entities/iron_golem"))) {
            // ~20 %: weight 1 / total 5
            event.getTable().addPool(pool("uam_iron_golem", 1, 4,
                item(ultimate_apple_modNeoForge.IRON_APPLE.get(), 1, 1, 1)));

        // ── Raid / Illager ───────────────────────────────────────────────────

        } else if (name.equals(rl("entities/pillager"))) {
            // ~5 %: weight 1 / total 20
            event.getTable().addPool(pool("uam_pillager", 1, 19,
                item(ultimate_apple_modNeoForge.APPLE_BOMB.get(), 1, 1, 1)));

        // ── End mobs ─────────────────────────────────────────────────────────

        } else if (name.equals(rl("entities/shulker"))) {
            // ~8 %: weight 2 / total 25
            event.getTable().addPool(pool("uam_shulker", 2, 23,
                item(ultimate_apple_modNeoForge.VOID_APPLE.get(), 2, 1, 1)));

        // ── Nether mobs ───────────────────────────────────────────────────────

        } else if (name.equals(rl("entities/wither_skeleton"))) {
            // ~6.7 %: weight 1 / total 15 — rare Wither Apple drop from Wither Skeletons
            event.getTable().addPool(pool("uam_wither_skeleton", 1, 14,
                item(ultimate_apple_modNeoForge.WITHER_APPLE.get(), 1, 1, 1)));

        // ── Boss mobs — Wither handled via MobDropEventHandler (50/50 pair) ──

        // ── Ocean mobs ────────────────────────────────────────────────────────

        } else if (name.equals(rl("entities/elder_guardian"))) {
            // 50 %: weight 1 / total 2
            event.getTable().addPool(pool("uam_elder_guardian", 1, 1,
                item(ultimate_apple_modNeoForge.PRISM_APPLE.get(), 1, 1, 1)));

        } else if (name.equals(rl("entities/drowned"))) {
            // ~5 %: weight 1 / total 20
            event.getTable().addPool(pool("uam_drowned", 1, 19,
                item(ultimate_apple_modNeoForge.PRISM_APPLE.get(), 1, 1, 1)));

        // ── Jungle / Overworld passive ────────────────────────────────────────

        } else if (name.equals(rl("entities/parrot"))) {
            // ~30 %: weight 3 / total 10
            event.getTable().addPool(pool("uam_parrot", 3, 7,
                item(ultimate_apple_modNeoForge.BANANA.get(), 3, 1, 1)));

        // ── Zombie variants (Pear Apple 2.5 %) ────────────────────────────────
        // Each zombie-type mob gets its own entry so all variants are covered.

        } else if (name.equals(rl("entities/zombie"))) {
            // ~2.5 %: weight 1 / total 40 — all zombie variants
            event.getTable().addPool(pool("uam_zombie_pear", 1, 39,
                item(ultimate_apple_modNeoForge.BIRNE.get(), 1, 1, 1)));
            // ~10 % ONLY from baby zombies (pool condition filters adults out)
            event.getTable().addPool(LootPool.lootPool()
                .name("uam_baby_zombie_rotten")
                .setRolls(LootRolls.of(ModOption.MOB_DROPS))
                .when(LootItemEntityPropertyCondition.hasProperties(
                    LootContext.EntityTarget.THIS,
                    EntityPredicate.Builder.entity()
                        .flags(EntityFlagsPredicate.Builder.flags().setIsBaby(true))
                ))
                .add(LootItem.lootTableItem(ultimate_apple_modNeoForge.ROTTEN_APPLE.get())
                    .setWeight(1).apply(count(1, 1)))
                .add(EmptyLootItem.emptyItem().setWeight(9))
                .build());

        } else if (name.equals(rl("entities/husk"))) {
            event.getTable().addPool(pool("uam_husk_pear", 1, 39,
                item(ultimate_apple_modNeoForge.BIRNE.get(), 1, 1, 1)));

        } else if (name.equals(rl("entities/zombie_villager"))) {
            event.getTable().addPool(pool("uam_zombie_villager_pear", 1, 39,
                item(ultimate_apple_modNeoForge.BIRNE.get(), 1, 1, 1)));

        // ════════════════════════════════════════════════════════════════════
        // CHEST LOOT TABLES
        // ════════════════════════════════════════════════════════════════════

        // ── Overworld: dungeons / caves ──────────────────────────────────────

        } else if (name.equals(rl("chests/simple_dungeon"))) {
            event.getTable().addPool(LootPool.lootPool()
                .name("uam_dungeon")
                .setRolls(LootRolls.of(ModOption.CHEST_LOOT))
                .add(LootItem.lootTableItem(ultimate_apple_modNeoForge.IRON_APPLE.get())
                    .setWeight(3).apply(count(1, 2)))
                .add(LootItem.lootTableItem(ultimate_apple_modNeoForge.ROTTEN_APPLE.get())
                    .setWeight(2).apply(count(1, 2)))
                .add(LootItem.lootTableItem(ultimate_apple_modNeoForge.BAKED_APPLE.get())
                    .setWeight(2).apply(count(1, 2)))
                .add(EmptyLootItem.emptyItem().setWeight(13))
                .build());

        } else if (name.equals(rl("chests/abandoned_mineshaft"))) {
            event.getTable().addPool(LootPool.lootPool()
                .name("uam_mineshaft")
                .setRolls(LootRolls.of(ModOption.CHEST_LOOT))
                .add(LootItem.lootTableItem(ultimate_apple_modNeoForge.COPPER_APPLE.get())
                    .setWeight(3).apply(count(1, 2)))
                .add(LootItem.lootTableItem(ultimate_apple_modNeoForge.ROASTED_APPLE.get())
                    .setWeight(2).apply(count(1, 2)))
                .add(LootItem.lootTableItem(ultimate_apple_modNeoForge.IRON_APPLE.get())
                    .setWeight(2).apply(count(1, 1)))
                .add(EmptyLootItem.emptyItem().setWeight(13))
                .build());

        // ── Overworld: villages ──────────────────────────────────────────────

        } else if (name.equals(rl("chests/village/village_weaponsmith"))) {
            event.getTable().addPool(LootPool.lootPool()
                .name("uam_village_weaponsmith")
                .setRolls(LootRolls.of(ModOption.CHEST_LOOT))
                .add(LootItem.lootTableItem(ultimate_apple_modNeoForge.IRON_APPLE.get())
                    .setWeight(3).apply(count(1, 2)))
                .add(LootItem.lootTableItem(ultimate_apple_modNeoForge.COPPER_APPLE.get())
                    .setWeight(2).apply(count(1, 2)))
                .add(EmptyLootItem.emptyItem().setWeight(15))
                .build());

        } else if (name.equals(rl("chests/village/village_armorer"))) {
            event.getTable().addPool(LootPool.lootPool()
                .name("uam_village_armorer")
                .setRolls(LootRolls.of(ModOption.CHEST_LOOT))
                .add(LootItem.lootTableItem(ultimate_apple_modNeoForge.IRON_APPLE.get())
                    .setWeight(4).apply(count(1, 2)))
                .add(LootItem.lootTableItem(ultimate_apple_modNeoForge.DIAMOND_APPLE.get())
                    .setWeight(1).apply(count(1, 1)))
                .add(EmptyLootItem.emptyItem().setWeight(15))
                .build());

        // ── Overworld: structures ────────────────────────────────────────────

        } else if (name.equals(rl("chests/desert_pyramid"))) {
            event.getTable().addPool(LootPool.lootPool()
                .name("uam_desert_pyramid")
                .setRolls(LootRolls.of(ModOption.CHEST_LOOT))
                .add(LootItem.lootTableItem(ultimate_apple_modNeoForge.HONEY_APPLE.get())
                    .setWeight(3).apply(count(1, 2)))
                .add(LootItem.lootTableItem(ultimate_apple_modNeoForge.REDSTONE_APPLE.get())
                    .setWeight(2).apply(count(1, 1)))
                .add(LootItem.lootTableItem(ultimate_apple_modNeoForge.BAKED_APPLE.get())
                    .setWeight(2).apply(count(1, 2)))
                .add(EmptyLootItem.emptyItem().setWeight(13))
                .build());

        } else if (name.equals(rl("chests/jungle_temple"))) {
            event.getTable().addPool(LootPool.lootPool()
                .name("uam_jungle_temple")
                .setRolls(LootRolls.of(ModOption.CHEST_LOOT))
                .add(LootItem.lootTableItem(ultimate_apple_modNeoForge.ORCHARD_APPLE.get())
                    .setWeight(3).apply(count(1, 2)))
                .add(LootItem.lootTableItem(ultimate_apple_modNeoForge.ENDER_PEARL_APPLE.get())
                    .setWeight(2).apply(count(1, 1)))
                .add(LootItem.lootTableItem(ultimate_apple_modNeoForge.ECHO_APPLE.get())
                    .setWeight(2).apply(count(1, 1)))
                .add(EmptyLootItem.emptyItem().setWeight(13))
                .build());

        } else if (name.equals(rl("chests/woodland_mansion"))) {
            event.getTable().addPool(LootPool.lootPool()
                .name("uam_woodland_mansion")
                .setRolls(LootRolls.of(ModOption.CHEST_LOOT))
                .add(LootItem.lootTableItem(ultimate_apple_modNeoForge.TOTEM_APPLE.get())
                    .setWeight(2).apply(count(1, 1)))
                .add(LootItem.lootTableItem(ultimate_apple_modNeoForge.DIAMOND_APPLE.get())
                    .setWeight(2).apply(count(1, 1)))
                .add(LootItem.lootTableItem(ultimate_apple_modNeoForge.MOON_APPLE.get())
                    .setWeight(3).apply(count(1, 1)))
                .add(EmptyLootItem.emptyItem().setWeight(13))
                .build());

        } else if (name.equals(rl("chests/pillager_outpost"))) {
            event.getTable().addPool(LootPool.lootPool()
                .name("uam_pillager_outpost")
                .setRolls(LootRolls.of(ModOption.CHEST_LOOT))
                .add(LootItem.lootTableItem(ultimate_apple_modNeoForge.APPLE_BOMB.get())
                    .setWeight(3).apply(count(1, 3)))
                .add(LootItem.lootTableItem(ultimate_apple_modNeoForge.IRON_APPLE.get())
                    .setWeight(2).apply(count(1, 2)))
                .add(EmptyLootItem.emptyItem().setWeight(15))
                .build());

        // ── Overworld: ocean / coastal ───────────────────────────────────────

        } else if (name.equals(rl("chests/buried_treasure"))) {
            event.getTable().addPool(LootPool.lootPool()
                .name("uam_buried_treasure")
                .setRolls(LootRolls.of(ModOption.CHEST_LOOT))
                .add(LootItem.lootTableItem(ultimate_apple_modNeoForge.DIAMOND_APPLE.get())
                    .setWeight(2).apply(count(1, 1)))
                .add(LootItem.lootTableItem(ultimate_apple_modNeoForge.PRISM_APPLE.get())
                    .setWeight(3).apply(count(1, 2)))
                .add(EmptyLootItem.emptyItem().setWeight(5))
                .build());

        } else if (name.equals(rl("chests/shipwreck_supply"))) {
            event.getTable().addPool(LootPool.lootPool()
                .name("uam_shipwreck_supply")
                .setRolls(LootRolls.of(ModOption.CHEST_LOOT))
                .add(LootItem.lootTableItem(ultimate_apple_modNeoForge.PRISM_APPLE.get())
                    .setWeight(4).apply(count(1, 2)))
                .add(LootItem.lootTableItem(ultimate_apple_modNeoForge.BANANA.get())
                    .setWeight(3).apply(count(1, 3)))
                .add(LootItem.lootTableItem(ultimate_apple_modNeoForge.BAKED_APPLE.get())
                    .setWeight(3).apply(count(1, 2)))
                .add(EmptyLootItem.emptyItem().setWeight(10))
                .build());

        // ── Overworld: stronghold ────────────────────────────────────────────

        } else if (name.equals(rl("chests/stronghold_corridor"))) {
            event.getTable().addPool(LootPool.lootPool()
                .name("uam_stronghold_corridor")
                .setRolls(LootRolls.of(ModOption.CHEST_LOOT))
                .add(LootItem.lootTableItem(ultimate_apple_modNeoForge.EMERALD_APPLE.get())
                    .setWeight(2).apply(count(1, 1)))
                .add(LootItem.lootTableItem(ultimate_apple_modNeoForge.ENDER_PEARL_APPLE.get())
                    .setWeight(3).apply(count(1, 2)))
                .add(EmptyLootItem.emptyItem().setWeight(5))
                .build());

        } else if (name.equals(rl("chests/stronghold_library"))) {
            event.getTable().addPool(LootPool.lootPool()
                .name("uam_stronghold_library")
                .setRolls(LootRolls.of(ModOption.CHEST_LOOT))
                .add(LootItem.lootTableItem(ultimate_apple_modNeoForge.DRAGON_APPLE.get())
                    .setWeight(1).apply(count(1, 1)))
                .add(LootItem.lootTableItem(ultimate_apple_modNeoForge.LONGEVITY_APPLE.get())
                    .setWeight(2).apply(count(1, 1)))
                .add(EmptyLootItem.emptyItem().setWeight(7))
                .build());

        // ── Deep Dark: ancient city ──────────────────────────────────────────

        } else if (name.equals(rl("chests/ancient_city"))) {
            event.getTable().addPool(LootPool.lootPool()
                .name("uam_ancient_city")
                .setRolls(LootRolls.of(ModOption.CHEST_LOOT))
                .add(LootItem.lootTableItem(ultimate_apple_modNeoForge.ECHO_APPLE.get())
                    .setWeight(3).apply(count(1, 2)))
                .add(LootItem.lootTableItem(ultimate_apple_modNeoForge.VOID_APPLE.get())
                    .setWeight(2).apply(count(1, 1)))
                .add(LootItem.lootTableItem(ultimate_apple_modNeoForge.TIME_FREEZE_APPLE.get())
                    .setWeight(2).apply(count(1, 1)))
                .add(EmptyLootItem.emptyItem().setWeight(13))
                .build());

        // ── Ruined portal ────────────────────────────────────────────────────

        } else if (name.equals(rl("chests/ruined_portal"))) {
            event.getTable().addPool(LootPool.lootPool()
                .name("uam_ruined_portal")
                .setRolls(LootRolls.of(ModOption.CHEST_LOOT))
                .add(LootItem.lootTableItem(ultimate_apple_modNeoForge.BLAZE_APPLE.get())
                    .setWeight(4).apply(count(1, 2)))
                .add(LootItem.lootTableItem(ultimate_apple_modNeoForge.NETHERITE_APPLE.get())
                    .setWeight(1).apply(count(1, 1)))
                .add(EmptyLootItem.emptyItem().setWeight(15))
                .build());

        // ── Nether ───────────────────────────────────────────────────────────

        } else if (name.equals(rl("chests/nether_bridge"))) {
            event.getTable().addPool(LootPool.lootPool()
                .name("uam_nether_bridge")
                .setRolls(LootRolls.of(ModOption.CHEST_LOOT))
                .add(LootItem.lootTableItem(ultimate_apple_modNeoForge.BLAZE_APPLE.get())
                    .setWeight(4).apply(count(1, 2)))
                .add(LootItem.lootTableItem(ultimate_apple_modNeoForge.WITHER_APPLE.get())
                    .setWeight(1).apply(count(1, 1)))
                .add(EmptyLootItem.emptyItem().setWeight(5))
                .build());

        } else if (name.equals(rl("chests/bastion_treasure"))) {
            event.getTable().addPool(LootPool.lootPool()
                .name("uam_bastion_treasure")
                .setRolls(LootRolls.of(ModOption.CHEST_LOOT))
                .add(LootItem.lootTableItem(ultimate_apple_modNeoForge.NETHERITE_APPLE.get())
                    .setWeight(3).apply(count(1, 1)))
                .add(LootItem.lootTableItem(ultimate_apple_modNeoForge.DRAGON_APPLE.get())
                    .setWeight(2).apply(count(1, 1)))
                .add(LootItem.lootTableItem(ultimate_apple_modNeoForge.NETHER_STAR_APPLE.get())
                    .setWeight(1).apply(count(1, 1)))
                .add(EmptyLootItem.emptyItem().setWeight(4))
                .build());

        // ── End ──────────────────────────────────────────────────────────────

        } else if (name.equals(rl("chests/end_city_treasure"))) {
            event.getTable().addPool(LootPool.lootPool()
                .name("uam_end_city")
                .setRolls(LootRolls.of(ModOption.CHEST_LOOT))
                .add(LootItem.lootTableItem(ultimate_apple_modNeoForge.VOID_APPLE.get())
                    .setWeight(3).apply(count(1, 2)))
                .add(LootItem.lootTableItem(ultimate_apple_modNeoForge.DRAGON_APPLE.get())
                    .setWeight(2).apply(count(1, 1)))
                .add(LootItem.lootTableItem(ultimate_apple_modNeoForge.QUANTUM_APPLE.get())
                    .setWeight(2).apply(count(1, 1)))
                .add(EmptyLootItem.emptyItem().setWeight(3))
                .build());
        }

        // ── Newer apples: one extra pool each, weights are percent (sum 100) ──
        if (name.equals(rl("entities/iron_golem")))
            event.getTable().addPool(rare("uam_new_iron_golem", ModOption.MOB_DROPS, 95,
                percent(ModRegistries.MAGNET_APPLE.get(), 3), percent(ModRegistries.COMPRESSED_APPLE.get(), 2)));
        else if (name.equals(rl("entities/witch")))
            event.getTable().addPool(rare("uam_new_witch", ModOption.MOB_DROPS, 98,
                percent(ModRegistries.AMBER_APPLE.get(), 2)));
        else if (name.equals(rl("entities/magma_cube")))
            event.getTable().addPool(rare("uam_new_magma_cube", ModOption.MOB_DROPS, 98,
                percent(ModRegistries.MAGMA_APPLE.get(), 2)));
        else if (name.equals(rl("entities/evoker")))
            event.getTable().addPool(rare("uam_new_evoker", ModOption.MOB_DROPS, 90,
                percent(ModRegistries.AMBER_APPLE.get(), 10)));
        else if (name.equals(rl("entities/elder_guardian")))
            event.getTable().addPool(rare("uam_new_elder_guardian", ModOption.MOB_DROPS, 75,
                percent(ModRegistries.SPONGE_APPLE.get(), 25)));
        else if (name.equals(rl("chests/abandoned_mineshaft")))
            event.getTable().addPool(rare("uam_new_abandoned_mineshaft", ModOption.CHEST_LOOT, 90,
                percent(ModRegistries.MAGNET_APPLE.get(), 5), percent(ModRegistries.COMPRESSED_APPLE.get(), 5)));
        else if (name.equals(rl("chests/village/village_weaponsmith")))
            event.getTable().addPool(rare("uam_new_village_weaponsmith", ModOption.CHEST_LOOT, 95,
                percent(ModRegistries.COMPRESSED_APPLE.get(), 5)));
        else if (name.equals(rl("chests/village/village_toolsmith")))
            event.getTable().addPool(rare("uam_new_village_toolsmith", ModOption.CHEST_LOOT, 95,
                percent(ModRegistries.COMPRESSED_APPLE.get(), 5)));
        else if (name.equals(rl("chests/nether_bridge")))
            event.getTable().addPool(rare("uam_new_nether_bridge", ModOption.CHEST_LOOT, 95,
                percent(ModRegistries.MAGMA_APPLE.get(), 5)));
        else if (name.equals(rl("chests/jungle_temple")))
            event.getTable().addPool(rare("uam_new_jungle_temple", ModOption.CHEST_LOOT, 92,
                percent(ModRegistries.AMBER_APPLE.get(), 8)));
        else if (name.equals(rl("chests/buried_treasure")))
            event.getTable().addPool(rare("uam_new_buried_treasure", ModOption.CHEST_LOOT, 90,
                percent(ModRegistries.AMBER_APPLE.get(), 10)));
        else if (name.equals(rl("chests/shipwreck_supply")))
            event.getTable().addPool(rare("uam_new_shipwreck_supply", ModOption.CHEST_LOOT, 90,
                percent(ModRegistries.SPONGE_APPLE.get(), 10)));
        else if (name.equals(rl("chests/underwater_ruin_big")))
            event.getTable().addPool(rare("uam_new_underwater_ruin_big", ModOption.CHEST_LOOT, 90,
                percent(ModRegistries.SPONGE_APPLE.get(), 10)));
        else if (name.equals(rl("chests/underwater_ruin_small")))
            event.getTable().addPool(rare("uam_new_underwater_ruin_small", ModOption.CHEST_LOOT, 95,
                percent(ModRegistries.SPONGE_APPLE.get(), 5)));
        else if (name.equals(rl("chests/desert_pyramid")))
            event.getTable().addPool(rare("uam_new_desert_pyramid", ModOption.CHEST_LOOT, 997,
                percent(ModRegistries.RAINBOW_APPLE.get(), 3)));
        else if (name.equals(rl("chests/bastion_treasure")))
            event.getTable().addPool(rare("uam_new_bastion_treasure", ModOption.CHEST_LOOT, 945,
                percent(ModRegistries.MAGMA_APPLE.get(), 50), percent(ModRegistries.RAINBOW_APPLE.get(), 5)));
        else if (name.equals(rl("chests/end_city_treasure")))
            event.getTable().addPool(rare("uam_new_end_city_treasure", ModOption.CHEST_LOOT, 975,
                percent(ModRegistries.BLACK_HOLE_APPLE.get(), 20), percent(ModRegistries.RAINBOW_APPLE.get(), 5)));
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    /** Minecraft-namespace ResourceLocation for a loot-table path. */
    private static ResourceLocation rl(String path) {
        return new ResourceLocation("minecraft", path);
    }

    /** Shorthand: SetItemCountFunction with a uniform random count. */
    private static SetItemCountFunction.Builder count(int min, int max) {
        return SetItemCountFunction.setCount(UniformGenerator.between(min, max));
    }

    /**
     * Builds a simple 1-roll loot pool with one item entry and one empty entry.
     *
     * @param name        pool identifier
     * @param itemWeight  weight of the item (controls drop chance)
     * @param emptyWeight weight of the empty entry (controls miss chance)
     * @param itemEntry   the LootItem builder (pre-configured with count)
     */
    private static LootPool pool(String name, int itemWeight, int emptyWeight,
                                 LootItem.Builder<?> itemEntry) {
        return LootPool.lootPool()
            .name(name)
            .setRolls(LootRolls.of(ModOption.MOB_DROPS))
            .add(itemEntry.setWeight(itemWeight))
            .add(EmptyLootItem.emptyItem().setWeight(emptyWeight))
            .build();
    }

    /** Pool of the newer apples: the weights add up to 100 (percent) or 1000 (tenths of a percent). */
    private static LootPool rare(String name, ModOption setting, int emptyWeight, LootItem.Builder<?>... entries) {
        LootPool.Builder pool = LootPool.lootPool().name(name).setRolls(LootRolls.of(setting));
        for (LootItem.Builder<?> entry : entries) pool.add(entry);
        return pool.add(EmptyLootItem.emptyItem().setWeight(emptyWeight)).build();
    }

    private static LootItem.Builder<?> percent(net.minecraft.world.item.Item item, int percent) {
        return LootItem.lootTableItem(item).setWeight(percent);
    }

    /**
     * Shorthand for a LootItem with a fixed count range.
     *
     * @param item   the item to drop
     * @param weight weight (ignored here — set by caller via {@link #pool})
     * @param min    minimum count
     * @param max    maximum count
     */
    private static LootItem.Builder<?> item(net.minecraft.world.item.Item item,
                                             int weight, int min, int max) {
        return LootItem.lootTableItem(item).apply(count(min, max));
    }
}
