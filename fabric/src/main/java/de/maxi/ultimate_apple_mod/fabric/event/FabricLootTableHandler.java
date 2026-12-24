package de.maxi.ultimate_apple_mod.fabric.event;

import de.maxi.ultimate_apple_mod.event.LootRolls;
import de.maxi.ultimate_apple_mod.config.ModOption;
import de.maxi.ultimate_apple_mod.ModRegistries;
import net.fabricmc.fabric.api.loot.v1.event.LootTableLoadingCallback;
import net.minecraft.advancements.critereon.EntityFlagsPredicate;
import net.minecraft.advancements.critereon.EntityPredicate;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.entries.EmptyLootItem;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.functions.SetItemCountFunction;
import net.minecraft.world.level.storage.loot.predicates.LootItemEntityPropertyCondition;
import net.minecraft.world.level.storage.loot.RandomValueBounds;

public class FabricLootTableHandler {

    public static void register() {
        LootTableLoadingCallback.EVENT.register((resourceManager, lootManager, id, tableBuilder, setter) -> {

            // ── Entity drops ───────────────────────────────────────────────────
            if (id.equals(rl("entities/blaze")))
                tableBuilder.withPool(pool("uam_blaze", 1, 3, item(ModRegistries.BLAZE_APPLE.get(), 1, 1)));
            else if (id.equals(rl("entities/enderman")))
                tableBuilder.withPool(pool("uam_enderman", 1, 3, item(ModRegistries.ENDER_PEARL_APPLE.get(), 1, 1)));
            else if (id.equals(rl("entities/skeleton")))
                tableBuilder.withPool(pool("uam_skeleton", 2, 23, item(ModRegistries.IRON_APPLE.get(), 1, 1)));
            else if (id.equals(rl("entities/creeper")))
                tableBuilder.withPool(pool("uam_creeper", 3, 17, item(ModRegistries.DIRT_APPLE.get(), 1, 1)));
            else if (id.equals(rl("entities/witch")))
                tableBuilder.withPool(pool("uam_witch", 3, 22, item(ModRegistries.HONEY_APPLE.get(), 1, 1)));
            else if (id.equals(rl("entities/phantom")))
                tableBuilder.withPool(pool("uam_phantom", 1, 9, item(ModRegistries.MOON_APPLE.get(), 1, 1)));
            else if (id.equals(rl("entities/iron_golem")))
                tableBuilder.withPool(pool("uam_iron_golem", 1, 4, item(ModRegistries.IRON_APPLE.get(), 1, 1)));
            else if (id.equals(rl("entities/pillager")))
                tableBuilder.withPool(pool("uam_pillager", 1, 19, item(ModRegistries.APPLE_BOMB.get(), 1, 1)));
            else if (id.equals(rl("entities/shulker")))
                tableBuilder.withPool(pool("uam_shulker", 2, 23, item(ModRegistries.VOID_APPLE.get(), 1, 1)));
            else if (id.equals(rl("entities/wither_skeleton")))
                tableBuilder.withPool(pool("uam_wither_skeleton", 1, 14, item(ModRegistries.WITHER_APPLE.get(), 1, 1)));
            else if (id.equals(rl("entities/elder_guardian")))
                tableBuilder.withPool(pool("uam_elder_guardian", 1, 1, item(ModRegistries.PRISM_APPLE.get(), 1, 1)));
            else if (id.equals(rl("entities/drowned")))
                tableBuilder.withPool(pool("uam_drowned", 1, 19, item(ModRegistries.PRISM_APPLE.get(), 1, 1)));
            else if (id.equals(rl("entities/parrot")))
                tableBuilder.withPool(pool("uam_parrot", 3, 7, item(ModRegistries.BANANA.get(), 1, 1)));
            else if (id.equals(rl("entities/zombie"))) {
                tableBuilder.withPool(pool("uam_zombie_pear", 1, 39, item(ModRegistries.BIRNE.get(), 1, 1)));
                tableBuilder.withPool(LootPool.lootPool()
                    .setRolls(LootRolls.of(ModOption.MOB_DROPS))
                    .when(LootItemEntityPropertyCondition.hasProperties(
                        LootContext.EntityTarget.THIS,
                        EntityPredicate.Builder.entity()
                            .flags(EntityFlagsPredicate.Builder.flags().setIsBaby(true).build())))
                    .add(LootItem.lootTableItem(ModRegistries.ROTTEN_APPLE.get()).setWeight(1).apply(count(1, 1)))
                    .add(EmptyLootItem.emptyItem().setWeight(9))
                    .build());
            }
            else if (id.equals(rl("entities/husk")))
                tableBuilder.withPool(pool("uam_husk_pear", 1, 39, item(ModRegistries.BIRNE.get(), 1, 1)));
            else if (id.equals(rl("entities/zombie_villager")))
                tableBuilder.withPool(pool("uam_zombie_villager_pear", 1, 39, item(ModRegistries.BIRNE.get(), 1, 1)));
            // evoker vanilla totem drop: handled in FabricMobDropHandler; pool suppression not supported in 1.20.1

            // ── Chest loot tables ──────────────────────────────────────────────
            else if (id.equals(rl("chests/simple_dungeon")))
                tableBuilder.withPool(LootPool.lootPool().setRolls(LootRolls.of(ModOption.CHEST_LOOT))
                    .add(LootItem.lootTableItem(ModRegistries.IRON_APPLE.get()).setWeight(3).apply(count(1, 2)))
                    .add(LootItem.lootTableItem(ModRegistries.ROTTEN_APPLE.get()).setWeight(2).apply(count(1, 2)))
                    .add(LootItem.lootTableItem(ModRegistries.BAKED_APPLE.get()).setWeight(2).apply(count(1, 2)))
                    .add(EmptyLootItem.emptyItem().setWeight(13))
                    .build());
            else if (id.equals(rl("chests/abandoned_mineshaft")))
                tableBuilder.withPool(LootPool.lootPool().setRolls(LootRolls.of(ModOption.CHEST_LOOT))
                    .add(LootItem.lootTableItem(ModRegistries.COPPER_APPLE.get()).setWeight(3).apply(count(1, 2)))
                    .add(LootItem.lootTableItem(ModRegistries.ROASTED_APPLE.get()).setWeight(2).apply(count(1, 2)))
                    .add(LootItem.lootTableItem(ModRegistries.IRON_APPLE.get()).setWeight(2).apply(count(1, 1)))
                    .add(EmptyLootItem.emptyItem().setWeight(13))
                    .build());
            else if (id.equals(rl("chests/village/village_weaponsmith")))
                tableBuilder.withPool(LootPool.lootPool().setRolls(LootRolls.of(ModOption.CHEST_LOOT))
                    .add(LootItem.lootTableItem(ModRegistries.IRON_APPLE.get()).setWeight(3).apply(count(1, 2)))
                    .add(LootItem.lootTableItem(ModRegistries.COPPER_APPLE.get()).setWeight(2).apply(count(1, 2)))
                    .add(EmptyLootItem.emptyItem().setWeight(15))
                    .build());
            else if (id.equals(rl("chests/village/village_armorer")))
                tableBuilder.withPool(LootPool.lootPool().setRolls(LootRolls.of(ModOption.CHEST_LOOT))
                    .add(LootItem.lootTableItem(ModRegistries.IRON_APPLE.get()).setWeight(4).apply(count(1, 2)))
                    .add(LootItem.lootTableItem(ModRegistries.DIAMOND_APPLE.get()).setWeight(1).apply(count(1, 1)))
                    .add(EmptyLootItem.emptyItem().setWeight(15))
                    .build());
            else if (id.equals(rl("chests/desert_pyramid")))
                tableBuilder.withPool(LootPool.lootPool().setRolls(LootRolls.of(ModOption.CHEST_LOOT))
                    .add(LootItem.lootTableItem(ModRegistries.HONEY_APPLE.get()).setWeight(3).apply(count(1, 2)))
                    .add(LootItem.lootTableItem(ModRegistries.REDSTONE_APPLE.get()).setWeight(2).apply(count(1, 1)))
                    .add(LootItem.lootTableItem(ModRegistries.BAKED_APPLE.get()).setWeight(2).apply(count(1, 2)))
                    .add(EmptyLootItem.emptyItem().setWeight(13))
                    .build());
            else if (id.equals(rl("chests/jungle_temple")))
                tableBuilder.withPool(LootPool.lootPool().setRolls(LootRolls.of(ModOption.CHEST_LOOT))
                    .add(LootItem.lootTableItem(ModRegistries.ORCHARD_APPLE.get()).setWeight(3).apply(count(1, 2)))
                    .add(LootItem.lootTableItem(ModRegistries.ENDER_PEARL_APPLE.get()).setWeight(2).apply(count(1, 1)))
                    .add(LootItem.lootTableItem(ModRegistries.ECHO_APPLE.get()).setWeight(2).apply(count(1, 1)))
                    .add(EmptyLootItem.emptyItem().setWeight(13))
                    .build());
            else if (id.equals(rl("chests/woodland_mansion")))
                tableBuilder.withPool(LootPool.lootPool().setRolls(LootRolls.of(ModOption.CHEST_LOOT))
                    .add(LootItem.lootTableItem(ModRegistries.TOTEM_APPLE.get()).setWeight(2).apply(count(1, 1)))
                    .add(LootItem.lootTableItem(ModRegistries.DIAMOND_APPLE.get()).setWeight(2).apply(count(1, 1)))
                    .add(LootItem.lootTableItem(ModRegistries.MOON_APPLE.get()).setWeight(3).apply(count(1, 1)))
                    .add(EmptyLootItem.emptyItem().setWeight(13))
                    .build());
            else if (id.equals(rl("chests/pillager_outpost")))
                tableBuilder.withPool(LootPool.lootPool().setRolls(LootRolls.of(ModOption.CHEST_LOOT))
                    .add(LootItem.lootTableItem(ModRegistries.APPLE_BOMB.get()).setWeight(3).apply(count(1, 3)))
                    .add(LootItem.lootTableItem(ModRegistries.IRON_APPLE.get()).setWeight(2).apply(count(1, 2)))
                    .add(EmptyLootItem.emptyItem().setWeight(15))
                    .build());
            else if (id.equals(rl("chests/buried_treasure")))
                tableBuilder.withPool(LootPool.lootPool().setRolls(LootRolls.of(ModOption.CHEST_LOOT))
                    .add(LootItem.lootTableItem(ModRegistries.DIAMOND_APPLE.get()).setWeight(1).apply(count(1, 1)))
                    .add(LootItem.lootTableItem(ModRegistries.PRISM_APPLE.get()).setWeight(1).apply(count(1, 1)))
                    .add(EmptyLootItem.emptyItem().setWeight(2))
                    .build());
            else if (id.equals(rl("chests/shipwreck_supply")))
                tableBuilder.withPool(LootPool.lootPool().setRolls(LootRolls.of(ModOption.CHEST_LOOT))
                    .add(LootItem.lootTableItem(ModRegistries.PRISM_APPLE.get()).setWeight(2).apply(count(1, 1)))
                    .add(LootItem.lootTableItem(ModRegistries.BANANA.get()).setWeight(2).apply(count(1, 2)))
                    .add(LootItem.lootTableItem(ModRegistries.BAKED_APPLE.get()).setWeight(2).apply(count(1, 2)))
                    .add(EmptyLootItem.emptyItem().setWeight(4))
                    .build());
            else if (id.equals(rl("chests/stronghold_corridor")))
                tableBuilder.withPool(LootPool.lootPool().setRolls(LootRolls.of(ModOption.CHEST_LOOT))
                    .add(LootItem.lootTableItem(ModRegistries.EMERALD_APPLE.get()).setWeight(3).apply(count(1, 1)))
                    .add(LootItem.lootTableItem(ModRegistries.ENDER_PEARL_APPLE.get()).setWeight(2).apply(count(1, 1)))
                    .add(EmptyLootItem.emptyItem().setWeight(10))
                    .build());
            else if (id.equals(rl("chests/stronghold_library")))
                tableBuilder.withPool(LootPool.lootPool().setRolls(LootRolls.of(ModOption.CHEST_LOOT))
                    .add(LootItem.lootTableItem(ModRegistries.DRAGON_APPLE.get()).setWeight(2).apply(count(1, 1)))
                    .add(LootItem.lootTableItem(ModRegistries.LONGEVITY_APPLE.get()).setWeight(3).apply(count(1, 1)))
                    .add(EmptyLootItem.emptyItem().setWeight(12))
                    .build());
            else if (id.equals(rl("chests/stronghold_crossing")))
                tableBuilder.withPool(LootPool.lootPool().setRolls(LootRolls.of(ModOption.CHEST_LOOT))
                    .add(LootItem.lootTableItem(ModRegistries.ECHO_APPLE.get()).setWeight(3).apply(count(1, 1)))
                    .add(LootItem.lootTableItem(ModRegistries.VOID_APPLE.get()).setWeight(2).apply(count(1, 1)))
                    .add(LootItem.lootTableItem(ModRegistries.TIME_FREEZE_APPLE.get()).setWeight(2).apply(count(1, 1)))
                    .add(EmptyLootItem.emptyItem().setWeight(13))
                    .build());
            else if (id.equals(rl("chests/ruined_portal")))
                tableBuilder.withPool(LootPool.lootPool().setRolls(LootRolls.of(ModOption.CHEST_LOOT))
                    .add(LootItem.lootTableItem(ModRegistries.BLAZE_APPLE.get()).setWeight(4).apply(count(1, 2)))
                    .add(LootItem.lootTableItem(ModRegistries.NETHERITE_APPLE.get()).setWeight(1).apply(count(1, 1)))
                    .add(EmptyLootItem.emptyItem().setWeight(15))
                    .build());
            else if (id.equals(rl("chests/nether_bridge")))
                tableBuilder.withPool(LootPool.lootPool().setRolls(LootRolls.of(ModOption.CHEST_LOOT))
                    .add(LootItem.lootTableItem(ModRegistries.BLAZE_APPLE.get()).setWeight(1).apply(count(1, 2)))
                    .add(LootItem.lootTableItem(ModRegistries.WITHER_APPLE.get()).setWeight(1).apply(count(1, 1)))
                    .add(EmptyLootItem.emptyItem().setWeight(2))
                    .build());
            else if (id.equals(rl("chests/bastion_treasure")))
                tableBuilder.withPool(LootPool.lootPool().setRolls(LootRolls.of(ModOption.CHEST_LOOT))
                    .add(LootItem.lootTableItem(ModRegistries.NETHERITE_APPLE.get()).setWeight(3).apply(count(1, 1)))
                    .add(LootItem.lootTableItem(ModRegistries.DRAGON_APPLE.get()).setWeight(2).apply(count(1, 1)))
                    .add(LootItem.lootTableItem(ModRegistries.NETHER_STAR_APPLE.get()).setWeight(1).apply(count(1, 1)))
                    .add(EmptyLootItem.emptyItem().setWeight(4))
                    .build());
            else if (id.equals(rl("chests/end_city_treasure")))
                tableBuilder.withPool(LootPool.lootPool().setRolls(LootRolls.of(ModOption.CHEST_LOOT))
                    .add(LootItem.lootTableItem(ModRegistries.VOID_APPLE.get()).setWeight(3).apply(count(1, 2)))
                    .add(LootItem.lootTableItem(ModRegistries.DRAGON_APPLE.get()).setWeight(2).apply(count(1, 1)))
                    .add(LootItem.lootTableItem(ModRegistries.QUANTUM_APPLE.get()).setWeight(2).apply(count(1, 1)))
                    .add(EmptyLootItem.emptyItem().setWeight(3))
                    .build());

            // ── Newer apples: one extra pool each, weights are percent (sum 100) ──
            if (id.equals(rl("entities/iron_golem")))
                tableBuilder.pool(rare("uam_new_iron_golem", ModOption.MOB_DROPS, 95,
                    percent(ModRegistries.MAGNET_APPLE.get(), 3), percent(ModRegistries.COMPRESSED_APPLE.get(), 2)));
            else if (id.equals(rl("entities/witch")))
                tableBuilder.pool(rare("uam_new_witch", ModOption.MOB_DROPS, 98,
                    percent(ModRegistries.AMBER_APPLE.get(), 2)));
            else if (id.equals(rl("entities/magma_cube")))
                tableBuilder.pool(rare("uam_new_magma_cube", ModOption.MOB_DROPS, 98,
                    percent(ModRegistries.MAGMA_APPLE.get(), 2)));
            else if (id.equals(rl("entities/evoker")))
                tableBuilder.pool(rare("uam_new_evoker", ModOption.MOB_DROPS, 90,
                    percent(ModRegistries.AMBER_APPLE.get(), 10)));
            else if (id.equals(rl("entities/elder_guardian")))
                tableBuilder.pool(rare("uam_new_elder_guardian", ModOption.MOB_DROPS, 75,
                    percent(ModRegistries.SPONGE_APPLE.get(), 25)));
            else if (id.equals(rl("chests/abandoned_mineshaft")))
                tableBuilder.pool(rare("uam_new_abandoned_mineshaft", ModOption.CHEST_LOOT, 90,
                    percent(ModRegistries.MAGNET_APPLE.get(), 5), percent(ModRegistries.COMPRESSED_APPLE.get(), 5)));
            else if (id.equals(rl("chests/village/village_weaponsmith")))
                tableBuilder.pool(rare("uam_new_village_weaponsmith", ModOption.CHEST_LOOT, 95,
                    percent(ModRegistries.COMPRESSED_APPLE.get(), 5)));
            else if (id.equals(rl("chests/village/village_toolsmith")))
                tableBuilder.pool(rare("uam_new_village_toolsmith", ModOption.CHEST_LOOT, 95,
                    percent(ModRegistries.COMPRESSED_APPLE.get(), 5)));
            else if (id.equals(rl("chests/nether_bridge")))
                tableBuilder.pool(rare("uam_new_nether_bridge", ModOption.CHEST_LOOT, 95,
                    percent(ModRegistries.MAGMA_APPLE.get(), 5)));
            else if (id.equals(rl("chests/jungle_temple")))
                tableBuilder.pool(rare("uam_new_jungle_temple", ModOption.CHEST_LOOT, 92,
                    percent(ModRegistries.AMBER_APPLE.get(), 8)));
            else if (id.equals(rl("chests/buried_treasure")))
                tableBuilder.pool(rare("uam_new_buried_treasure", ModOption.CHEST_LOOT, 90,
                    percent(ModRegistries.AMBER_APPLE.get(), 10)));
            else if (id.equals(rl("chests/shipwreck_supply")))
                tableBuilder.pool(rare("uam_new_shipwreck_supply", ModOption.CHEST_LOOT, 90,
                    percent(ModRegistries.SPONGE_APPLE.get(), 10)));
            else if (id.equals(rl("chests/underwater_ruin_big")))
                tableBuilder.pool(rare("uam_new_underwater_ruin_big", ModOption.CHEST_LOOT, 90,
                    percent(ModRegistries.SPONGE_APPLE.get(), 10)));
            else if (id.equals(rl("chests/underwater_ruin_small")))
                tableBuilder.pool(rare("uam_new_underwater_ruin_small", ModOption.CHEST_LOOT, 95,
                    percent(ModRegistries.SPONGE_APPLE.get(), 5)));
            else if (id.equals(rl("chests/desert_pyramid")))
                tableBuilder.pool(rare("uam_new_desert_pyramid", ModOption.CHEST_LOOT, 997,
                    percent(ModRegistries.RAINBOW_APPLE.get(), 3)));
            else if (id.equals(rl("chests/bastion_treasure")))
                tableBuilder.pool(rare("uam_new_bastion_treasure", ModOption.CHEST_LOOT, 945,
                    percent(ModRegistries.MAGMA_APPLE.get(), 50), percent(ModRegistries.RAINBOW_APPLE.get(), 5)));
            else if (id.equals(rl("chests/end_city_treasure")))
                tableBuilder.pool(rare("uam_new_end_city_treasure", ModOption.CHEST_LOOT, 975,
                    percent(ModRegistries.BLACK_HOLE_APPLE.get(), 20), percent(ModRegistries.RAINBOW_APPLE.get(), 5)));
        });
    }

    private static ResourceLocation rl(String path) { return new ResourceLocation("minecraft", path); }

    private static SetItemCountFunction.Builder count(int min, int max) {
        return SetItemCountFunction.setCount(RandomValueBounds.between(min, max));
    }

    private static LootPool pool(String name, int itemWeight, int emptyWeight, LootItem.Builder<?> entry) {
        return LootPool.lootPool().setRolls(LootRolls.of(ModOption.MOB_DROPS))
            .add(entry.setWeight(itemWeight))
            .add(EmptyLootItem.emptyItem().setWeight(emptyWeight))
            .build();
    }

    /** Pool of the newer apples: the weights add up to 100 (percent) or 1000 (tenths of a percent). */
    private static LootPool.Builder rare(String name, ModOption setting, int emptyWeight, LootItem.Builder<?>... entries) {
        LootPool.Builder pool = LootPool.lootPool().setRolls(LootRolls.of(setting));
        for (LootItem.Builder<?> entry : entries) pool.add(entry);
        return pool.add(EmptyLootItem.emptyItem().setWeight(emptyWeight));
    }

    private static LootItem.Builder<?> percent(net.minecraft.world.item.Item item, int percent) {
        return LootItem.lootTableItem(item).setWeight(percent);
    }

    private static LootItem.Builder<?> item(net.minecraft.world.item.Item item, int min, int max) {
        return LootItem.lootTableItem(item).apply(count(min, max));
    }
}
