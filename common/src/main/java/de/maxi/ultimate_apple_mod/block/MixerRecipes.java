package de.maxi.ultimate_apple_mod.block;

import java.util.Collections;
import java.util.Arrays;
import de.maxi.ultimate_apple_mod.ModRegistries;
import de.maxi.ultimate_apple_mod.Amber;
import de.maxi.ultimate_apple_mod.item.RainbowAppleItem;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Maps each mixable item to its ShakeContribution.
 * Contributions from two different items are combined in MixerBlockEntity:
 * effects are deduplicated (max amp, max duration), charges summed, flags OR'd.
 */
public final class MixerRecipes {

    // ── Data types ─────────────────────────────────────────────────────────

    /** A single mob-effect stored in the shake's NBT. */
    public static final class EffectData {
        public final ResourceLocation id;
        public final int duration;
        public final int amplifier;
        public EffectData(ResourceLocation id, int duration, int amplifier) {
            this.id = id; this.duration = duration; this.amplifier = amplifier;
        }
        public ResourceLocation id() { return id; }
        public int duration() { return duration; }
        public int amplifier() { return amplifier; }
    }

    /** What one apple item contributes to a shake. */
    public static final class ShakeContribution {
        public final List<EffectData> effects;
        public final int dragonCharges;
        public final boolean lifesteal;
        public final boolean witherCurse;
        public final boolean clearsEffects;
        public final double durationMultiplier;
        public final boolean voidLaunch;
        public final boolean rewindEffect;
        public final boolean orchardSpawn;
        public final boolean enderTeleport;
        public final boolean isBomb;
        public final boolean isTntExplosion;
        public ShakeContribution(List<EffectData> effects, int dragonCharges, boolean lifesteal, boolean witherCurse, boolean clearsEffects, double durationMultiplier, boolean voidLaunch, boolean rewindEffect, boolean orchardSpawn, boolean enderTeleport, boolean isBomb, boolean isTntExplosion) {
            this.effects = effects;
            this.dragonCharges = dragonCharges;
            this.lifesteal = lifesteal;
            this.witherCurse = witherCurse;
            this.clearsEffects = clearsEffects;
            this.durationMultiplier = durationMultiplier;
            this.voidLaunch = voidLaunch;
            this.rewindEffect = rewindEffect;
            this.orchardSpawn = orchardSpawn;
            this.enderTeleport = enderTeleport;
            this.isBomb = isBomb;
            this.isTntExplosion = isTntExplosion;
        }
        public List<EffectData> effects() { return effects; }
        public int dragonCharges() { return dragonCharges; }
        public boolean lifesteal() { return lifesteal; }
        public boolean witherCurse() { return witherCurse; }
        public boolean clearsEffects() { return clearsEffects; }
        public double durationMultiplier() { return durationMultiplier; }
        public boolean voidLaunch() { return voidLaunch; }
        public boolean rewindEffect() { return rewindEffect; }
        public boolean orchardSpawn() { return orchardSpawn; }
        public boolean enderTeleport() { return enderTeleport; }
        public boolean isBomb() { return isBomb; }
        public boolean isTntExplosion() { return isTntExplosion; }
    }

    // ── Registry ───────────────────────────────────────────────────────────

    private static final Map<ResourceLocation, ShakeContribution> REGISTRY = new HashMap<>();

    static {
        // ── Vanilla effect shortcuts ───────────────────────────────────────
        ResourceLocation regen       = mc("regeneration");
        ResourceLocation healthBoost = mc("health_boost");
        ResourceLocation resistance  = mc("resistance");
        ResourceLocation strength    = mc("strength");
        ResourceLocation speed       = mc("speed");
        ResourceLocation haste       = mc("haste");
        ResourceLocation fireRes     = mc("fire_resistance");
        ResourceLocation nightVision = mc("night_vision");
        ResourceLocation luck        = mc("luck");
        ResourceLocation jump        = mc("jump_boost");
        ResourceLocation waterBreath = mc("water_breathing");
        ResourceLocation saturation  = mc("saturation");
        ResourceLocation absorption  = mc("absorption");
        ResourceLocation hunger      = mc("hunger");
        ResourceLocation nausea      = mc("nausea");
        ResourceLocation slowness    = mc("slowness");
        ResourceLocation curseOfRotten = mod("curse_of_rotten");

        // ── Vanilla apples ─────────────────────────────────────────────────

        registerVanilla("apple", Arrays.asList(
            new EffectData(regen,      20 * 5, 0),     // Regen, 5s
            new EffectData(saturation, 20 * 5, 0)      // Saturation, 5s
        ), 0, false, false);

        registerVanilla("golden_apple", Arrays.asList(
            new EffectData(absorption, 20 * 120, 0),   // Absorption I, 2 min
            new EffectData(regen,      20 *   5, 1)    // Regen II, 5s
        ), 0, false, false);

        registerVanilla("enchanted_golden_apple", Arrays.asList(
            new EffectData(absorption, 20 * 120, 3),   // Absorption IV, 2 min
            new EffectData(regen,      20 *  30, 4),   // Regen V, 30s
            new EffectData(resistance, 20 * 300, 0),   // Resistance I, 5 min
            new EffectData(fireRes,    20 * 300, 0)    // Fire Resistance, 5 min
        ), 0, false, false);

        // ── Mod apples ─────────────────────────────────────────────────────

        register("diamond_apple", Arrays.asList(
            new EffectData(healthBoost, 20 * 60, 2),   // Health Boost III, 60s
            new EffectData(regen,       20 * 20, 1),   // Regen II, 20s
            new EffectData(resistance,  20 * 30, 1),   // Resistance II, 30s
            new EffectData(absorption,  20 * 60, 0)    // Absorption I, 60s
        ), 0, false, false);

        register("lapislazuli_apple", Arrays.asList(
            new EffectData(nightVision, 20 * 300, 0),  // Night Vision, 5 min
            new EffectData(luck, 20 * 120, 0)           // Luck I, 2 min
        ), 0, false, false);

        register("emerald_apple", Arrays.asList(
            new EffectData(luck,        20 * 60, 1),   // Luck II, 60s
            new EffectData(nightVision, 20 * 30, 0)    // Night Vision, 30s
        ), 0, false, false);

        ResourceLocation glowing  = mc("glowing");
        register("redstone_apple", Arrays.asList(
            new EffectData(speed,    20 * 20, 2),      // Speed III, 20s
            new EffectData(haste,    20 * 20, 2),      // Haste III, 20s
            new EffectData(glowing,  20 * 20, 0),      // Glowing, 20s
            new EffectData(strength, 20 * 15, 0)       // Strength I, 15s
        ), 0, false, false);

        register("netherite_apple", Arrays.asList(
            new EffectData(resistance,  20 * 120, 2),  // Resistance III, 2 min
            new EffectData(fireRes,     20 * 120, 0),  // Fire Resistance, 2 min
            new EffectData(healthBoost, 20 * 120, 3),  // Health Boost IV, 2 min
            new EffectData(regen,       20 *  30, 2),  // Regen III, 30s
            new EffectData(strength,    20 *  30, 1),  // Strength II, 30s
            new EffectData(absorption,  20 * 120, 2)   // Absorption III, 2 min
        ), 0, false, false);

        register("iron_apple", Arrays.asList(
            new EffectData(healthBoost, 20 * 30, 0),   // Health Boost I, 30s
            new EffectData(regen,       20 * 10, 0),   // Regen I, 10s
            new EffectData(resistance,  20 * 15, 0)    // Resistance I, 15s
        ), 0, false, false);

        register("rotten_apple", Arrays.asList(
            new EffectData(curseOfRotten, 20 * 20, 0), // Curse of Rotten, 20s
            new EffectData(nausea,        20 * 20, 0)  // Nausea, 20s (matches CurseOfRotten)
        ), 0, false, false);

        register("roasted_apple", Arrays.asList(
            new EffectData(healthBoost, 20 * 20, 0),   // Health Boost, 20s
            new EffectData(saturation,  20 * 10, 0)    // Saturation, 10s
        ), 0, false, false);

        register("baked_apple", Arrays.asList(
            new EffectData(regen, 20 * 5, 0)           // Regen, 5s
        ), 0, false, false);

        register("burnt_apple", Arrays.asList(
            new EffectData(hunger,   20 * 15, 1),      // Hunger II, 15s
            new EffectData(nausea,   20 *  5, 0),      // Nausea, 5s
            new EffectData(strength, 20 *  5, 0),      // Strength, 5s
            new EffectData(fireRes,  20 * 15, 0)       // Fire Resistance, 15s
        ), 0, false, false);

        register("blaze_apple", Arrays.asList(
            new EffectData(regen,    20 *  5, 0),      // Regen, 5s
            new EffectData(strength, 20 *  5, 0),      // Strength, 5s
            new EffectData(fireRes,  20 * 15, 0)       // Fire Resistance, 15s
        ), 0, false, false);

        register("pear_apple", Arrays.asList(
            new EffectData(regen,      20 * 15, 0),    // Regen, 15s
            new EffectData(saturation, 20 *  5, 0)     // Saturation, 5s
        ), 0, false, false);

        register("copper_apple", Arrays.asList(
            new EffectData(haste,      20 * 25, 1),    // Haste II, 25s
            new EffectData(strength,   20 * 25, 0),    // Strength I, 25s
            new EffectData(resistance, 20 * 25, 0)     // Resistance I, 25s
        ), 0, false, false);

        register("exposed_copper_apple", Arrays.asList(
            new EffectData(haste,    20 * 20, 0),      // Haste I, 20s
            new EffectData(strength, 20 * 15, 0)       // Strength I, 15s
        ), 0, false, false);

        register("weathered_copper_apple", Arrays.asList(
            new EffectData(haste, 20 * 10, 0)          // Haste I, 10s
        ), 0, false, false);

        ResourceLocation weakness = mc("weakness");
        register("oxidized_copper_apple", Arrays.asList(
            new EffectData(slowness, 20 * 5, 0),       // Slowness I, 5s
            new EffectData(weakness, 20 * 5, 0)        // Weakness I, 5s
        ), 0, false, false);

        // Waxed variants — identical effects to their base stage
        register("waxed_copper_apple", Arrays.asList(
            new EffectData(haste,      20 * 25, 1),
            new EffectData(strength,   20 * 25, 0),
            new EffectData(resistance, 20 * 25, 0)
        ), 0, false, false);

        register("waxed_exposed_copper_apple", Arrays.asList(
            new EffectData(haste,    20 * 20, 0),
            new EffectData(strength, 20 * 15, 0)
        ), 0, false, false);

        register("waxed_weathered_copper_apple", Arrays.asList(
            new EffectData(haste, 20 * 10, 0)
        ), 0, false, false);

        register("waxed_oxidized_copper_apple", Arrays.asList(
            new EffectData(slowness, 20 * 5, 0),
            new EffectData(weakness, 20 * 5, 0)
        ), 0, false, false);

        // ender_pearl_apple registered below via registerEnderTeleport (line ~295)

        register("moon_apple", Arrays.asList(
            new EffectData(mod("moon_gravity"), 20 * 30, 0) // Moon Gravity, 30s
            // No Jump Boost — matches direct-eat (gravity reduction IS the height bonus)
        ), 0, false, false);

        // echo_apple and rewind_apple intentionally excluded —
        // their core abilities (teleportation) cannot be meaningfully stored in a shake.

        // apple_bomb registered below via registerBomb (line ~300)

        register("wither_apple", Arrays.asList(
            new EffectData(absorption,  20 * 30, 2),   // Absorption IV, 30s
            new EffectData(resistance,  20 * 10, 1),   // Resistance II, 10s
            new EffectData(regen,       20 *  5, 1)    // Regen II, 5s
        ), 0, true, true);  // + lifesteal + witherCurse

        // Honey Apple shake: clears the player's active effects when drunk,
        // AND contributes Slowness I (matching direct-eat).
        // Other ingredient's effects are NOT suppressed — cleansing only clears
        // the player's pre-existing effects, not the shake's own effects.
        registerCleansing("honey_apple", Arrays.asList(
            new EffectData(slowness, 20 * 5, 0)  // Slowness I, 5s
        ));

        register("dragon_apple", Arrays.asList(
            new EffectData(absorption, 20 * 10, 3),    // Absorption IV, 10s
            new EffectData(strength,   20 * 10, 1),    // Strength II, 10s
            new EffectData(regen,      20 * 10, 2)     // Regen III, 10s
        ), 1, false, false);                           // +1 dragon charge

        register("nether_star_apple", Arrays.asList(
            new EffectData(resistance, 40, 4),         // Resistance V, 2s
            new EffectData(absorption, 20 * 30, 3),    // Absorption IV, 30s
            new EffectData(strength,   20 * 10, 2),    // Strength III, 10s
            new EffectData(regen,      20 *  5, 3)     // Regen IV, 5s
        ), 0, false, false);

        register("dirt_apple", Arrays.asList(
            new EffectData(hunger, 20 * 30, 2),        // Hunger III, 30s
            new EffectData(nausea, 20 * 10, 0)         // Nausea, 10s
        ), 0, false, false);

        // ── New apples ─────────────────────────────────────────────────────────

        // Totem Apple: contributes Totem Protection at the same base duration as
        // eating the apple directly (10 in-game days = 240 000 ticks ≈ 3.3 h).
        // After mixer +20 %: ~288 000 ticks (~4 h). With Longevity: ~576 000 (~8 h).
        register("totem_apple", Arrays.asList(
            new EffectData(mod("totem_protection"), 24_000 * 10, 0) // ≈3.3 h
        ), 0, false, false);

        // Void Apple shake: triggers the massive upward launch + Slow Falling,
        // exactly as eating the apple directly when falling.
        registerVoidLaunch("void_apple", Arrays.asList(
            new EffectData(new ResourceLocation("minecraft", "slow_falling"), 20 * 15, 0)
        ));

        // Time Freeze Apple shake: 30 s base (= direct-eat) → after +20 % = 36 s.
        // With Longevity Apple: 36 s × 2 = 72 s.
        register("time_freeze_apple", Arrays.asList(
            new EffectData(mod("time_freeze"), 20 * 30, 0) // Time Freeze, 30s base
        ), 0, false, false);

        // Thrown, it also collects items at the impact (see Magnet)
        register("magnet_apple", Collections.singletonList(
            new EffectData(mod("magnet"), 20 * 300, 0)
        ), 0, false, false);

        register("sponge_apple", Collections.singletonList(
            new EffectData(mod("air_bubble"), 20 * 120, 0) // Air Bubble, 2 min
        ), 0, false, false);

        register("magma_apple", Collections.singletonList(
            new EffectData(mod("magma_walker"), 20 * 120, 0) // Magma Walker, 2 min
        ), 0, false, false);

        register("amber_apple", Collections.singletonList(
            new EffectData(Amber.ID, Amber.DURATION, 0)
        ), 0, false, false);

        // Compressed Apple: no effect, but an empty Apple Core for the drinker (tag "appleCore")
        register("compressed_apple", Collections.emptyList(), 0, false, false);

        // Quantum Apple is intentionally not added to the Mixer — its whole point
        // is unpredictability, which doesn't map to a deterministic shake contribution.

        // Longevity Apple: doubles the duration of ALL effects in the combined shake.
        // Its own base effects (Absorption IV + Health Boost I + Regen I) also appear.
        register("longevity_apple", Arrays.asList(
            new EffectData(absorption,   20 * 120, 3), // Absorption IV, 2 min
            new EffectData(healthBoost,  20 *  60, 0), // Health Boost I, 1 min
            new EffectData(regen,        20 *  15, 0)  // Regen I, 15s
        ), 0, false, false, 2.0);                      // ← 2× duration multiplier

        // Banana: quick and bouncy. Eaten on its own it only leaves its peel behind.
        register("banana", Arrays.asList(
            new EffectData(speed, 20 * 20, 0),  // Speed I, 20s
            new EffectData(jump,  20 * 20, 0)   // Jump Boost I, 20s
        ), 0, false, false);

        // Prism Apple shake: full ocean-speed package.
        ResourceLocation dolphinsGrace = mc("dolphins_grace");
        register("prism_apple", Arrays.asList(
            new EffectData(waterBreath,  20 * 300, 0), // Water Breathing, 5 min
            new EffectData(dolphinsGrace, 20 * 300, 0), // Dolphin's Grace, 5 min
            new EffectData(speed,        20 * 300, 1)  // Speed II, 5 min
        ), 0, false, false);

        // Quantum Apple: this registration exists only so the item can be placed in
        // the Mixer. The actual effects are RANDOMISED at mix-time by MixerBlockEntity —
        // the fixed effects here are never used in buildShakeNbt.
        register("quantum_apple", Arrays.asList(
            new EffectData(regen,      20 * 15, 1), // placeholder (overridden at build-time)
            new EffectData(absorption, 20 * 60, 1),
            new EffectData(strength,   20 * 15, 0)
        ), 0, false, false);

        // ── Special behaviour contributors ─────────────────────────────────────

        // Rewind Apple shake: teleports the drinker back 10 seconds using position history.
        registerRewind("rewind_apple");

        // Orchard Apple shake: plants up to 6 oak trees at the drink/impact location.
        registerOrchard("orchard_apple");

        // Ender Pearl Apple shake: also teleports the drinker/target in their look direction.
        // Speed II is kept as a secondary effect to make the shake useful on its own.
        registerEnderTeleport("ender_pearl_apple", Arrays.asList(
            new EffectData(speed, 20 * 15, 1)  // Speed II, 15s
        ));

        // Apple Bomb shake: makes the shake THROWABLE instead of drinkable.
        // The combined effects of the OTHER ingredient are applied to hit entities.
        registerBomb("apple_bomb");

        // TNT Apple shake: throwable + real TNT explosion (power 4) on impact,
        // AND applies the other ingredient's effects to nearby entities.
        registerTntBomb("tnt_apple");

        // Coal Apple shake: brings its negative effects into the mix.
        // Special combo rules (handled in MixerBlockEntity.buildShakeNbt):
        //   + TNT Apple  → coal effects suppressed, only TNT explosion remains
        //   + Apple Bomb → coal effects get 2× duration (prolonged punishment)
        //   + any other  → normal combine, shake gains isCoalFuel=true (usable as furnace fuel)
        register("coal_apple", Arrays.asList(
            new EffectData(hunger,   20 * 30, 2),   // Hunger III, 30s
            new EffectData(nausea,   20 * 10, 0),   // Nausea, 10s
            new EffectData(slowness, 20 * 15, 1)    // Slowness II, 15s
        ), 0, false, false);
    }

    // ── Incompatibility rules ──────────────────────────────────────────────

    private static final ResourceLocation ID_APPLE_BOMB        = mod("apple_bomb");
    private static final ResourceLocation ID_ENDER_PEARL_APPLE = mod("ender_pearl_apple");
    private static final ResourceLocation ID_REWIND_APPLE      = mod("rewind_apple");

    /**
     * Returns true when the two items form a forbidden combination and cannot be
     * mixed together. The check is symmetric (order does not matter).
     * <ul>
     *   <li>Apple Bomb + Ender Pearl Apple — a bomb that also teleports would be
     *       an exploit (instant escape + ranged teleport).</li>
     *   <li>Ender Pearl Apple + Rewind Apple — two opposing teleport effects that
     *       conflict with each other.</li>
     * </ul>
     */
    public static boolean areIncompatible(ItemStack a, ItemStack b) {
        if (a.isEmpty() || b.isEmpty()) return false;
        ResourceLocation idA = Registry.ITEM.getKey(a.getItem());
        ResourceLocation idB = Registry.ITEM.getKey(b.getItem());
        if (idA == null || idB == null) return false;
        return pair(idA, idB, ID_APPLE_BOMB,        ID_ENDER_PEARL_APPLE)
            || pair(idA, idB, ID_ENDER_PEARL_APPLE, ID_REWIND_APPLE);
    }

    /** Returns true if {a,b} is the symmetric pair {x,y}. */
    private static boolean pair(ResourceLocation a, ResourceLocation b,
                                 ResourceLocation x, ResourceLocation y) {
        return (a.equals(x) && b.equals(y)) || (a.equals(y) && b.equals(x));
    }

    // ── Public API ─────────────────────────────────────────────────────────

    /**
     * Returns every registered ShakeContribution — used by QuantumAppleItem to pick
     * a random apple's effects when eaten.
     */
    public static java.util.List<ShakeContribution> getAllContributions() {
        return new java.util.ArrayList<>(REGISTRY.values());
    }

    public static Optional<ShakeContribution> getContribution(ItemStack stack) {
        if (stack.isEmpty()) return Optional.empty();
        // Every Rainbow Apple has its own effects, so it is not in the registry
        if (stack.getItem() instanceof RainbowAppleItem) {
            return Optional.of(contributionOf(((RainbowAppleItem) stack.getItem()).effects(stack)));
        }
        ResourceLocation id = Registry.ITEM.getKey(stack.getItem());
        if (id == null) return Optional.empty();
        return Optional.ofNullable(REGISTRY.get(id));
    }

    public static Optional<ShakeContribution> getContribution(Item item) {
        if (item instanceof RainbowAppleItem) return getContribution(new ItemStack(item));
        ResourceLocation id = Registry.ITEM.getKey(item);
        if (id == null) return Optional.empty();
        return Optional.ofNullable(REGISTRY.get(id));
    }

    /** Nothing but effects. */
    static ShakeContribution contributionOf(List<EffectData> effects) {
        return new ShakeContribution(effects, 0, false, false, false, 1.0, false, false, false, false, false, false);
    }

    // ── Helpers ────────────────────────────────────────────────────────────

    /** Register an item from this mod (ultimate_apple_mod:<name>). */
    private static void register(String itemName, List<EffectData> effects,
                                  int dragonCharges, boolean lifesteal, boolean witherCurse) {
        REGISTRY.put(mod(itemName),
            new ShakeContribution(effects, dragonCharges, lifesteal, witherCurse,
                false, 1.0, false, false, false, false, false, false));
    }

    /**
     * Register a mod item with a custom duration multiplier.
     * The Longevity Apple uses 2.0 — all other items call the 5-arg overload above (1.0).
     */
    private static void register(String itemName, List<EffectData> effects,
                                  int dragonCharges, boolean lifesteal, boolean witherCurse,
                                  double durationMultiplier) {
        REGISTRY.put(mod(itemName),
            new ShakeContribution(effects, dragonCharges, lifesteal, witherCurse,
                false, durationMultiplier, false, false, false, false, false, false));
    }

    /**
     * Register a mod item whose shake cleanses active effects AND contributes
     * its own effects. The cleanse happens before the shake's effects are applied.
     */
    private static void registerCleansing(String itemName, List<EffectData> effects) {
        REGISTRY.put(mod(itemName),
            new ShakeContribution(effects, 0, false, false, true, 1.0, false, false, false, false, false, false));
    }

    /** Register a mod item that triggers the Void Apple launch mechanic. */
    private static void registerVoidLaunch(String itemName, List<EffectData> effects) {
        REGISTRY.put(mod(itemName),
            new ShakeContribution(effects, 0, false, false, false, 1.0, true, false, false, false, false, false));
    }

    /** Register a mod item whose shake rewinds the drinker 10 seconds back in time. */
    private static void registerRewind(String itemName) {
        REGISTRY.put(mod(itemName),
            new ShakeContribution(Collections.emptyList(), 0, false, false, false, 1.0, false, true, false, false, false, false));
    }

    /** Register a mod item whose shake plants up to 6 trees at the drink/impact location. */
    private static void registerOrchard(String itemName) {
        REGISTRY.put(mod(itemName),
            new ShakeContribution(Collections.emptyList(), 0, false, false, false, 1.0, false, false, true, false, false, false));
    }

    /** Register a mod item whose shake also teleports the entity in their look direction. */
    private static void registerEnderTeleport(String itemName, List<EffectData> effects) {
        REGISTRY.put(mod(itemName),
            new ShakeContribution(effects, 0, false, false, false, 1.0, false, false, false, true, false, false));
    }

    /** Register a mod item that turns the shake into a throwable bomb. */
    private static void registerBomb(String itemName) {
        REGISTRY.put(mod(itemName),
            new ShakeContribution(Collections.emptyList(), 0, false, false, false, 1.0, false, false, false, false, true, false));
    }

    /** Register a mod item that turns the shake into a throwable TNT bomb (real explosion + effects). */
    private static void registerTntBomb(String itemName) {
        REGISTRY.put(mod(itemName),
            new ShakeContribution(Collections.emptyList(), 0, false, false, false, 1.0, false, false, false, false, true, true));
    }

    /** Register a vanilla Minecraft item (minecraft:<name>). */
    private static void registerVanilla(String itemName, List<EffectData> effects,
                                         int dragonCharges, boolean lifesteal, boolean witherCurse) {
        REGISTRY.put(mc(itemName),
            new ShakeContribution(effects, dragonCharges, lifesteal, witherCurse,
                false, 1.0, false, false, false, false, false, false));
    }

    /**
     * Everything the Quantum Apple can turn into: every apple that is not thrown,
     * the Rainbow Apple and the Compressed Apple (see {@link #givesAppleCore}) included.
     */
    public static List<ShakeContribution> getRandomizableContributions() {
        List<ShakeContribution> pool = new java.util.ArrayList<>();
        REGISTRY.forEach((id, contribution) -> {
            if (!contribution.isBomb() && !id.equals(mod("quantum_apple"))) pool.add(contribution);
        });
        getContribution(ModRegistries.RAINBOW_APPLE.get()).ifPresent(pool::add);
        return pool;
    }

    /** The Compressed Apple is the only one without any effect, it gives an empty Apple Core instead. */
    public static boolean givesAppleCore(ShakeContribution contribution) {
        return contribution == REGISTRY.get(mod("compressed_apple"));
    }

    private static ResourceLocation mc(String path)  { return new ResourceLocation("minecraft",         path); }
    private static ResourceLocation mod(String path) { return new ResourceLocation("ultimate_apple_mod", path); }

    private MixerRecipes() {}
}
