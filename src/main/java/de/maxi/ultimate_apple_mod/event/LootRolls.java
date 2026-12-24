package de.maxi.ultimate_apple_mod.event;

import de.maxi.ultimate_apple_mod.ModRegistries;
import net.minecraft.item.ItemStack;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.EntityLivingBase;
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

    /**
     * Ender Dragon: 10 % chance for a Black Hole Apple. The dragon counts as dead where the last
     * hit met it, often above the void, so the apple appears at the player who killed it.
     */
    public static void dropFromDragon(EntityLivingBase dragon) {
        if (dragon.getRNG().nextDouble() >= mobDropChance(0.1)) return;
        EntityLivingBase killer = dragon.getAttackingEntity();
        EntityLivingBase place = killer instanceof EntityPlayer ? killer : dragon;
        dragon.world.spawnEntity(new EntityItem(dragon.world, place.posX, place.posY, place.posZ,
            new ItemStack(ModRegistries.BLACK_HOLE_APPLE.get())));
    }
}
