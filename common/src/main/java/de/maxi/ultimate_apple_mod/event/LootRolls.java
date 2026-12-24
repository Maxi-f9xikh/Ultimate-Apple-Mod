package de.maxi.ultimate_apple_mod.event;

import de.maxi.ultimate_apple_mod.ModRegistries;
import de.maxi.ultimate_apple_mod.config.ModOption;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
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

    /**
     * Ender Dragon: 10 % chance for a Black Hole Apple. The dragon counts as dead where the last
     * hit met it, often above the void, so the apple appears at the player who killed it.
     */
    public static void dropFromDragon(LivingEntity dragon) {
        if (dragon.getRandom().nextDouble() >= mobDropChance(0.1)) return;
        LivingEntity killer = dragon.getKillCredit();
        LivingEntity place = killer instanceof Player ? killer : dragon;
        dragon.level().addFreshEntity(new ItemEntity(dragon.level(),
            place.getX(), place.getY(), place.getZ(), new ItemStack(ModRegistries.BLACK_HOLE_APPLE.get())));
    }

    private LootRolls() {}
}
