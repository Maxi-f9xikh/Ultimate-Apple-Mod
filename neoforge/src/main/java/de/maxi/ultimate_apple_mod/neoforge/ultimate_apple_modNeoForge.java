package de.maxi.ultimate_apple_mod.neoforge;

import de.maxi.ultimate_apple_mod.effect.AirBubbleEffect;
import de.maxi.ultimate_apple_mod.effect.MagmaWalkerEffect;
import de.maxi.ultimate_apple_mod.effect.AmberProtectionEffect;
import de.maxi.ultimate_apple_mod.effect.CurseOfRotten;
import de.maxi.ultimate_apple_mod.effect.LifestealEffect;
import de.maxi.ultimate_apple_mod.effect.MoonGravityEffect;
import de.maxi.ultimate_apple_mod.effect.MagnetEffect;
import de.maxi.ultimate_apple_mod.effect.TimeFreezeEffect;
import de.maxi.ultimate_apple_mod.effect.TotemProtectionEffect;
import de.maxi.ultimate_apple_mod.item.LapislazuliAppleItem;
import de.maxi.ultimate_apple_mod.item.PrismAppleItem;
import de.maxi.ultimate_apple_mod.item.QuantumAppleItem;
import de.maxi.ultimate_apple_mod.item.RainbowAppleItem;
import de.maxi.ultimate_apple_mod.item.TotemAppleItem;
import de.maxi.ultimate_apple_mod.item.VoidAppleItem;
import de.maxi.ultimate_apple_mod.ModRegistries;
import de.maxi.ultimate_apple_mod.block.MixerMenu;
import de.maxi.ultimate_apple_mod.block.PuddleBlockEntity;
import de.maxi.ultimate_apple_mod.neoforge.block.MixerBlockEntity;
import de.maxi.ultimate_apple_mod.neoforge.block.ModBlocks;
import de.maxi.ultimate_apple_mod.neoforge.network.NetworkHandler;
import de.maxi.ultimate_apple_mod.item.AmberAppleItem;
import de.maxi.ultimate_apple_mod.item.AmberEntity;
import de.maxi.ultimate_apple_mod.item.AppleCoreItem;
import de.maxi.ultimate_apple_mod.item.CompressedAppleItem;
import de.maxi.ultimate_apple_mod.item.AppleBombEntity;
import de.maxi.ultimate_apple_mod.item.AppleBombItem;
import de.maxi.ultimate_apple_mod.item.BlackHoleAppleItem;
import de.maxi.ultimate_apple_mod.item.BlackHoleEntity;
import de.maxi.ultimate_apple_mod.item.CoalAppleItem;
import de.maxi.ultimate_apple_mod.item.CopperAppleItem;
import de.maxi.ultimate_apple_mod.item.NuclearAppleEntity;
import de.maxi.ultimate_apple_mod.item.NuclearAppleItem;
import de.maxi.ultimate_apple_mod.item.TntAppleEntity;
import de.maxi.ultimate_apple_mod.item.TntAppleItem;
import de.maxi.ultimate_apple_mod.item.ShakeBombEntity;
import de.maxi.ultimate_apple_mod.item.CupItem;
import de.maxi.ultimate_apple_mod.item.EchoAppleItem;
import de.maxi.ultimate_apple_mod.item.EnderPearlAppleItem;
import de.maxi.ultimate_apple_mod.item.DragonAppleItem;
import de.maxi.ultimate_apple_mod.item.HoneyAppleItem;
import de.maxi.ultimate_apple_mod.item.OrchardCallerItem;
import de.maxi.ultimate_apple_mod.item.RewindAppleItem;
import de.maxi.ultimate_apple_mod.item.BananaItem;
import de.maxi.ultimate_apple_mod.item.ShakeBookItem;
import de.maxi.ultimate_apple_mod.item.ShakeItem;
import de.maxi.ultimate_apple_mod.item.WitherAppleItem;
import de.maxi.ultimate_apple_mod.ultimate_apple_mod;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.items.wrapper.SidedInvWrapper;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraft.world.level.block.ComposterBlock;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.DeferredHolder;

@Mod(ultimate_apple_mod.MOD_ID)
public final class ultimate_apple_modNeoForge {

    public static final DeferredRegister<Item> ITEMS =
        DeferredRegister.create(Registries.ITEM, ultimate_apple_mod.MOD_ID);

    public static final DeferredRegister<MobEffect> EFFECTS =
        DeferredRegister.create(Registries.MOB_EFFECT, ultimate_apple_mod.MOD_ID);

    public static final DeferredRegister<EntityType<?>> ENTITY_TYPES =
        DeferredRegister.create(Registries.ENTITY_TYPE, ultimate_apple_mod.MOD_ID);

    public static final DeferredRegister<CreativeModeTab> TABS =
        DeferredRegister.create(Registries.CREATIVE_MODE_TAB, ultimate_apple_mod.MOD_ID);

    public static final DeferredRegister<MenuType<?>> MENUS =
        DeferredRegister.create(Registries.MENU, ultimate_apple_mod.MOD_ID);

    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
        DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, ultimate_apple_mod.MOD_ID);

    // ── Effects ──────────────────────────────────────────────────────────────

    public static final DeferredHolder<MobEffect, MobEffect> CURSE_OF_ROTTEN =
        EFFECTS.register("curse_of_rotten", CurseOfRotten::new);

    public static final DeferredHolder<MobEffect, MobEffect> MOON_GRAVITY_EFFECT =
        EFFECTS.register("moon_gravity", MoonGravityEffect::new);

    public static final DeferredHolder<MobEffect, MobEffect> LIFESTEAL_EFFECT =
        EFFECTS.register("lifesteal", LifestealEffect::new);

    public static final DeferredHolder<MobEffect, MobEffect> TOTEM_PROTECTION_EFFECT =
        EFFECTS.register("totem_protection", TotemProtectionEffect::new);

    public static final DeferredHolder<MobEffect, MobEffect> TIME_FREEZE_EFFECT =
        EFFECTS.register("time_freeze", TimeFreezeEffect::new);

    public static final DeferredHolder<MobEffect, MobEffect> MAGNET_EFFECT =
        EFFECTS.register("magnet", MagnetEffect::new);

    public static final DeferredHolder<MobEffect, MobEffect> AMBER_PROTECTION_EFFECT =
        EFFECTS.register("amber_protection", AmberProtectionEffect::new);

    // ── Menu Types ────────────────────────────────────────────────────────────

    public static final DeferredHolder<MenuType<?>, MenuType<MixerMenu>> MIXER_MENU_TYPE =
        MENUS.register("mixer", () -> IMenuTypeExtension.create(MixerMenu::new));

    // ── Block Entity Types ────────────────────────────────────────────────────

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<MixerBlockEntity>> MIXER_BLOCK_ENTITY =
        BLOCK_ENTITIES.register("mixer", () -> BlockEntityType.Builder
            .of(MixerBlockEntity::new, ModBlocks.MIXER.get())
            .build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<PuddleBlockEntity>> PUDDLE_BLOCK_ENTITY =
        BLOCK_ENTITIES.register("puddle", () -> BlockEntityType.Builder
            .of(PuddleBlockEntity::new, ModBlocks.PUDDLE.get())
            .build(null));

    // ── Entity Types ─────────────────────────────────────────────────────────

    public static final DeferredHolder<EntityType<?>, EntityType<AppleBombEntity>> APPLE_BOMB_ENTITY =
        ENTITY_TYPES.register("apple_bomb",
            () -> EntityType.Builder.<AppleBombEntity>of(AppleBombEntity::new, MobCategory.MISC)
                .sized(0.25f, 0.25f)
                .clientTrackingRange(4)
                .build("apple_bomb"));

    public static final DeferredHolder<EntityType<?>, EntityType<ShakeBombEntity>> SHAKE_BOMB_ENTITY =
        ENTITY_TYPES.register("shake_bomb",
            () -> EntityType.Builder.<ShakeBombEntity>of(ShakeBombEntity::new, MobCategory.MISC)
                .sized(0.25f, 0.25f)
                .clientTrackingRange(4)
                .build("shake_bomb"));

    public static final DeferredHolder<EntityType<?>, EntityType<TntAppleEntity>> TNT_APPLE_ENTITY =
        ENTITY_TYPES.register("tnt_apple",
            () -> EntityType.Builder.<TntAppleEntity>of(TntAppleEntity::new, MobCategory.MISC)
                .sized(0.25f, 0.25f)
                .clientTrackingRange(4)
                .build("tnt_apple"));

    public static final DeferredHolder<EntityType<?>, EntityType<AmberEntity>> AMBER_ENTITY =
        ENTITY_TYPES.register("amber",
            () -> EntityType.Builder.<AmberEntity>of(AmberEntity::new, MobCategory.MISC)
                .sized(0.95f, 1.35f).fireImmune().clientTrackingRange(16).updateInterval(20)
                .build("amber"));

    public static final DeferredHolder<EntityType<?>, EntityType<NuclearAppleEntity>> NUCLEAR_APPLE_ENTITY =
        ENTITY_TYPES.register("nuclear_apple",
            () -> EntityType.Builder.<NuclearAppleEntity>of(NuclearAppleEntity::new, MobCategory.MISC)
                .sized(0.25f, 0.25f)
                .clientTrackingRange(8)
                .build("nuclear_apple"));

    // ── Existing Items (with effects added) ──────────────────────────────────

    public static final DeferredHolder<Item, Item> DIAMOND_APPLE = ITEMS.register("diamond_apple", () ->
        new Item(new Item.Properties()
            .food(new FoodProperties.Builder()
                .nutrition(8).saturationMod(0.9f).alwaysEat()
                .effect(() -> new MobEffectInstance(MobEffects.HEALTH_BOOST,      20 * 60, 2), 1.0f) // Health Boost III, 60s
                .effect(() -> new MobEffectInstance(MobEffects.REGENERATION,      20 * 20, 1), 1.0f) // Regen II, 20s
                .effect(() -> new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 20 * 30, 1), 1.0f) // Resistance II, 30s
                .effect(() -> new MobEffectInstance(MobEffects.ABSORPTION,        20 * 60, 0), 1.0f) // Absorption I, 60s
                .build())
            .stacksTo(64)));

    public static final DeferredHolder<Item, Item> LAPISLAZULI_APPLE =
        ITEMS.register("lapislazuli_apple", LapislazuliAppleItem::new);

    public static final DeferredHolder<Item, Item> EMERALD_APPLE = ITEMS.register("emerald_apple", () ->
        new Item(new Item.Properties()
            .food(new FoodProperties.Builder()
                .nutrition(8).saturationMod(0.9f).alwaysEat()
                .effect(() -> new MobEffectInstance(MobEffects.LUCK, 20 * 60, 1), 1.0f)
                .effect(() -> new MobEffectInstance(MobEffects.NIGHT_VISION, 20 * 30, 0), 1.0f)
                .build())
            .stacksTo(64)));

    public static final DeferredHolder<Item, Item> REDSTONE_APPLE = ITEMS.register("redstone_apple", () ->
        new Item(new Item.Properties()
            .food(new FoodProperties.Builder()
                .nutrition(8).saturationMod(0.9f).alwaysEat()
                .effect(() -> new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 20 * 20, 2), 1.0f) // Speed III, 20s
                .effect(() -> new MobEffectInstance(MobEffects.DIG_SPEED,      20 * 20, 2), 1.0f) // Haste III, 20s
                .effect(() -> new MobEffectInstance(MobEffects.GLOWING,        20 * 20, 0), 1.0f) // Glowing, 20s
                .effect(() -> new MobEffectInstance(MobEffects.DAMAGE_BOOST,   20 * 15, 0), 1.0f) // Strength I, 15s
                .build())
            .stacksTo(64)));

    public static final DeferredHolder<Item, Item> NETHERITE_APPLE = ITEMS.register("netherite_apple", () ->
        new Item(new Item.Properties()
            .fireResistant()   // does not burn in lava, like netherite tools
            .food(new FoodProperties.Builder()
                .nutrition(10).saturationMod(1.0f).alwaysEat()
                // Near-godlike defensive stats befitting the cost of 1 Netherite Ingot
                .effect(() -> new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 20 * 120, 2), 1.0f) // Resistance III, 2 min
                .effect(() -> new MobEffectInstance(MobEffects.FIRE_RESISTANCE,   20 * 120, 0), 1.0f) // Fire Resistance, 2 min
                .effect(() -> new MobEffectInstance(MobEffects.HEALTH_BOOST,      20 * 120, 3), 1.0f) // Health Boost IV, 2 min
                .effect(() -> new MobEffectInstance(MobEffects.REGENERATION,      20 *  30, 2), 1.0f) // Regen III, 30s
                .effect(() -> new MobEffectInstance(MobEffects.DAMAGE_BOOST,      20 *  30, 1), 1.0f) // Strength II, 30s
                .effect(() -> new MobEffectInstance(MobEffects.ABSORPTION,        20 * 120, 2), 1.0f) // Absorption III, 2 min
                .build())
            .stacksTo(64)));

    public static final DeferredHolder<Item, Item> IRON_APPLE = ITEMS.register("iron_apple", () ->
        new Item(new Item.Properties()
            .food(new FoodProperties.Builder()
                .nutrition(6).saturationMod(0.7f).alwaysEat()
                .effect(() -> new MobEffectInstance(MobEffects.HEALTH_BOOST,      20 * 30, 0), 1.0f) // Health Boost I, 30s
                .effect(() -> new MobEffectInstance(MobEffects.REGENERATION,      20 * 10, 0), 1.0f) // Regen I, 10s
                .effect(() -> new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 20 * 15, 0), 1.0f) // Resistance I, 15s
                .build())
            .stacksTo(64)));

    public static final DeferredHolder<Item, Item> ROTTEN_APPLE = ITEMS.register("rotten_apple", () ->
        new Item(new Item.Properties()
            .food(new FoodProperties.Builder()
                .nutrition(2).saturationMod(0.1f).alwaysEat()
                // CurseOfRotten handles speed boost + hitbox shrink.
                // Nausea is applied separately so it shows up as its own effect icon.
                .effect(() -> new MobEffectInstance(CURSE_OF_ROTTEN.get(), 400, 0, false, true), 1.0f)
                .effect(() -> new MobEffectInstance(MobEffects.CONFUSION, 400, 0), 1.0f)
                .build())
            .stacksTo(64)));

    public static final DeferredHolder<Item, Item> ROASTED_APPLE = ITEMS.register("roasted_apple", () ->
        new Item(new Item.Properties()
            .food(new FoodProperties.Builder()
                .nutrition(2).saturationMod(0.1f).alwaysEat()
                .effect(() -> new MobEffectInstance(MobEffects.HEALTH_BOOST, 20 * 20, 0), 1.0f)
                .effect(() -> new MobEffectInstance(MobEffects.SATURATION, 20 * 10, 0), 1.0f)
                .build())
            .stacksTo(64)));

    public static final DeferredHolder<Item, Item> BAKED_APPLE = ITEMS.register("baked_apple", () ->
        new Item(new Item.Properties()
            .food(new FoodProperties.Builder()
                .nutrition(2).saturationMod(0.1f).alwaysEat()
                .effect(() -> new MobEffectInstance(MobEffects.REGENERATION, 20 * 5, 0), 1.0f)
                .build())
            .stacksTo(64)));

    public static final DeferredHolder<Item, Item> BURNT_APPLE = ITEMS.register("burnt_apple", () ->
        new Item(new Item.Properties()
            .food(new FoodProperties.Builder()
                .nutrition(1).saturationMod(0.1f).alwaysEat()
                .effect(() -> new MobEffectInstance(MobEffects.HUNGER, 20 * 15, 1), 1.0f)
                .effect(() -> new MobEffectInstance(MobEffects.CONFUSION, 20 * 5, 0), 1.0f)
                .effect(() -> new MobEffectInstance(MobEffects.DAMAGE_BOOST, 20 * 5, 0), 1.0f)
                .effect(() -> new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 20 * 15, 0), 1.0f)
                .build())
            .stacksTo(64)));

    public static final DeferredHolder<Item, Item> BLAZE_APPLE = ITEMS.register("blaze_apple", () ->
        new Item(new Item.Properties()
            .food(new FoodProperties.Builder()
                .nutrition(6).saturationMod(0.5f).alwaysEat()
                .effect(() -> new MobEffectInstance(MobEffects.REGENERATION, 20 * 5, 0), 1.0f)
                .effect(() -> new MobEffectInstance(MobEffects.DAMAGE_BOOST, 20 * 5, 0), 1.0f)
                .effect(() -> new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 20 * 15, 0), 1.0f)
                .build())
            .stacksTo(64)));

    public static final DeferredHolder<Item, Item> BIRNE = ITEMS.register("pear_apple", () ->
        new Item(new Item.Properties()
            .food(new FoodProperties.Builder()
                .nutrition(1).saturationMod(0.1f)
                .effect(() -> new MobEffectInstance(MobEffects.REGENERATION, 20 * 15, 0), 1.0f)
                .effect(() -> new MobEffectInstance(MobEffects.SATURATION, 20 * 5, 0), 1.0f)
                .build())
            .stacksTo(64)));

    // ── Copper Apple — 4 oxidation stages + 4 waxed variants ─────────────────

    public static final DeferredHolder<Item, Item> COPPER_APPLE = ITEMS.register("copper_apple", () ->
        new CopperAppleItem(new Item.Properties()
            .food(new FoodProperties.Builder()
                .nutrition(5).saturationMod(0.6f).alwaysEat()
                .effect(() -> new MobEffectInstance(MobEffects.DIG_SPEED,         20 * 25, 1), 1.0f) // Haste II, 25s
                .effect(() -> new MobEffectInstance(MobEffects.DAMAGE_BOOST,       20 * 25, 0), 1.0f) // Strength I, 25s
                .effect(() -> new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE,  20 * 25, 0), 1.0f) // Resistance I, 25s
                .build())
            .stacksTo(64), 0, false));

    public static final DeferredHolder<Item, Item> EXPOSED_COPPER_APPLE = ITEMS.register("exposed_copper_apple", () ->
        new CopperAppleItem(new Item.Properties()
            .food(new FoodProperties.Builder()
                .nutrition(4).saturationMod(0.5f).alwaysEat()
                .effect(() -> new MobEffectInstance(MobEffects.DIG_SPEED,    20 * 20, 0), 1.0f) // Haste I, 20s
                .effect(() -> new MobEffectInstance(MobEffects.DAMAGE_BOOST, 20 * 15, 0), 1.0f) // Strength I, 15s
                .build())
            .stacksTo(64), 1, false));

    public static final DeferredHolder<Item, Item> WEATHERED_COPPER_APPLE = ITEMS.register("weathered_copper_apple", () ->
        new CopperAppleItem(new Item.Properties()
            .food(new FoodProperties.Builder()
                .nutrition(3).saturationMod(0.3f).alwaysEat()
                .effect(() -> new MobEffectInstance(MobEffects.DIG_SPEED, 20 * 10, 0), 1.0f) // Haste I, 10s
                .build())
            .stacksTo(64), 2, false));

    public static final DeferredHolder<Item, Item> OXIDIZED_COPPER_APPLE = ITEMS.register("oxidized_copper_apple", () ->
        new CopperAppleItem(new Item.Properties()
            .food(new FoodProperties.Builder()
                .nutrition(2).saturationMod(0.1f).alwaysEat()
                .effect(() -> new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 20 * 5, 0), 1.0f) // Slowness I, 5s
                .effect(() -> new MobEffectInstance(MobEffects.WEAKNESS,          20 * 5, 0), 1.0f) // Weakness I, 5s
                .build())
            .stacksTo(64), 3, false));

    public static final DeferredHolder<Item, Item> WAXED_COPPER_APPLE = ITEMS.register("waxed_copper_apple", () ->
        new CopperAppleItem(new Item.Properties()
            .food(new FoodProperties.Builder()
                .nutrition(5).saturationMod(0.6f).alwaysEat()
                .effect(() -> new MobEffectInstance(MobEffects.DIG_SPEED,         20 * 25, 1), 1.0f)
                .effect(() -> new MobEffectInstance(MobEffects.DAMAGE_BOOST,       20 * 25, 0), 1.0f)
                .effect(() -> new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE,  20 * 25, 0), 1.0f)
                .build())
            .stacksTo(64), 0, true));

    public static final DeferredHolder<Item, Item> WAXED_EXPOSED_COPPER_APPLE = ITEMS.register("waxed_exposed_copper_apple", () ->
        new CopperAppleItem(new Item.Properties()
            .food(new FoodProperties.Builder()
                .nutrition(4).saturationMod(0.5f).alwaysEat()
                .effect(() -> new MobEffectInstance(MobEffects.DIG_SPEED,    20 * 20, 0), 1.0f)
                .effect(() -> new MobEffectInstance(MobEffects.DAMAGE_BOOST, 20 * 15, 0), 1.0f)
                .build())
            .stacksTo(64), 1, true));

    public static final DeferredHolder<Item, Item> WAXED_WEATHERED_COPPER_APPLE = ITEMS.register("waxed_weathered_copper_apple", () ->
        new CopperAppleItem(new Item.Properties()
            .food(new FoodProperties.Builder()
                .nutrition(3).saturationMod(0.3f).alwaysEat()
                .effect(() -> new MobEffectInstance(MobEffects.DIG_SPEED, 20 * 10, 0), 1.0f)
                .build())
            .stacksTo(64), 2, true));

    public static final DeferredHolder<Item, Item> WAXED_OXIDIZED_COPPER_APPLE = ITEMS.register("waxed_oxidized_copper_apple", () ->
        new CopperAppleItem(new Item.Properties()
            .food(new FoodProperties.Builder()
                .nutrition(2).saturationMod(0.1f).alwaysEat()
                .effect(() -> new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 20 * 5, 0), 1.0f)
                .effect(() -> new MobEffectInstance(MobEffects.WEAKNESS,          20 * 5, 0), 1.0f)
                .build())
            .stacksTo(64), 3, true));

    public static final DeferredHolder<Item, Item> ENDER_PEARL_APPLE =
        ITEMS.register("ender_pearl_apple", EnderPearlAppleItem::new);

    // ── New Items ────────────────────────────────────────────────────────────

    public static final DeferredHolder<Item, Item> MOON_APPLE = ITEMS.register("moon_apple", () ->
        new Item(new Item.Properties()
            .food(new FoodProperties.Builder()
                .nutrition(6).saturationMod(0.6f).alwaysEat()
                // Moon Gravity alone produces a ~4–5 block symmetric arc (≈ 3× normal height).
                // No Jump Boost — the gravity reduction IS the height bonus.
                .effect(() -> new MobEffectInstance(MOON_GRAVITY_EFFECT.get(), 20 * 30, 0), 1.0f) // Moon Gravity, 30s
                .build())
            .stacksTo(64)));

    public static final DeferredHolder<Item, Item> ORCHARD_APPLE =
        ITEMS.register("orchard_apple", () ->
            new OrchardCallerItem(new Item.Properties()
                .food(new FoodProperties.Builder()
                    .nutrition(4).saturationMod(0.4f).alwaysEat()
                    .build())
                .stacksTo(64)));

    public static final DeferredHolder<Item, Item> ECHO_APPLE =
        ITEMS.register("echo_apple", () ->
            new EchoAppleItem(new Item.Properties()
                .food(new FoodProperties.Builder()
                    .nutrition(5).saturationMod(0.5f).alwaysEat()
                    .build())
                .stacksTo(64)));

    public static final DeferredHolder<Item, Item> REWIND_APPLE =
        ITEMS.register("rewind_apple", () ->
            new RewindAppleItem(new Item.Properties()
                .food(new FoodProperties.Builder()
                    .nutrition(4).saturationMod(0.3f).alwaysEat()
                    .build())
                .stacksTo(64)));

    public static final DeferredHolder<Item, Item> APPLE_BOMB =
        ITEMS.register("apple_bomb", () ->
            new AppleBombItem(new Item.Properties().stacksTo(16)));

    public static final DeferredHolder<Item, Item> COAL_APPLE =
        ITEMS.register("coal_apple", () ->
            new CoalAppleItem(new Item.Properties()
                .food(new net.minecraft.world.food.FoodProperties.Builder()
                    .nutrition(2).saturationMod(0.0f).alwaysEat()
                    .effect(() -> new net.minecraft.world.effect.MobEffectInstance(
                        MobEffects.HUNGER,    20 * 30, 2), 1.0f) // Hunger III, 30s
                    .effect(() -> new net.minecraft.world.effect.MobEffectInstance(
                        MobEffects.CONFUSION, 20 * 10, 0), 1.0f) // Nausea, 10s
                    .effect(() -> new net.minecraft.world.effect.MobEffectInstance(
                        MobEffects.MOVEMENT_SLOWDOWN, 20 * 15, 1), 1.0f) // Slowness II, 15s
                    .effect(() -> new net.minecraft.world.effect.MobEffectInstance(
                        MobEffects.BLINDNESS, 20 * 5, 0), 1.0f) // Blindness, 5s
                    .build())
                .stacksTo(64)));

    public static final DeferredHolder<Item, Item> TNT_APPLE =
        ITEMS.register("tnt_apple", () ->
            new TntAppleItem(new Item.Properties().stacksTo(64)));

    public static final DeferredHolder<Item, Item> NUCLEAR_APPLE =
        ITEMS.register("nuclear_apple", () ->
            new NuclearAppleItem(new Item.Properties()
                .stacksTo(1)
                .fireResistant()));

    // ── Second-Wave Items ────────────────────────────────────────────────────

    public static final DeferredHolder<Item, Item> WITHER_APPLE =
        ITEMS.register("wither_apple", () ->
            new WitherAppleItem(new Item.Properties()
                .food(new FoodProperties.Builder()
                    .nutrition(6).saturationMod(0.6f).alwaysEat()
                    .effect(() -> new MobEffectInstance(MobEffects.ABSORPTION, 20 * 30, 2), 1.0f)
                    .effect(() -> new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 20 * 10, 1), 1.0f)
                    .effect(() -> new MobEffectInstance(MobEffects.REGENERATION, 20 * 5, 1), 1.0f)
                    .build())
                .stacksTo(64)));

    public static final DeferredHolder<Item, Item> HONEY_APPLE =
        ITEMS.register("honey_apple", () ->
            new HoneyAppleItem(new Item.Properties()
                .food(new FoodProperties.Builder()
                    .nutrition(4).saturationMod(0.6f).alwaysEat()
                    .effect(() -> new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 20 * 5, 0), 1.0f)
                    .build())
                .stacksTo(64)));

    public static final DeferredHolder<Item, Item> DRAGON_APPLE =
        ITEMS.register("dragon_apple", () ->
            new DragonAppleItem(new Item.Properties()
                .food(new FoodProperties.Builder()
                    .nutrition(8).saturationMod(0.8f).alwaysEat()
                    .effect(() -> new MobEffectInstance(MobEffects.ABSORPTION, 20 * 10, 3), 1.0f)
                    .effect(() -> new MobEffectInstance(MobEffects.DAMAGE_BOOST, 20 * 10, 1), 1.0f)
                    .effect(() -> new MobEffectInstance(MobEffects.REGENERATION, 20 * 10, 2), 1.0f)
                    .build())
                .stacksTo(64)));

    public static final DeferredHolder<Item, Item> NETHER_STAR_APPLE = ITEMS.register("nether_star_apple", () ->
        new Item(new Item.Properties()
            .food(new FoodProperties.Builder()
                .nutrition(10).saturationMod(1.0f).alwaysEat()
                .effect(() -> new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 40, 4), 1.0f)
                .effect(() -> new MobEffectInstance(MobEffects.ABSORPTION, 20 * 30, 3), 1.0f)
                .effect(() -> new MobEffectInstance(MobEffects.DAMAGE_BOOST, 20 * 10, 2), 1.0f)
                .effect(() -> new MobEffectInstance(MobEffects.REGENERATION, 20 * 5, 3), 1.0f)
                .build())
            .stacksTo(1)) {
            @Override
            public void appendHoverText(ItemStack stack,
                    @javax.annotation.Nullable net.minecraft.world.level.Level level,
                    java.util.List<net.minecraft.network.chat.Component> components,
                    net.minecraft.world.item.TooltipFlag flag) {
                components.add(net.minecraft.network.chat.Component.translatable(
                    "tooltip.ultimate_apple_mod.nether_star_apple.line1"));
                components.add(net.minecraft.network.chat.Component.translatable(
                    "tooltip.ultimate_apple_mod.nether_star_apple.line2"));
            }
        });

    public static final DeferredHolder<Item, Item> DIRT_APPLE = ITEMS.register("dirt_apple", () ->
        new Item(new Item.Properties()
            .food(new FoodProperties.Builder()
                .nutrition(1).saturationMod(0.0f).alwaysEat()
                .effect(() -> new MobEffectInstance(MobEffects.HUNGER, 20 * 30, 2), 1.0f)
                .effect(() -> new MobEffectInstance(MobEffects.CONFUSION, 20 * 10, 0), 1.0f)
                .build())
            .stacksTo(64)));

    // ── Special Apples ────────────────────────────────────────────────────────

    public static final DeferredHolder<Item, Item> TOTEM_APPLE =
        ITEMS.register("totem_apple", TotemAppleItem::new);

    public static final DeferredHolder<Item, Item> QUANTUM_APPLE =
        ITEMS.register("quantum_apple", QuantumAppleItem::new);

    public static final DeferredHolder<Item, Item> VOID_APPLE =
        ITEMS.register("void_apple", VoidAppleItem::new);

    public static final DeferredHolder<Item, Item> TIME_FREEZE_APPLE = ITEMS.register("time_freeze_apple", () ->
        new Item(new Item.Properties()
            .food(new FoodProperties.Builder()
                .nutrition(4).saturationMod(0.4f).alwaysEat()
                .effect(() -> new MobEffectInstance(TIME_FREEZE_EFFECT.get(), 20 * 30, 0), 1.0f)
                .build())
            .stacksTo(64)));

    public static final DeferredHolder<Item, Item> MAGNET_APPLE = ITEMS.register("magnet_apple", () ->
        new Item(new Item.Properties()
            .food(new FoodProperties.Builder()
                .nutrition(4).saturationMod(0.4f).alwaysEat()
                .effect(() -> new MobEffectInstance(MAGNET_EFFECT.get(), 20 * 300, 0), 1.0f)
                .build())
            .stacksTo(64)));

    // ── Longevity Apple ───────────────────────────────────────────────────────

    public static final DeferredHolder<Item, Item> LONGEVITY_APPLE = ITEMS.register("longevity_apple", () ->
        new Item(new Item.Properties()
            .food(new FoodProperties.Builder()
                .nutrition(6).saturationMod(0.6f).alwaysEat()
                // When eaten on its own: generous survival buffs
                .effect(() -> new MobEffectInstance(MobEffects.ABSORPTION,    20 * 120, 3), 1.0f) // Absorption IV, 2 min
                .effect(() -> new MobEffectInstance(MobEffects.HEALTH_BOOST,  20 *  60, 0), 1.0f) // Health Boost I, 1 min
                .effect(() -> new MobEffectInstance(MobEffects.REGENERATION,  20 *  15, 0), 1.0f) // Regen I, 15 s
                .build())
            .stacksTo(64)));

    // ── Prism Apple ──────────────────────────────────────────────────────────

    public static final DeferredHolder<Item, Item> PRISM_APPLE =
        ITEMS.register("prism_apple", PrismAppleItem::new);

    // ── Rainbow Apples ───────────────────────────────────────────────────────

    public static final DeferredHolder<Item, Item> RAINBOW_APPLE =
        ITEMS.register("rainbow_apple", () -> new RainbowAppleItem(false));

    public static final DeferredHolder<Item, Item> ENCHANTED_RAINBOW_APPLE =
        ITEMS.register("enchanted_rainbow_apple", () -> new RainbowAppleItem(true));

    // ── Amber Apple, Compressed Apple ────────────────────────────────────────

    public static final DeferredHolder<Item, Item> AMBER_APPLE = ITEMS.register("amber_apple", AmberAppleItem::new);
    public static final DeferredHolder<Item, Item> COMPRESSED_APPLE = ITEMS.register("compressed_apple", CompressedAppleItem::new);
    public static final DeferredHolder<Item, Item> APPLE_CORE = ITEMS.register("apple_core", AppleCoreItem::new);

    // ── Banana ───────────────────────────────────────────────────────────────

    public static final DeferredHolder<Item, Item> BANANA = ITEMS.register("banana", () ->
        new BananaItem(new Item.Properties()
            .food(new FoodProperties.Builder()
                .nutrition(4)
                .saturationMod(0.5f)
                .build())
            .stacksTo(64)));

    // ── Mixer Items ───────────────────────────────────────────────────────────

    public static final DeferredHolder<Item, Item> CUP_ITEM =
        ITEMS.register("cup", CupItem::new);

    public static final DeferredHolder<Item, Item> SHAKE_ITEM =
        ITEMS.register("shake", () -> new ShakeItem(CUP_ITEM.get()));

    public static final DeferredHolder<Item, Item> SHAKE_BOOK =
        ITEMS.register("shake_book", ShakeBookItem::new);

    // ── Black Hole Apple, Sponge Apple ───────────────────────────────────────

    public static final DeferredHolder<Item, Item> BLACK_HOLE_APPLE = ITEMS.register("black_hole_apple", () ->
        new BlackHoleAppleItem(new Item.Properties().stacksTo(1).fireResistant()));

    public static final DeferredHolder<EntityType<?>, EntityType<BlackHoleEntity>> BLACK_HOLE_ENTITY =
        ENTITY_TYPES.register("black_hole",
            () -> EntityType.Builder.<BlackHoleEntity>of(BlackHoleEntity::new, MobCategory.MISC)
                .sized(0.25f, 0.25f)
                .clientTrackingRange(8)
                .build("black_hole"));

    public static final DeferredHolder<MobEffect, MobEffect> AIR_BUBBLE_EFFECT =
        EFFECTS.register("air_bubble", AirBubbleEffect::new);

    public static final DeferredHolder<Item, Item> SPONGE_APPLE = ITEMS.register("sponge_apple", () ->
        new Item(new Item.Properties()
            .food(new FoodProperties.Builder()
                .nutrition(4).saturationMod(0.4f).alwaysEat()
                .effect(() -> new MobEffectInstance(AIR_BUBBLE_EFFECT.get(), 20 * 120, 0), 1.0f)
                .build())
            .stacksTo(64)));

    // ── Magma Apple ──────────────────────────────────────────────────────────

    public static final DeferredHolder<MobEffect, MobEffect> MAGMA_WALKER_EFFECT =
        EFFECTS.register("magma_walker", MagmaWalkerEffect::new);

    public static final DeferredHolder<Item, Item> MAGMA_APPLE = ITEMS.register("magma_apple", () ->
        new Item(new Item.Properties().fireResistant()
            .food(new FoodProperties.Builder()
                .nutrition(4).saturationMod(0.8f).alwaysEat()
                .effect(() -> new MobEffectInstance(MAGMA_WALKER_EFFECT.get(), 20 * 120, 0), 1.0f)
                .build())
            .stacksTo(64)));

    // ── Creative Tab ─────────────────────────────────────────────────────────

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> ULTIMATE_TAB = TABS.register("ultimate_tab", () ->
        CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.ultimate_apple_mod.ultimate_tab"))
            .icon(() -> new ItemStack(DIAMOND_APPLE.get()))
            .displayItems((parameters, output) -> {
                output.accept(LAPISLAZULI_APPLE.get());
                output.accept(COAL_APPLE.get());
                output.accept(COPPER_APPLE.get());
                output.accept(EXPOSED_COPPER_APPLE.get());
                output.accept(WEATHERED_COPPER_APPLE.get());
                output.accept(OXIDIZED_COPPER_APPLE.get());
                output.accept(WAXED_COPPER_APPLE.get());
                output.accept(WAXED_EXPOSED_COPPER_APPLE.get());
                output.accept(WAXED_WEATHERED_COPPER_APPLE.get());
                output.accept(WAXED_OXIDIZED_COPPER_APPLE.get());
                output.accept(REDSTONE_APPLE.get());
                output.accept(IRON_APPLE.get());
                output.accept(DIAMOND_APPLE.get());
                output.accept(NETHERITE_APPLE.get());
                output.accept(EMERALD_APPLE.get());
                output.accept(ROTTEN_APPLE.get());
                output.accept(ROASTED_APPLE.get());
                output.accept(BAKED_APPLE.get());
                output.accept(BURNT_APPLE.get());
                output.accept(BIRNE.get());
                output.accept(BLAZE_APPLE.get());
                output.accept(ENDER_PEARL_APPLE.get());
                output.accept(MOON_APPLE.get());
                output.accept(ORCHARD_APPLE.get());
                output.accept(ECHO_APPLE.get());
                output.accept(REWIND_APPLE.get());
                output.accept(APPLE_BOMB.get());
                output.accept(TNT_APPLE.get());
                output.accept(NUCLEAR_APPLE.get());
                output.accept(WITHER_APPLE.get());
                output.accept(HONEY_APPLE.get());
                output.accept(DRAGON_APPLE.get());
                output.accept(NETHER_STAR_APPLE.get());
                output.accept(DIRT_APPLE.get());
                output.accept(TOTEM_APPLE.get());
                output.accept(QUANTUM_APPLE.get());
                output.accept(VOID_APPLE.get());
                output.accept(TIME_FREEZE_APPLE.get());
                output.accept(MAGNET_APPLE.get());
                output.accept(LONGEVITY_APPLE.get());
                output.accept(PRISM_APPLE.get());
                output.accept(RAINBOW_APPLE.get());
                output.accept(ENCHANTED_RAINBOW_APPLE.get());
                output.accept(BLACK_HOLE_APPLE.get());
                output.accept(SPONGE_APPLE.get());
                output.accept(MAGMA_APPLE.get());
                output.accept(AMBER_APPLE.get());
                output.accept(COMPRESSED_APPLE.get());
                output.accept(BANANA.get());
                output.accept(ModBlocks.BANANA_PEEL_ITEM.get());
                output.accept(CUP_ITEM.get());
                output.accept(SHAKE_ITEM.get());
                output.accept(ModBlocks.MIXER_ITEM.get());
                output.accept(SHAKE_BOOK.get());
            })
            .build());

    // ── Constructor ──────────────────────────────────────────────────────────

    public ultimate_apple_modNeoForge(IEventBus modEventBus) {
        ITEMS.register(modEventBus);
        TABS.register(modEventBus);
        EFFECTS.register(modEventBus);
        ENTITY_TYPES.register(modEventBus);
        MENUS.register(modEventBus);
        BLOCK_ENTITIES.register(modEventBus);
        ModBlocks.register(modEventBus);
        ModRecipes.register(modEventBus);
        modEventBus.addListener(NetworkHandler::register);
        modEventBus.addListener(ultimate_apple_modNeoForge::registerCapabilities);

        // ── Wire ModRegistries so common code can access platform registrations ──
        @SuppressWarnings("unchecked")
        java.util.function.Supplier<net.minecraft.world.level.block.entity.BlockEntityType<?>> beSupplier =
            (java.util.function.Supplier<net.minecraft.world.level.block.entity.BlockEntityType<?>>) (java.util.function.Supplier<?>) MIXER_BLOCK_ENTITY;
        @SuppressWarnings("unchecked")
        java.util.function.Supplier<net.minecraft.world.inventory.MenuType<?>> menuSupplier =
            (java.util.function.Supplier<net.minecraft.world.inventory.MenuType<?>>) (java.util.function.Supplier<?>) MIXER_MENU_TYPE;

        // ── Effects ──────────────────────────────────────────────────────────
        ModRegistries.CURSE_OF_ROTTEN    = CURSE_OF_ROTTEN;
        ModRegistries.MOON_GRAVITY       = MOON_GRAVITY_EFFECT;
        ModRegistries.LIFESTEAL          = LIFESTEAL_EFFECT;
        ModRegistries.TOTEM_PROTECTION   = TOTEM_PROTECTION_EFFECT;
        ModRegistries.TIME_FREEZE        = TIME_FREEZE_EFFECT;
        ModRegistries.MAGNET             = MAGNET_EFFECT;
        ModRegistries.AMBER_PROTECTION   = AMBER_PROTECTION_EFFECT;

        // ── Items ─────────────────────────────────────────────────────────────
        ModRegistries.DIAMOND_APPLE                = DIAMOND_APPLE;
        ModRegistries.LAPISLAZULI_APPLE            = LAPISLAZULI_APPLE;
        ModRegistries.EMERALD_APPLE                = EMERALD_APPLE;
        ModRegistries.REDSTONE_APPLE               = REDSTONE_APPLE;
        ModRegistries.NETHERITE_APPLE              = NETHERITE_APPLE;
        ModRegistries.IRON_APPLE                   = IRON_APPLE;
        ModRegistries.ROTTEN_APPLE                 = ROTTEN_APPLE;
        ModRegistries.ROASTED_APPLE                = ROASTED_APPLE;
        ModRegistries.BAKED_APPLE                  = BAKED_APPLE;
        ModRegistries.BURNT_APPLE                  = BURNT_APPLE;
        ModRegistries.BLAZE_APPLE                  = BLAZE_APPLE;
        ModRegistries.BIRNE                        = BIRNE;
        ModRegistries.COPPER_APPLE                 = COPPER_APPLE;
        ModRegistries.EXPOSED_COPPER_APPLE         = EXPOSED_COPPER_APPLE;
        ModRegistries.WEATHERED_COPPER_APPLE       = WEATHERED_COPPER_APPLE;
        ModRegistries.OXIDIZED_COPPER_APPLE        = OXIDIZED_COPPER_APPLE;
        ModRegistries.WAXED_COPPER_APPLE           = WAXED_COPPER_APPLE;
        ModRegistries.WAXED_EXPOSED_COPPER_APPLE   = WAXED_EXPOSED_COPPER_APPLE;
        ModRegistries.WAXED_WEATHERED_COPPER_APPLE = WAXED_WEATHERED_COPPER_APPLE;
        ModRegistries.WAXED_OXIDIZED_COPPER_APPLE  = WAXED_OXIDIZED_COPPER_APPLE;
        ModRegistries.ENDER_PEARL_APPLE            = ENDER_PEARL_APPLE;
        ModRegistries.MOON_APPLE                   = MOON_APPLE;
        ModRegistries.ORCHARD_APPLE                = ORCHARD_APPLE;
        ModRegistries.ECHO_APPLE                   = ECHO_APPLE;
        ModRegistries.REWIND_APPLE                 = REWIND_APPLE;
        ModRegistries.APPLE_BOMB                   = APPLE_BOMB;
        ModRegistries.COAL_APPLE                   = COAL_APPLE;
        ModRegistries.TNT_APPLE                    = TNT_APPLE;
        ModRegistries.NUCLEAR_APPLE                = NUCLEAR_APPLE;
        ModRegistries.WITHER_APPLE                 = WITHER_APPLE;
        ModRegistries.HONEY_APPLE                  = HONEY_APPLE;
        ModRegistries.DRAGON_APPLE                 = DRAGON_APPLE;
        ModRegistries.NETHER_STAR_APPLE            = NETHER_STAR_APPLE;
        ModRegistries.DIRT_APPLE                   = DIRT_APPLE;
        ModRegistries.TOTEM_APPLE                  = TOTEM_APPLE;
        ModRegistries.QUANTUM_APPLE                = QUANTUM_APPLE;
        ModRegistries.VOID_APPLE                   = VOID_APPLE;
        ModRegistries.TIME_FREEZE_APPLE            = TIME_FREEZE_APPLE;
        ModRegistries.MAGNET_APPLE                 = MAGNET_APPLE;
        ModRegistries.LONGEVITY_APPLE              = LONGEVITY_APPLE;
        ModRegistries.PRISM_APPLE                  = PRISM_APPLE;
        ModRegistries.RAINBOW_APPLE                = RAINBOW_APPLE;
        ModRegistries.ENCHANTED_RAINBOW_APPLE      = ENCHANTED_RAINBOW_APPLE;
        ModRegistries.RAINBOW_APPLE_RECIPE         = ModRecipes.RAINBOW_APPLE::get;
        ModRegistries.ENCHANTED_RAINBOW_APPLE_RECIPE = ModRecipes.ENCHANTED_RAINBOW_APPLE::get;
        ModRegistries.AMBER_APPLE                  = AMBER_APPLE;
        ModRegistries.COMPRESSED_APPLE             = COMPRESSED_APPLE;
        ModRegistries.APPLE_CORE                   = APPLE_CORE;
        ModRegistries.AMBER_ENTITY                 = AMBER_ENTITY;
        ModRegistries.BANANA                       = BANANA;
        ModRegistries.CUP_ITEM                     = CUP_ITEM;
        ModRegistries.SHAKE_ITEM                   = SHAKE_ITEM;
        ModRegistries.SHAKE_BOOK                   = SHAKE_BOOK;
        ModRegistries.BANANA_PEEL_ITEM             = ModBlocks.BANANA_PEEL_ITEM;

        // ── Entity types ──────────────────────────────────────────────────────
        ModRegistries.APPLE_BOMB_ENTITY    = APPLE_BOMB_ENTITY;
        ModRegistries.SHAKE_BOMB_ENTITY    = SHAKE_BOMB_ENTITY;
        ModRegistries.TNT_APPLE_ENTITY     = TNT_APPLE_ENTITY;
        ModRegistries.NUCLEAR_APPLE_ENTITY = NUCLEAR_APPLE_ENTITY;

        // ── Black Hole Apple, Sponge Apple ────────────────────────────────────
        ModRegistries.BLACK_HOLE_APPLE  = BLACK_HOLE_APPLE;
        ModRegistries.BLACK_HOLE_ENTITY = BLACK_HOLE_ENTITY;
        ModRegistries.SPONGE_APPLE      = SPONGE_APPLE;
        ModRegistries.AIR_BUBBLE        = AIR_BUBBLE_EFFECT;
        ModRegistries.MAGMA_APPLE       = MAGMA_APPLE;
        ModRegistries.MAGMA_WALKER      = MAGMA_WALKER_EFFECT;
        ModRegistries.COOLED_LAVA       = ModBlocks.COOLED_LAVA;

        // ── Block + BlockEntity + Menu ────────────────────────────────────────
        ModRegistries.MIXER_BLOCK_ENTITY = beSupplier;
        ModRegistries.PUDDLE              = ModBlocks.PUDDLE;
        ModRegistries.PUDDLE_BLOCK_ENTITY = PUDDLE_BLOCK_ENTITY::get;
        ModRegistries.MIXER_MENU_TYPE    = menuSupplier;
        ModRegistries.MIXER              = ModBlocks.MIXER;
        ModRegistries.MIXER_ITEM         = ModBlocks.MIXER_ITEM;

        ultimate_apple_mod.init();
        modEventBus.addListener(ultimate_apple_modNeoForge::commonSetup);
    }

    // ── Capabilities ─────────────────────────────────────────────────────────

    /** Lets hoppers and the pipes of other mods use the Mixer; its own rules for slots and sides stay in force. */
    private static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, MIXER_BLOCK_ENTITY.get(),
            (mixer, side) -> new SidedInvWrapper(mixer, side));
    }

    // ── Common Setup ─────────────────────────────────────────────────────────

    private static void commonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {

            // ── Composter values ───────────────────────────────────────────────
            // Rotten / burnt / negative / explosive apples: low chance (0.30)
            ComposterBlock.COMPOSTABLES.put(ROTTEN_APPLE.get(),       0.30f);
            ComposterBlock.COMPOSTABLES.put(BURNT_APPLE.get(),        0.30f);
            ComposterBlock.COMPOSTABLES.put(DIRT_APPLE.get(),         0.30f);
            ComposterBlock.COMPOSTABLES.put(TNT_APPLE.get(),          0.30f);
            ComposterBlock.COMPOSTABLES.put(COAL_APPLE.get(),         0.30f);

            // Normal food apples: same as vanilla apple (0.65)
            ComposterBlock.COMPOSTABLES.put(BAKED_APPLE.get(),        0.65f);
            ComposterBlock.COMPOSTABLES.put(ROASTED_APPLE.get(),      0.65f);
            ComposterBlock.COMPOSTABLES.put(BIRNE.get(),              0.65f); // pear_apple
            ComposterBlock.COMPOSTABLES.put(BANANA.get(),             0.65f);
            ComposterBlock.COMPOSTABLES.put(ModBlocks.BANANA_PEEL_ITEM.get(), 0.30f);
            ComposterBlock.COMPOSTABLES.put(BLAZE_APPLE.get(),        0.65f);
            ComposterBlock.COMPOSTABLES.put(HONEY_APPLE.get(),        0.65f);
            ComposterBlock.COMPOSTABLES.put(MOON_APPLE.get(),         0.65f);

            // Crafted / ore-tier apples: 0.65
            ComposterBlock.COMPOSTABLES.put(IRON_APPLE.get(),         0.65f);
            ComposterBlock.COMPOSTABLES.put(COPPER_APPLE.get(),              0.65f);
            ComposterBlock.COMPOSTABLES.put(EXPOSED_COPPER_APPLE.get(),      0.65f);
            ComposterBlock.COMPOSTABLES.put(WEATHERED_COPPER_APPLE.get(),    0.65f);
            ComposterBlock.COMPOSTABLES.put(OXIDIZED_COPPER_APPLE.get(),     0.65f);
            ComposterBlock.COMPOSTABLES.put(WAXED_COPPER_APPLE.get(),        0.65f);
            ComposterBlock.COMPOSTABLES.put(WAXED_EXPOSED_COPPER_APPLE.get(),0.65f);
            ComposterBlock.COMPOSTABLES.put(WAXED_WEATHERED_COPPER_APPLE.get(),0.65f);
            ComposterBlock.COMPOSTABLES.put(WAXED_OXIDIZED_COPPER_APPLE.get(),0.65f);
            ComposterBlock.COMPOSTABLES.put(LAPISLAZULI_APPLE.get(),  0.65f);
            ComposterBlock.COMPOSTABLES.put(REDSTONE_APPLE.get(),     0.65f);
            ComposterBlock.COMPOSTABLES.put(EMERALD_APPLE.get(),      0.65f);
            ComposterBlock.COMPOSTABLES.put(DIAMOND_APPLE.get(),      0.65f);
            ComposterBlock.COMPOSTABLES.put(NETHERITE_APPLE.get(),    0.65f);
            ComposterBlock.COMPOSTABLES.put(PRISM_APPLE.get(),        0.65f);
            ComposterBlock.COMPOSTABLES.put(TIME_FREEZE_APPLE.get(),  0.65f);
            ComposterBlock.COMPOSTABLES.put(MAGNET_APPLE.get(), 0.65f);
            ComposterBlock.COMPOSTABLES.put(SPONGE_APPLE.get(), 0.65f);
            ComposterBlock.COMPOSTABLES.put(MAGMA_APPLE.get(), 0.65f);
            ComposterBlock.COMPOSTABLES.put(AMBER_APPLE.get(), 0.65f);
            ComposterBlock.COMPOSTABLES.put(COMPRESSED_APPLE.get(), 0.65f);
            ComposterBlock.COMPOSTABLES.put(RAINBOW_APPLE.get(), 0.65f);
            ComposterBlock.COMPOSTABLES.put(ENCHANTED_RAINBOW_APPLE.get(), 0.65f);
            ComposterBlock.COMPOSTABLES.put(VOID_APPLE.get(),         0.65f);
            ComposterBlock.COMPOSTABLES.put(ENDER_PEARL_APPLE.get(),  0.65f);
            ComposterBlock.COMPOSTABLES.put(ECHO_APPLE.get(),         0.65f);
            ComposterBlock.COMPOSTABLES.put(REWIND_APPLE.get(),       0.65f);
            ComposterBlock.COMPOSTABLES.put(LONGEVITY_APPLE.get(),    0.65f);
            ComposterBlock.COMPOSTABLES.put(QUANTUM_APPLE.get(),      0.65f);
            ComposterBlock.COMPOSTABLES.put(WITHER_APPLE.get(),       0.65f);
            ComposterBlock.COMPOSTABLES.put(DRAGON_APPLE.get(),       0.65f);
            ComposterBlock.COMPOSTABLES.put(TOTEM_APPLE.get(),        0.65f);

            // Nature-themed / ultra-organic: highest chance (0.85)
            ComposterBlock.COMPOSTABLES.put(ORCHARD_APPLE.get(),      0.85f);
            // Nether Star Apple intentionally excluded — it's crafted from a Nether Star,
            // composting that away would be a waste and doesn't fit thematically.
        });
    }
}
