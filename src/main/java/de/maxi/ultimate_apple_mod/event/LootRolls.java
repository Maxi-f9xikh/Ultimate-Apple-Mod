package de.maxi.ultimate_apple_mod.event;

import de.maxi.ultimate_apple_mod.config.ModOption;
import net.minecraft.world.storage.loot.RandomValueRange;

import java.util.Random;

/** Number of rolls of a loot pool, from the settings: 100 % is one roll, 150 % one plus a 50 % chance for a second. */
public final class LootRolls extends RandomValueRange {
    private final ModOption percent;

    public LootRolls(ModOption percent) {
        super(1.0f, 1.0f);
        this.percent = percent;
    }

    @Override
    public int generateInt(Random rand) {
        int value = percent.get();
        int whole = value / 100;
        int rest = value % 100;
        if (rest != 0 && rand.nextInt(100) < rest) whole++;
        return whole;
    }

    @Override
    public float generateFloat(Random rand) {
        return generateInt(rand);
    }

    public static double mobDropChance(double chance) {
        return chance * ModOption.MOB_DROPS.get() / 100.0;
    }
}
