package de.maxi.ultimate_apple_mod.event;

import de.maxi.ultimate_apple_mod.config.ModOption;
import net.minecraft.world.level.storage.loot.providers.number.BinomialDistributionGenerator;
import net.minecraft.world.level.storage.loot.providers.number.ConstantValue;
import net.minecraft.world.level.storage.loot.providers.number.NumberProvider;

/** Applies the settings "mobDropPercent" and "chestLootPercent" to the mod's loot. */
public final class LootRolls {

    /**
     * Rolls for a loot pool: 100 % = one roll, 50 % = one roll every second time,
     * 300 % = three rolls. Read when the loot tables load, i.e. when the world opens.
     */
    public static NumberProvider of(ModOption percent) {
        int value = percent.get();
        if (value % 100 == 0) return ConstantValue.exactly(value / 100);
        int tries = value / 100 + 1;
        return BinomialDistributionGenerator.binomial(tries, value / 100f / tries);
    }

    /** Scales a drop chance (0–1) that is rolled in code instead of in a loot table. */
    public static double mobDropChance(double chance) {
        return chance * ModOption.MOB_DROPS.get() / 100.0;
    }

    private LootRolls() {}
}
