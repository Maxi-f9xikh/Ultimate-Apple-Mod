package de.maxi.ultimate_apple_mod.fabric;

import de.maxi.ultimate_apple_mod.ModRegistries;
import de.maxi.ultimate_apple_mod.block.MixerMenu;
import de.maxi.ultimate_apple_mod.block.PuddleBlockEntity;
import de.maxi.ultimate_apple_mod.effect.AirBubbleEffect;
import de.maxi.ultimate_apple_mod.effect.MagmaWalkerEffect;
import de.maxi.ultimate_apple_mod.effect.AmberProtectionEffect;
import de.maxi.ultimate_apple_mod.effect.CurseOfRotten;
import de.maxi.ultimate_apple_mod.effect.LifestealEffect;
import de.maxi.ultimate_apple_mod.effect.MoonGravityEffect;
import de.maxi.ultimate_apple_mod.effect.MagnetEffect;
import de.maxi.ultimate_apple_mod.effect.TimeFreezeEffect;
import de.maxi.ultimate_apple_mod.effect.TotemProtectionEffect;
import de.maxi.ultimate_apple_mod.fabric.block.ModBlocks;
import de.maxi.ultimate_apple_mod.fabric.event.FabricEventRegistrar;
import de.maxi.ultimate_apple_mod.fabric.network.FabricNetworkHandler;
import de.maxi.ultimate_apple_mod.item.*;
import de.maxi.ultimate_apple_mod.ultimate_apple_mod;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.fabricmc.fabric.api.registry.FuelRegistryEvents;
import net.minecraft.world.level.block.ComposterBlock;
import net.minecraft.world.level.block.entity.BlockEntityType;

import java.util.function.Function;

public final class ultimate_apple_modFabric implements ModInitializer {

    @Override
    public void onInitialize() {
        // ── 1. Effects (must be before items that reference them) ─────────────
        // registerForHolder returns Holder<MobEffect>, required by MobEffectInstance
        // constructors and ModRegistries (Supplier<Holder<MobEffect>>) in MC 1.21.1.
        Holder<MobEffect> curseOfRotten = Registry.registerForHolder(BuiltInRegistries.MOB_EFFECT,
            rl("curse_of_rotten"), new CurseOfRotten());
        Holder<MobEffect> moonGravity = Registry.registerForHolder(BuiltInRegistries.MOB_EFFECT,
            rl("moon_gravity"), new MoonGravityEffect());
        Holder<MobEffect> lifesteal = Registry.registerForHolder(BuiltInRegistries.MOB_EFFECT,
            rl("lifesteal"), new LifestealEffect());
        Holder<MobEffect> totemProtection = Registry.registerForHolder(BuiltInRegistries.MOB_EFFECT,
            rl("totem_protection"), new TotemProtectionEffect());
        Holder<MobEffect> timeFreeze = Registry.registerForHolder(BuiltInRegistries.MOB_EFFECT,
            rl("time_freeze"), new TimeFreezeEffect());
        Holder<MobEffect> magnet = Registry.registerForHolder(BuiltInRegistries.MOB_EFFECT,
            rl("magnet"), new MagnetEffect());
        Holder<MobEffect> amberProtection = Registry.registerForHolder(BuiltInRegistries.MOB_EFFECT,
            rl("amber_protection"), new AmberProtectionEffect());

        ModRegistries.CURSE_OF_ROTTEN  = () -> curseOfRotten;
        ModRegistries.MOON_GRAVITY     = () -> moonGravity;
        ModRegistries.LIFESTEAL        = () -> lifesteal;
        ModRegistries.TOTEM_PROTECTION = () -> totemProtection;
        ModRegistries.TIME_FREEZE      = () -> timeFreeze;
        ModRegistries.MAGNET           = () -> magnet;
        ModRegistries.AMBER_PROTECTION = () -> amberProtection;

        // ── 2. Items ──────────────────────────────────────────────────────────
        Item diamondApple = reg("diamond_apple", id -> new Item(new AppleProperties(id)
            .food(new AppleFood().nutrition(8).saturationModifier(0.9f).alwaysEdible()
                .effect(new MobEffectInstance(MobEffects.HEALTH_BOOST, 20*60, 2), 1f)
                .effect(new MobEffectInstance(MobEffects.REGENERATION, 20*20, 1), 1f)
                .effect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 20*30, 1), 1f)
                .effect(new MobEffectInstance(MobEffects.ABSORPTION, 20*60, 0), 1f))
            .stacksTo(64)));
        Item lapislazuliApple = reg("lapislazuli_apple", LapislazuliAppleItem::new);
        Item emeraldApple = reg("emerald_apple", id -> new Item(new AppleProperties(id)
            .food(new AppleFood().nutrition(8).saturationModifier(0.9f).alwaysEdible()
                .effect(new MobEffectInstance(MobEffects.LUCK, 20*60, 1), 1f)
                .effect(new MobEffectInstance(MobEffects.NIGHT_VISION, 20*30, 0), 1f))
            .stacksTo(64)));
        Item redstoneApple = reg("redstone_apple", id -> new Item(new AppleProperties(id)
            .food(new AppleFood().nutrition(8).saturationModifier(0.9f).alwaysEdible()
                .effect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 20*20, 2), 1f)
                .effect(new MobEffectInstance(MobEffects.DIG_SPEED, 20*20, 2), 1f)
                .effect(new MobEffectInstance(MobEffects.GLOWING, 20*20, 0), 1f)
                .effect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 20*15, 0), 1f))
            .stacksTo(64)));
        Item netheriteApple = reg("netherite_apple", id -> new Item(new AppleProperties(id)
            .food(new AppleFood().nutrition(10).saturationModifier(1.0f).alwaysEdible()
                .effect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 20*120, 2), 1f)
                .effect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 20*120, 0), 1f)
                .effect(new MobEffectInstance(MobEffects.HEALTH_BOOST, 20*120, 3), 1f)
                .effect(new MobEffectInstance(MobEffects.REGENERATION, 20*30, 2), 1f)
                .effect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 20*30, 1), 1f)
                .effect(new MobEffectInstance(MobEffects.ABSORPTION, 20*120, 2), 1f))
            .fireResistant().stacksTo(64)));
        Item ironApple = reg("iron_apple", id -> new Item(new AppleProperties(id)
            .food(new AppleFood().nutrition(6).saturationModifier(0.7f).alwaysEdible()
                .effect(new MobEffectInstance(MobEffects.HEALTH_BOOST, 20*30, 0), 1f)
                .effect(new MobEffectInstance(MobEffects.REGENERATION, 20*10, 0), 1f)
                .effect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 20*15, 0), 1f))
            .stacksTo(64)));
        Item rottenApple = reg("rotten_apple", id -> new Item(new AppleProperties(id)
            .food(new AppleFood().nutrition(2).saturationModifier(0.1f).alwaysEdible()
                .effect(new MobEffectInstance(curseOfRotten, 400, 0, false, true), 1f)
                .effect(new MobEffectInstance(MobEffects.CONFUSION, 400, 0), 1f))
            .stacksTo(64)));
        Item roastedApple = reg("roasted_apple", id -> new Item(new AppleProperties(id)
            .food(new AppleFood().nutrition(2).saturationModifier(0.1f).alwaysEdible()
                .effect(new MobEffectInstance(MobEffects.HEALTH_BOOST, 20*20, 0), 1f)
                .effect(new MobEffectInstance(MobEffects.SATURATION, 20*10, 0), 1f))
            .stacksTo(64)));
        Item bakedApple = reg("baked_apple", id -> new Item(new AppleProperties(id)
            .food(new AppleFood().nutrition(2).saturationModifier(0.1f).alwaysEdible()
                .effect(new MobEffectInstance(MobEffects.REGENERATION, 20*5, 0), 1f))
            .stacksTo(64)));
        Item burntApple = reg("burnt_apple", id -> new Item(new AppleProperties(id)
            .food(new AppleFood().nutrition(1).saturationModifier(0.1f).alwaysEdible()
                .effect(new MobEffectInstance(MobEffects.HUNGER, 20*15, 1), 1f)
                .effect(new MobEffectInstance(MobEffects.CONFUSION, 20*5, 0), 1f)
                .effect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 20*5, 0), 1f)
                .effect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 20*15, 0), 1f))
            .stacksTo(64)));
        Item blazeApple = reg("blaze_apple", id -> new Item(new AppleProperties(id)
            .food(new AppleFood().nutrition(6).saturationModifier(0.5f).alwaysEdible()
                .effect(new MobEffectInstance(MobEffects.REGENERATION, 20*5, 0), 1f)
                .effect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 20*5, 0), 1f)
                .effect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 20*15, 0), 1f))
            .stacksTo(64)));
        Item birne = reg("pear_apple", id -> new Item(new AppleProperties(id)
            .food(new AppleFood().nutrition(1).saturationModifier(0.1f)
                .effect(new MobEffectInstance(MobEffects.REGENERATION, 20*15, 0), 1f)
                .effect(new MobEffectInstance(MobEffects.SATURATION, 20*5, 0), 1f))
            .stacksTo(64)));
        Item copperApple = reg("copper_apple", id -> new CopperAppleItem(new AppleProperties(id)
            .food(new AppleFood().nutrition(5).saturationModifier(0.6f).alwaysEdible()
                .effect(new MobEffectInstance(MobEffects.DIG_SPEED, 20*25, 1), 1f)
                .effect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 20*25, 0), 1f)
                .effect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 20*25, 0), 1f))
            .stacksTo(64), 0, false));
        Item exposedCopperApple = reg("exposed_copper_apple", id -> new CopperAppleItem(new AppleProperties(id)
            .food(new AppleFood().nutrition(4).saturationModifier(0.5f).alwaysEdible()
                .effect(new MobEffectInstance(MobEffects.DIG_SPEED, 20*20, 0), 1f)
                .effect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 20*15, 0), 1f))
            .stacksTo(64), 1, false));
        Item weatheredCopperApple = reg("weathered_copper_apple", id -> new CopperAppleItem(new AppleProperties(id)
            .food(new AppleFood().nutrition(3).saturationModifier(0.3f).alwaysEdible()
                .effect(new MobEffectInstance(MobEffects.DIG_SPEED, 20*10, 0), 1f))
            .stacksTo(64), 2, false));
        Item oxidizedCopperApple = reg("oxidized_copper_apple", id -> new CopperAppleItem(new AppleProperties(id)
            .food(new AppleFood().nutrition(2).saturationModifier(0.1f).alwaysEdible()
                .effect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 20*5, 0), 1f)
                .effect(new MobEffectInstance(MobEffects.WEAKNESS, 20*5, 0), 1f))
            .stacksTo(64), 3, false));
        Item waxedCopperApple = reg("waxed_copper_apple", id -> new CopperAppleItem(new AppleProperties(id)
            .food(new AppleFood().nutrition(5).saturationModifier(0.6f).alwaysEdible()
                .effect(new MobEffectInstance(MobEffects.DIG_SPEED, 20*25, 1), 1f)
                .effect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 20*25, 0), 1f)
                .effect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 20*25, 0), 1f))
            .stacksTo(64), 0, true));
        Item waxedExposedCopperApple = reg("waxed_exposed_copper_apple", id -> new CopperAppleItem(new AppleProperties(id)
            .food(new AppleFood().nutrition(4).saturationModifier(0.5f).alwaysEdible()
                .effect(new MobEffectInstance(MobEffects.DIG_SPEED, 20*20, 0), 1f)
                .effect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 20*15, 0), 1f))
            .stacksTo(64), 1, true));
        Item waxedWeatheredCopperApple = reg("waxed_weathered_copper_apple", id -> new CopperAppleItem(new AppleProperties(id)
            .food(new AppleFood().nutrition(3).saturationModifier(0.3f).alwaysEdible()
                .effect(new MobEffectInstance(MobEffects.DIG_SPEED, 20*10, 0), 1f))
            .stacksTo(64), 2, true));
        Item waxedOxidizedCopperApple = reg("waxed_oxidized_copper_apple", id -> new CopperAppleItem(new AppleProperties(id)
            .food(new AppleFood().nutrition(2).saturationModifier(0.1f).alwaysEdible()
                .effect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 20*5, 0), 1f)
                .effect(new MobEffectInstance(MobEffects.WEAKNESS, 20*5, 0), 1f))
            .stacksTo(64), 3, true));
        Item enderPearlApple = reg("ender_pearl_apple", EnderPearlAppleItem::new);
        Item moonApple = reg("moon_apple", id -> new Item(new AppleProperties(id)
            .food(new AppleFood().nutrition(6).saturationModifier(0.6f).alwaysEdible()
                .effect(new MobEffectInstance(moonGravity, 20*30, 0), 1f))
            .stacksTo(64)));
        Item orchardApple = reg("orchard_apple", id -> new OrchardCallerItem(new AppleProperties(id)
            .food(new AppleFood().nutrition(4).saturationModifier(0.4f).alwaysEdible())
            .stacksTo(64)));
        Item echoApple = reg("echo_apple", id -> new EchoAppleItem(new AppleProperties(id)
            .food(new AppleFood().nutrition(5).saturationModifier(0.5f).alwaysEdible())
            .stacksTo(64)));
        Item rewindApple = reg("rewind_apple", id -> new RewindAppleItem(new AppleProperties(id)
            .food(new AppleFood().nutrition(4).saturationModifier(0.3f).alwaysEdible())
            .stacksTo(64)));
        Item appleBomb = reg("apple_bomb", id -> new AppleBombItem(new AppleProperties(id).stacksTo(16)));
        Item coalApple = reg("coal_apple", id -> new CoalAppleItem(new AppleProperties(id)
            .food(new AppleFood().nutrition(2).saturationModifier(0.0f).alwaysEdible()
                .effect(new MobEffectInstance(MobEffects.HUNGER, 20*30, 2), 1f)
                .effect(new MobEffectInstance(MobEffects.CONFUSION, 20*10, 0), 1f)
                .effect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 20*15, 1), 1f)
                .effect(new MobEffectInstance(MobEffects.BLINDNESS, 20*5, 0), 1f))
            .stacksTo(64)));
        Item tntApple = reg("tnt_apple", id -> new TntAppleItem(new AppleProperties(id).stacksTo(64)));
        Item nuclearApple = reg("nuclear_apple",
            id -> new NuclearAppleItem(new AppleProperties(id).stacksTo(1).fireResistant()));
        Item witherApple = reg("wither_apple", id -> new WitherAppleItem(new AppleProperties(id)
            .food(new AppleFood().nutrition(6).saturationModifier(0.6f).alwaysEdible()
                .effect(new MobEffectInstance(MobEffects.ABSORPTION, 20*30, 2), 1f)
                .effect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 20*10, 1), 1f)
                .effect(new MobEffectInstance(MobEffects.REGENERATION, 20*5, 1), 1f))
            .stacksTo(64)));
        Item honeyApple = reg("honey_apple", id -> new HoneyAppleItem(new AppleProperties(id)
            .food(new AppleFood().nutrition(4).saturationModifier(0.6f).alwaysEdible()
                .effect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 20*5, 0), 1f))
            .stacksTo(64)));
        Item dragonApple = reg("dragon_apple", id -> new DragonAppleItem(new AppleProperties(id)
            .food(new AppleFood().nutrition(8).saturationModifier(0.8f).alwaysEdible()
                .effect(new MobEffectInstance(MobEffects.ABSORPTION, 20*10, 3), 1f)
                .effect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 20*10, 1), 1f)
                .effect(new MobEffectInstance(MobEffects.REGENERATION, 20*10, 2), 1f))
            .stacksTo(64)));
        Item netherStarApple = reg("nether_star_apple", id -> new Item(new AppleProperties(id)
            .food(new AppleFood().nutrition(10).saturationModifier(1.0f).alwaysEdible()
                .effect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 40, 4), 1f)
                .effect(new MobEffectInstance(MobEffects.ABSORPTION, 20*30, 3), 1f)
                .effect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 20*10, 2), 1f)
                .effect(new MobEffectInstance(MobEffects.REGENERATION, 20*5, 3), 1f))
            .stacksTo(1)));
        Item dirtApple = reg("dirt_apple", id -> new Item(new AppleProperties(id)
            .food(new AppleFood().nutrition(1).saturationModifier(0.0f).alwaysEdible()
                .effect(new MobEffectInstance(MobEffects.HUNGER, 20*30, 2), 1f)
                .effect(new MobEffectInstance(MobEffects.CONFUSION, 20*10, 0), 1f))
            .stacksTo(64)));
        Item totemApple  = reg("totem_apple",  TotemAppleItem::new);
        Item quantumApple = reg("quantum_apple", QuantumAppleItem::new);
        Item voidApple   = reg("void_apple",   VoidAppleItem::new);
        Item timeFreezeApple = reg("time_freeze_apple", id -> new Item(new AppleProperties(id)
            .food(new AppleFood().nutrition(4).saturationModifier(0.4f).alwaysEdible()
                .effect(new MobEffectInstance(timeFreeze, 20*30, 0), 1f))
            .stacksTo(64)));
        Item magnetApple = reg("magnet_apple", id -> new Item(new AppleProperties(id)
            .food(new AppleFood().nutrition(4).saturationModifier(0.4f).alwaysEdible()
                .effect(new MobEffectInstance(magnet, 20*300, 0), 1f))
            .stacksTo(64)));
        Item longevityApple = reg("longevity_apple", id -> new Item(new AppleProperties(id)
            .food(new AppleFood().nutrition(6).saturationModifier(0.6f).alwaysEdible()
                .effect(new MobEffectInstance(MobEffects.ABSORPTION, 20*120, 3), 1f)
                .effect(new MobEffectInstance(MobEffects.HEALTH_BOOST, 20*60, 0), 1f)
                .effect(new MobEffectInstance(MobEffects.REGENERATION, 20*15, 0), 1f))
            .stacksTo(64)));
        Item prismApple  = reg("prism_apple",  PrismAppleItem::new);
        Item rainbowApple = reg("rainbow_apple", id -> new RainbowAppleItem(id, false));
        Item enchantedRainbowApple = reg("enchanted_rainbow_apple", id -> new RainbowAppleItem(id, true));
        Item amberApple = reg("amber_apple", AmberAppleItem::new);
        Item compressedApple = reg("compressed_apple", CompressedAppleItem::new);
        Item appleCore = reg("apple_core", AppleCoreItem::new);

        Item banana = reg("banana", id -> new BananaItem(new AppleProperties(id)
            .food(new AppleFood().nutrition(4).saturationModifier(0.5f))
            .stacksTo(64)));
        Item cupItem   = reg("cup",   CupItem::new);
        Item shakeItem = reg("shake", id -> new ShakeItem(id, cupItem));
        Item shakeBook = reg("shake_book", ShakeBookItem::new);

        RecipeSerializer<RainbowAppleRecipe> rainbowRecipe = Registry.register(BuiltInRegistries.RECIPE_SERIALIZER,
            rl("rainbow_apple"), new CustomRecipe.Serializer<>(RainbowAppleRecipe::normal));
        RecipeSerializer<RainbowAppleRecipe> enchantedRainbowRecipe = Registry.register(BuiltInRegistries.RECIPE_SERIALIZER,
            rl("enchanted_rainbow_apple"), new CustomRecipe.Serializer<>(RainbowAppleRecipe::enchanted));

        // ── 3. Entity types ───────────────────────────────────────────────────
        EntityType<AppleBombEntity> appleBombEntity = Registry.register(BuiltInRegistries.ENTITY_TYPE,
            rl("apple_bomb"),
            EntityType.Builder.<AppleBombEntity>of(AppleBombEntity::new, MobCategory.MISC)
                .sized(0.25f, 0.25f).clientTrackingRange(4).build(entityKey("apple_bomb")));
        EntityType<ShakeBombEntity> shakeBombEntity = Registry.register(BuiltInRegistries.ENTITY_TYPE,
            rl("shake_bomb"),
            EntityType.Builder.<ShakeBombEntity>of(ShakeBombEntity::new, MobCategory.MISC)
                .sized(0.25f, 0.25f).clientTrackingRange(4).build(entityKey("shake_bomb")));
        EntityType<TntAppleEntity> tntAppleEntity = Registry.register(BuiltInRegistries.ENTITY_TYPE,
            rl("tnt_apple"),
            EntityType.Builder.<TntAppleEntity>of(TntAppleEntity::new, MobCategory.MISC)
                .sized(0.25f, 0.25f).clientTrackingRange(4).build(entityKey("tnt_apple")));
        EntityType<AmberEntity> amberEntity = Registry.register(BuiltInRegistries.ENTITY_TYPE,
            rl("amber"),
            EntityType.Builder.<AmberEntity>of(AmberEntity::new, MobCategory.MISC)
                .sized(0.95f, 1.35f).fireImmune().clientTrackingRange(16).updateInterval(20).build(entityKey("amber")));
        EntityType<NuclearAppleEntity> nuclearAppleEntity = Registry.register(BuiltInRegistries.ENTITY_TYPE,
            rl("nuclear_apple"),
            EntityType.Builder.<NuclearAppleEntity>of(NuclearAppleEntity::new, MobCategory.MISC)
                .sized(0.25f, 0.25f).clientTrackingRange(8).build(entityKey("nuclear_apple")));

        // ── 4. Block + BE + Menu ──────────────────────────────────────────────
        ModBlocks.register();

        BlockEntityType<de.maxi.ultimate_apple_mod.fabric.block.MixerBlockEntity> mixerBE =
            Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, rl("mixer"),
                FabricBlockEntityTypeBuilder.create(
                    de.maxi.ultimate_apple_mod.fabric.block.MixerBlockEntity::new,
                    ModBlocks.MIXER).build());
        BlockEntityType<PuddleBlockEntity> puddleBE =
            Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, rl("puddle"),
                FabricBlockEntityTypeBuilder.create(PuddleBlockEntity::new, ModBlocks.PUDDLE).build());
        MenuType<MixerMenu> mixerMenu = Registry.register(BuiltInRegistries.MENU,
            rl("mixer"),
            new MenuType<>((id, inv) -> new MixerMenu(id, inv,
                new net.minecraft.world.SimpleContainer(4),
                new net.minecraft.world.inventory.SimpleContainerData(2)),
                net.minecraft.world.flag.FeatureFlags.VANILLA_SET));

        // ── Black Hole Apple, Sponge Apple ────────────────────────────────────
        Item blackHoleApple = reg("black_hole_apple",
            id -> new BlackHoleAppleItem(new AppleProperties(id).stacksTo(1).fireResistant()));
        EntityType<BlackHoleEntity> blackHoleEntity = Registry.register(BuiltInRegistries.ENTITY_TYPE,
            rl("black_hole"),
            EntityType.Builder.<BlackHoleEntity>of(BlackHoleEntity::new, MobCategory.MISC)
                .sized(0.25f, 0.25f).clientTrackingRange(8).build(entityKey("black_hole")));
        Holder<MobEffect> airBubble = Registry.registerForHolder(BuiltInRegistries.MOB_EFFECT,
            rl("air_bubble"), new AirBubbleEffect());
        Item spongeApple = reg("sponge_apple", id -> new Item(new AppleProperties(id)
            .food(new AppleFood().nutrition(4).saturationModifier(0.4f).alwaysEdible()
                .effect(new MobEffectInstance(airBubble, 20*120, 0), 1f))
            .stacksTo(64)));
        ModRegistries.BLACK_HOLE_APPLE  = () -> blackHoleApple;
        ModRegistries.BLACK_HOLE_ENTITY = () -> blackHoleEntity;
        ModRegistries.SPONGE_APPLE      = () -> spongeApple;
        ModRegistries.AIR_BUBBLE        = () -> airBubble;

        // ── Magma Apple ───────────────────────────────────────────────────────
        Holder<MobEffect> magmaWalker = Registry.registerForHolder(BuiltInRegistries.MOB_EFFECT,
            rl("magma_walker"), new MagmaWalkerEffect());
        Item magmaApple = reg("magma_apple", id -> new Item(new AppleProperties(id)
            .food(new AppleFood().nutrition(4).saturationModifier(0.8f).alwaysEdible()
                .effect(new MobEffectInstance(magmaWalker, 20*120, 0), 1f))
            .stacksTo(64).fireResistant()));
        ModRegistries.MAGMA_APPLE  = () -> magmaApple;
        ModRegistries.MAGMA_WALKER = () -> magmaWalker;
        ModRegistries.COOLED_LAVA  = () -> ModBlocks.COOLED_LAVA;

        // ── 5. Fill ModRegistries ─────────────────────────────────────────────
        ModRegistries.DIAMOND_APPLE                = () -> diamondApple;
        ModRegistries.LAPISLAZULI_APPLE            = () -> lapislazuliApple;
        ModRegistries.EMERALD_APPLE                = () -> emeraldApple;
        ModRegistries.REDSTONE_APPLE               = () -> redstoneApple;
        ModRegistries.NETHERITE_APPLE              = () -> netheriteApple;
        ModRegistries.IRON_APPLE                   = () -> ironApple;
        ModRegistries.ROTTEN_APPLE                 = () -> rottenApple;
        ModRegistries.ROASTED_APPLE                = () -> roastedApple;
        ModRegistries.BAKED_APPLE                  = () -> bakedApple;
        ModRegistries.BURNT_APPLE                  = () -> burntApple;
        ModRegistries.BLAZE_APPLE                  = () -> blazeApple;
        ModRegistries.BIRNE                        = () -> birne;
        ModRegistries.COPPER_APPLE                 = () -> copperApple;
        ModRegistries.EXPOSED_COPPER_APPLE         = () -> exposedCopperApple;
        ModRegistries.WEATHERED_COPPER_APPLE       = () -> weatheredCopperApple;
        ModRegistries.OXIDIZED_COPPER_APPLE        = () -> oxidizedCopperApple;
        ModRegistries.WAXED_COPPER_APPLE           = () -> waxedCopperApple;
        ModRegistries.WAXED_EXPOSED_COPPER_APPLE   = () -> waxedExposedCopperApple;
        ModRegistries.WAXED_WEATHERED_COPPER_APPLE = () -> waxedWeatheredCopperApple;
        ModRegistries.WAXED_OXIDIZED_COPPER_APPLE  = () -> waxedOxidizedCopperApple;
        ModRegistries.ENDER_PEARL_APPLE            = () -> enderPearlApple;
        ModRegistries.MOON_APPLE                   = () -> moonApple;
        ModRegistries.ORCHARD_APPLE                = () -> orchardApple;
        ModRegistries.ECHO_APPLE                   = () -> echoApple;
        ModRegistries.REWIND_APPLE                 = () -> rewindApple;
        ModRegistries.APPLE_BOMB                   = () -> appleBomb;
        ModRegistries.COAL_APPLE                   = () -> coalApple;
        ModRegistries.TNT_APPLE                    = () -> tntApple;
        ModRegistries.NUCLEAR_APPLE                = () -> nuclearApple;
        ModRegistries.WITHER_APPLE                 = () -> witherApple;
        ModRegistries.HONEY_APPLE                  = () -> honeyApple;
        ModRegistries.DRAGON_APPLE                 = () -> dragonApple;
        ModRegistries.NETHER_STAR_APPLE            = () -> netherStarApple;
        ModRegistries.DIRT_APPLE                   = () -> dirtApple;
        ModRegistries.TOTEM_APPLE                  = () -> totemApple;
        ModRegistries.QUANTUM_APPLE                = () -> quantumApple;
        ModRegistries.VOID_APPLE                   = () -> voidApple;
        ModRegistries.TIME_FREEZE_APPLE            = () -> timeFreezeApple;
        ModRegistries.MAGNET_APPLE                 = () -> magnetApple;
        ModRegistries.LONGEVITY_APPLE              = () -> longevityApple;
        ModRegistries.PRISM_APPLE                  = () -> prismApple;
        ModRegistries.RAINBOW_APPLE                = () -> rainbowApple;
        ModRegistries.ENCHANTED_RAINBOW_APPLE      = () -> enchantedRainbowApple;
        ModRegistries.RAINBOW_APPLE_RECIPE         = () -> rainbowRecipe;
        ModRegistries.ENCHANTED_RAINBOW_APPLE_RECIPE = () -> enchantedRainbowRecipe;
        ModRegistries.AMBER_APPLE                  = () -> amberApple;
        ModRegistries.COMPRESSED_APPLE             = () -> compressedApple;
        ModRegistries.APPLE_CORE                   = () -> appleCore;
        ModRegistries.AMBER_ENTITY                 = () -> amberEntity;
        ModRegistries.BANANA                       = () -> banana;
        ModRegistries.CUP_ITEM                     = () -> cupItem;
        ModRegistries.SHAKE_ITEM                   = () -> shakeItem;
        ModRegistries.SHAKE_BOOK                   = () -> shakeBook;
        ModRegistries.BANANA_PEEL_ITEM             = () -> ModBlocks.BANANA_PEEL_ITEM;
        ModRegistries.APPLE_BOMB_ENTITY            = () -> appleBombEntity;
        ModRegistries.SHAKE_BOMB_ENTITY            = () -> shakeBombEntity;
        ModRegistries.TNT_APPLE_ENTITY             = () -> tntAppleEntity;
        ModRegistries.NUCLEAR_APPLE_ENTITY         = () -> nuclearAppleEntity;
        ModRegistries.MIXER                        = () -> ModBlocks.MIXER;
        ModRegistries.MIXER_ITEM                   = () -> ModBlocks.MIXER_ITEM;
        ModRegistries.MIXER_BLOCK_ENTITY           = () -> mixerBE;
        ModRegistries.PUDDLE                       = () -> ModBlocks.PUDDLE;
        ModRegistries.PUDDLE_BLOCK_ENTITY          = () -> puddleBE;
        ModRegistries.MIXER_MENU_TYPE              = () -> mixerMenu;

        // ── 6. Composter values ───────────────────────────────────────────────
        ComposterBlock.COMPOSTABLES.put(rottenApple,        0.30f);
        ComposterBlock.COMPOSTABLES.put(burntApple,         0.30f);
        ComposterBlock.COMPOSTABLES.put(dirtApple,          0.30f);
        ComposterBlock.COMPOSTABLES.put(tntApple,           0.30f);
        ComposterBlock.COMPOSTABLES.put(coalApple,          0.30f);
        ComposterBlock.COMPOSTABLES.put(bakedApple,         0.65f);
        ComposterBlock.COMPOSTABLES.put(roastedApple,       0.65f);
        ComposterBlock.COMPOSTABLES.put(birne,              0.65f);
        ComposterBlock.COMPOSTABLES.put(banana,             0.65f);
        ComposterBlock.COMPOSTABLES.put(ModBlocks.BANANA_PEEL_ITEM, 0.30f);
        ComposterBlock.COMPOSTABLES.put(blazeApple,         0.65f);
        ComposterBlock.COMPOSTABLES.put(honeyApple,         0.65f);
        ComposterBlock.COMPOSTABLES.put(moonApple,          0.65f);
        ComposterBlock.COMPOSTABLES.put(ironApple,          0.65f);
        ComposterBlock.COMPOSTABLES.put(copperApple,        0.65f);
        ComposterBlock.COMPOSTABLES.put(exposedCopperApple, 0.65f);
        ComposterBlock.COMPOSTABLES.put(weatheredCopperApple, 0.65f);
        ComposterBlock.COMPOSTABLES.put(oxidizedCopperApple,  0.65f);
        ComposterBlock.COMPOSTABLES.put(waxedCopperApple,         0.65f);
        ComposterBlock.COMPOSTABLES.put(waxedExposedCopperApple,  0.65f);
        ComposterBlock.COMPOSTABLES.put(waxedWeatheredCopperApple,0.65f);
        ComposterBlock.COMPOSTABLES.put(waxedOxidizedCopperApple, 0.65f);
        ComposterBlock.COMPOSTABLES.put(lapislazuliApple,   0.65f);
        ComposterBlock.COMPOSTABLES.put(redstoneApple,      0.65f);
        ComposterBlock.COMPOSTABLES.put(emeraldApple,       0.65f);
        ComposterBlock.COMPOSTABLES.put(diamondApple,       0.65f);
        ComposterBlock.COMPOSTABLES.put(netheriteApple,     0.65f);
        ComposterBlock.COMPOSTABLES.put(prismApple,         0.65f);
        ComposterBlock.COMPOSTABLES.put(rainbowApple,       0.65f);
        ComposterBlock.COMPOSTABLES.put(enchantedRainbowApple, 0.65f);
        ComposterBlock.COMPOSTABLES.put(timeFreezeApple,    0.65f);
        ComposterBlock.COMPOSTABLES.put(magnetApple,        0.65f);
        ComposterBlock.COMPOSTABLES.put(spongeApple,        0.65f);
        ComposterBlock.COMPOSTABLES.put(magmaApple,         0.65f);
        ComposterBlock.COMPOSTABLES.put(amberApple,         0.65f);
        ComposterBlock.COMPOSTABLES.put(compressedApple,    0.65f);
        ComposterBlock.COMPOSTABLES.put(voidApple,          0.65f);
        ComposterBlock.COMPOSTABLES.put(enderPearlApple,    0.65f);
        ComposterBlock.COMPOSTABLES.put(echoApple,          0.65f);
        ComposterBlock.COMPOSTABLES.put(rewindApple,        0.65f);
        ComposterBlock.COMPOSTABLES.put(longevityApple,     0.65f);
        ComposterBlock.COMPOSTABLES.put(quantumApple,       0.65f);
        ComposterBlock.COMPOSTABLES.put(witherApple,        0.65f);
        ComposterBlock.COMPOSTABLES.put(dragonApple,        0.65f);
        ComposterBlock.COMPOSTABLES.put(totemApple,         0.65f);
        ComposterBlock.COMPOSTABLES.put(orchardApple,       0.85f);

        // ── 7. Fuel values ────────────────────────────────────────────────────
        // Coal Apple: registers as furnace fuel (Fabric doesn't call IForgeItem.getBurnTime).
        FuelRegistryEvents.BUILD.register((fuels, context) -> fuels.add(coalApple, CoalAppleItem.BURN_TIME));
        // Coal-infused shakes (isCoalFuel NBT tag) are handled by FurnaceFuelMixin
        // so that only coal-mixed shakes are accepted as fuel, not all shakes.

        // ── 8. Creative tab ───────────────────────────────────────────────────
        Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, rl("ultimate_tab"),
            FabricItemGroup.builder()
                .title(Component.translatable("itemGroup.ultimate_apple_mod.ultimate_tab"))
                .icon(() -> new ItemStack(diamondApple))
                .displayItems((params, output) -> {
                    output.accept(lapislazuliApple); output.accept(coalApple);
                    output.accept(copperApple); output.accept(exposedCopperApple);
                    output.accept(weatheredCopperApple); output.accept(oxidizedCopperApple);
                    output.accept(waxedCopperApple); output.accept(waxedExposedCopperApple);
                    output.accept(waxedWeatheredCopperApple); output.accept(waxedOxidizedCopperApple);
                    output.accept(redstoneApple); output.accept(ironApple); output.accept(diamondApple);
                    output.accept(netheriteApple); output.accept(emeraldApple); output.accept(rottenApple);
                    output.accept(roastedApple); output.accept(bakedApple); output.accept(burntApple);
                    output.accept(birne); output.accept(blazeApple); output.accept(enderPearlApple);
                    output.accept(moonApple); output.accept(orchardApple); output.accept(echoApple);
                    output.accept(rewindApple); output.accept(appleBomb); output.accept(tntApple);
                    output.accept(nuclearApple); output.accept(witherApple); output.accept(honeyApple);
                    output.accept(dragonApple); output.accept(netherStarApple); output.accept(dirtApple);
                    output.accept(totemApple); output.accept(quantumApple); output.accept(voidApple);
                    output.accept(timeFreezeApple); output.accept(magnetApple); output.accept(longevityApple); output.accept(prismApple);
                    output.accept(rainbowApple); output.accept(enchantedRainbowApple);
                    output.accept(blackHoleApple); output.accept(spongeApple); output.accept(magmaApple);
                    output.accept(amberApple); output.accept(compressedApple);
                    output.accept(banana); output.accept(ModBlocks.BANANA_PEEL_ITEM);
                    output.accept(cupItem); output.accept(shakeItem);
                    output.accept(ModBlocks.MIXER_ITEM); output.accept(shakeBook);
                })
                .build());

        // ── 8. Common init (after all ModRegistries fields are set) ──────────
        ultimate_apple_mod.init();

        // ── 9. Register events + network ─────────────────────────────────────
        FabricEventRegistrar.register();
        FabricNetworkHandler.registerServer();
    }

    private static Item reg(String name, Function<ResourceLocation, Item> item) {
        return Registry.register(BuiltInRegistries.ITEM, rl(name), item.apply(rl(name)));
    }

    private static ResourceKey<EntityType<?>> entityKey(String name) {
        return ResourceKey.create(Registries.ENTITY_TYPE, rl(name));
    }

    private static ResourceLocation rl(String path) {
        return ResourceLocation.fromNamespaceAndPath(ultimate_apple_mod.MOD_ID, path);
    }
}
