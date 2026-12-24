package de.maxi.ultimate_apple_mod;

import de.maxi.ultimate_apple_mod.item.AppleCoreItem;
import de.maxi.ultimate_apple_mod.item.CompressedAppleItem;
import de.maxi.ultimate_apple_mod.item.AmberEntity;
import de.maxi.ultimate_apple_mod.item.AmberAppleItem;
import de.maxi.ultimate_apple_mod.item.BlackHoleEntity;
import de.maxi.ultimate_apple_mod.item.BlackHoleAppleItem;
import de.maxi.ultimate_apple_mod.block.CooledLavaBlock;
import de.maxi.ultimate_apple_mod.effect.MagmaWalkerEffect;
import de.maxi.ultimate_apple_mod.effect.AmberProtectionEffect;
import de.maxi.ultimate_apple_mod.effect.AirBubbleEffect;
import de.maxi.ultimate_apple_mod.block.BananaPeelBlock;
import de.maxi.ultimate_apple_mod.block.MixerBlock;
import de.maxi.ultimate_apple_mod.block.PuddleBlock;
import de.maxi.ultimate_apple_mod.block.PuddleTileEntity;
import de.maxi.ultimate_apple_mod.effect.CurseOfRotten;
import de.maxi.ultimate_apple_mod.effect.DolphinsGraceEffect;
import de.maxi.ultimate_apple_mod.effect.LifestealEffect;
import de.maxi.ultimate_apple_mod.effect.MagnetEffect;
import de.maxi.ultimate_apple_mod.effect.MoonGravityEffect;
import de.maxi.ultimate_apple_mod.effect.SlowFallingEffect;
import de.maxi.ultimate_apple_mod.effect.TimeFreezeEffect;
import de.maxi.ultimate_apple_mod.effect.TotemProtectionEffect;
import de.maxi.ultimate_apple_mod.item.*;
import net.minecraft.block.Block;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.IRecipe;
import net.minecraft.potion.Potion;
import net.minecraft.util.SoundEvent;
import de.maxi.ultimate_apple_mod.block.MixerTileEntity;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.registry.EntityEntry;
import net.minecraftforge.fml.common.registry.EntityEntryBuilder;
import net.minecraftforge.fml.common.registry.GameRegistry;
import net.minecraft.init.MobEffects;
import net.minecraftforge.registries.IForgeRegistry;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/** Creates and registers every item, block, effect and entity of the mod. */
@Mod.EventBusSubscriber(modid = ultimate_apple_mod.MOD_ID)
public final class ModContent {
    private static final List<Item> ITEMS = new ArrayList<>();
    private static final List<Block> BLOCKS = new ArrayList<>();
    private static final List<Potion> POTIONS = new ArrayList<>();
    private static boolean created;

    private static AppleFood.Eff eff(Potion potion, int ticks, int amplifier) {
        return () -> new PotionEffect(potion, ticks, amplifier);
    }

    private static AppleFood.Eff eff(Supplier<Potion> potion, int ticks, int amplifier) {
        return () -> new PotionEffect(potion.get(), ticks, amplifier);
    }

    private static AppleFood food(String name, int nutrition, float saturation, boolean always, AppleFood.Eff... effects) {
        AppleFood food = new AppleFood(name, nutrition, saturation, always, 64, effects);
        ITEMS.add(food);
        return food;
    }

    private static <T extends Item> T add(T item) {
        ITEMS.add(item);
        return item;
    }

    static synchronized void createAll() {
        if (created) return;
        created = true;

        // -- Effects ---------------------------------------------------------------
        POTIONS.add(new CurseOfRotten().setRegistryName("curse_of_rotten"));
        POTIONS.add(new MoonGravityEffect().setRegistryName("moon_gravity"));
        POTIONS.add(new LifestealEffect().setRegistryName("lifesteal"));
        POTIONS.add(new TotemProtectionEffect().setRegistryName("totem_protection"));
        POTIONS.add(new TimeFreezeEffect().setRegistryName("time_freeze"));
        POTIONS.add(new MagnetEffect().setRegistryName("magnet"));
        POTIONS.add(new SlowFallingEffect().setRegistryName("slow_falling"));
        POTIONS.add(new DolphinsGraceEffect().setRegistryName("dolphins_grace"));

        // -- Blocks ----------------------------------------------------------------
        POTIONS.add(new AirBubbleEffect().setRegistryName("air_bubble"));
        POTIONS.add(new AmberProtectionEffect().setRegistryName("amber_protection"));
        POTIONS.add(new MagmaWalkerEffect().setRegistryName("magma_walker"));

        BLOCKS.add(new MixerBlock());
        BLOCKS.add(new BananaPeelBlock());
        BLOCKS.add(new PuddleBlock());
        BLOCKS.add(new CooledLavaBlock());

        // -- Foods with effects -----------------------------------------------------
        food("diamond_apple", 8, 0.9f, true,
            eff(MobEffects.HEALTH_BOOST, 20 * 60, 2), eff(MobEffects.REGENERATION, 20 * 20, 1),
            eff(MobEffects.RESISTANCE, 20 * 30, 1), eff(MobEffects.ABSORPTION, 20 * 60, 0));
        add(new LapislazuliAppleItem());
        food("emerald_apple", 8, 0.9f, true,
            eff(MobEffects.LUCK, 20 * 60, 1), eff(MobEffects.NIGHT_VISION, 20 * 30, 0));
        food("redstone_apple", 8, 0.9f, true,
            eff(MobEffects.SPEED, 20 * 20, 2), eff(MobEffects.HASTE, 20 * 20, 2),
            eff(MobEffects.GLOWING, 20 * 20, 0), eff(MobEffects.STRENGTH, 20 * 15, 0));
        add(new AppleFood("netherite_apple", 10, 1.0f, true, 64,
            eff(MobEffects.RESISTANCE, 20 * 120, 2), eff(MobEffects.FIRE_RESISTANCE, 20 * 120, 0),
            eff(MobEffects.HEALTH_BOOST, 20 * 120, 3), eff(MobEffects.REGENERATION, 20 * 30, 2),
            eff(MobEffects.STRENGTH, 20 * 30, 1), eff(MobEffects.ABSORPTION, 20 * 120, 2)).fireproof());
        food("iron_apple", 6, 0.7f, true,
            eff(MobEffects.HEALTH_BOOST, 20 * 30, 0), eff(MobEffects.REGENERATION, 20 * 10, 0),
            eff(MobEffects.RESISTANCE, 20 * 15, 0));
        food("rotten_apple", 2, 0.1f, true,
            () -> new PotionEffect(ModRegistries.CURSE_OF_ROTTEN.get(), 400, 0, false, true),
            eff(MobEffects.NAUSEA, 400, 0));
        food("roasted_apple", 2, 0.1f, true,
            eff(MobEffects.HEALTH_BOOST, 20 * 20, 0), eff(MobEffects.SATURATION, 20 * 10, 0));
        food("baked_apple", 2, 0.1f, true, eff(MobEffects.REGENERATION, 20 * 5, 0));
        food("burnt_apple", 1, 0.1f, true,
            eff(MobEffects.HUNGER, 20 * 15, 1), eff(MobEffects.NAUSEA, 20 * 5, 0),
            eff(MobEffects.STRENGTH, 20 * 5, 0), eff(MobEffects.FIRE_RESISTANCE, 20 * 15, 0));
        food("blaze_apple", 6, 0.5f, true,
            eff(MobEffects.REGENERATION, 20 * 5, 0), eff(MobEffects.STRENGTH, 20 * 5, 0),
            eff(MobEffects.FIRE_RESISTANCE, 20 * 15, 0));
        food("pear_apple", 1, 0.1f, false,
            eff(MobEffects.REGENERATION, 20 * 15, 0), eff(MobEffects.SATURATION, 20 * 5, 0));

        // -- Copper apples ----------------------------------------------------------
        AppleFood.Eff[] copper0 = {eff(MobEffects.HASTE, 20 * 25, 1), eff(MobEffects.STRENGTH, 20 * 25, 0),
            eff(MobEffects.RESISTANCE, 20 * 25, 0)};
        AppleFood.Eff[] copper1 = {eff(MobEffects.HASTE, 20 * 20, 0), eff(MobEffects.STRENGTH, 20 * 15, 0)};
        AppleFood.Eff[] copper2 = {eff(MobEffects.HASTE, 20 * 10, 0)};
        AppleFood.Eff[] copper3 = {eff(MobEffects.SLOWNESS, 20 * 5, 0), eff(MobEffects.WEAKNESS, 20 * 5, 0)};
        add(new CopperAppleItem("copper_apple", 5, 0.6f, 0, false, copper0));
        add(new CopperAppleItem("exposed_copper_apple", 4, 0.5f, 1, false, copper1));
        add(new CopperAppleItem("weathered_copper_apple", 3, 0.3f, 2, false, copper2));
        add(new CopperAppleItem("oxidized_copper_apple", 2, 0.1f, 3, false, copper3));
        add(new CopperAppleItem("waxed_copper_apple", 5, 0.6f, 0, true, copper0));
        add(new CopperAppleItem("waxed_exposed_copper_apple", 4, 0.5f, 1, true, copper1));
        add(new CopperAppleItem("waxed_weathered_copper_apple", 3, 0.3f, 2, true, copper2));
        add(new CopperAppleItem("waxed_oxidized_copper_apple", 2, 0.1f, 3, true, copper3));

        add(new EnderPearlAppleItem());
        food("moon_apple", 6, 0.6f, true, eff(ModRegistries.MOON_GRAVITY, 20 * 30, 0));
        add(new OrchardCallerItem());
        add(new EchoAppleItem());
        add(new RewindAppleItem());
        add(new AppleBombItem());
        add(new CoalAppleItem());
        add(new TntAppleItem());
        add(new NuclearAppleItem());
        add(new WitherAppleItem());
        add(new HoneyAppleItem());
        add(new DragonAppleItem());
        add(new NetherStarAppleItem());
        food("dirt_apple", 1, 0.0f, true, eff(MobEffects.HUNGER, 20 * 30, 2), eff(MobEffects.NAUSEA, 20 * 10, 0));
        add(new TotemAppleItem());
        add(new QuantumAppleItem());
        add(new VoidAppleItem());
        food("time_freeze_apple", 4, 0.4f, true, eff(ModRegistries.TIME_FREEZE, 20 * 30, 0));
        food("magnet_apple", 4, 0.4f, true, eff(ModRegistries.MAGNET, 20 * 300, 0));
        food("longevity_apple", 6, 0.6f, true,
            eff(MobEffects.ABSORPTION, 20 * 120, 3), eff(MobEffects.HEALTH_BOOST, 20 * 60, 0),
            eff(MobEffects.REGENERATION, 20 * 15, 0));
        add(new PrismAppleItem());
        add(new RainbowAppleItem(false));
        add(new RainbowAppleItem(true));
        add(new BlackHoleAppleItem());
        food("sponge_apple", 4, 0.4f, true, eff(ModRegistries.AIR_BUBBLE, 20 * 120, 0));
        food("magma_apple", 4, 0.8f, true, eff(ModRegistries.MAGMA_WALKER, 20 * 120, 0)).fireproof();
        add(new AmberAppleItem());
        add(new CompressedAppleItem());
        add(new AppleCoreItem());
        add(new BananaItem());
        add(new CupItem());
        add(new ShakeItem());
        add(new ShakeBookItem());

        // -- Block items ---------------------------------------------------------------
        for (Block block : BLOCKS) {
            if (block instanceof PuddleBlock || block instanceof CooledLavaBlock) continue;
            ItemBlock item = new ItemBlock(block);
            item.setRegistryName(block.getRegistryName());
            ITEMS.add(item);
        }
    }

    @SubscribeEvent
    public static void registerBlocks(RegistryEvent.Register<Block> event) {
        createAll();
        for (Block block : BLOCKS) event.getRegistry().register(block);
    }

    @SubscribeEvent
    public static void registerItems(RegistryEvent.Register<Item> event) {
        createAll();
        for (Item item : ITEMS) event.getRegistry().register(item);
    }

    @SubscribeEvent
    public static void registerPotions(RegistryEvent.Register<Potion> event) {
        createAll();
        for (Potion potion : POTIONS) event.getRegistry().register(potion);
    }

    @SubscribeEvent
    public static void registerRecipes(RegistryEvent.Register<IRecipe> event) {
        event.getRegistry().register(new RainbowAppleRecipe(false));
        event.getRegistry().register(new RainbowAppleRecipe(true));
    }

    @SubscribeEvent
    public static void registerSounds(RegistryEvent.Register<SoundEvent> event) {
        event.getRegistry().register(ModSounds.MIXING);
        event.getRegistry().register(ModSounds.FINISHED);
    }

    static void registerTile() {
        GameRegistry.registerTileEntity(MixerTileEntity.class, new ResourceLocation(ultimate_apple_mod.MOD_ID, "mixer"));
        GameRegistry.registerTileEntity(PuddleTileEntity.class, new ResourceLocation(ultimate_apple_mod.MOD_ID, "puddle"));
    }

    @SubscribeEvent
    public static void registerEntities(RegistryEvent.Register<EntityEntry> event) {
        IForgeRegistry<EntityEntry> registry = event.getRegistry();
        int id = 0;
        registry.register(entity("apple_bomb", AppleBombEntity.class, id++));
        registry.register(entity("shake_bomb", ShakeBombEntity.class, id++));
        registry.register(entity("tnt_apple", TntAppleEntity.class, id++));
        registry.register(entity("nuclear_apple", NuclearAppleEntity.class, id++));
        registry.register(entity("black_hole", BlackHoleEntity.class, id++));
        // Seen from far away, and it never moves
        registry.register(builder("amber", AmberEntity.class, id++).tracker(256, 20, false).build());
    }

    private static EntityEntry entity(String name, Class<? extends net.minecraft.entity.Entity> type, int id) {
        return builder(name, type, id)
            .tracker(name.equals("nuclear_apple") || name.equals("black_hole") ? 128 : 64, 10, true)
            .build();
    }

    private static <E extends net.minecraft.entity.Entity> EntityEntryBuilder<E> builder(String name, Class<? extends E> type, int id) {
        return EntityEntryBuilder.<E>create().entity(type)
            .id(new ResourceLocation(ultimate_apple_mod.MOD_ID, name), id)
            .name(ultimate_apple_mod.MOD_ID + "." + name);
    }

    /** Furnace recipes (1.12.2 has no furnace recipe files). Crafting recipes are json files. */
    static void registerSmelting() {
        Item baked = ModRegistries.BAKED_APPLE.get();
        Item roasted = ModRegistries.ROASTED_APPLE.get();
        GameRegistry.addSmelting(new ItemStack(Items.APPLE), new ItemStack(baked), 0.35f);
        GameRegistry.addSmelting(new ItemStack(baked), new ItemStack(ModRegistries.BURNT_APPLE.get()), 0.1f);
        GameRegistry.addSmelting(new ItemStack(roasted), new ItemStack(ModRegistries.BURNT_APPLE.get()), 0.1f);
        GameRegistry.addSmelting(new ItemStack(ModRegistries.DIAMOND_APPLE.get()), new ItemStack(Items.DIAMOND), 0.1f);
        GameRegistry.addSmelting(new ItemStack(ModRegistries.IRON_APPLE.get()), new ItemStack(Items.IRON_INGOT), 0.1f);
    }

    private ModContent() {}
}
