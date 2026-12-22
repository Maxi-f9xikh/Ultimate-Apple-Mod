package de.maxi.ultimate_apple_mod.item;

import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.init.MobEffects;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.PotionEffect;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import javax.annotation.Nullable;
import java.util.List;

/** Can be eaten (bad effects), burns as furnace fuel and can be mixed in the Mixer. */
public class CoalAppleItem extends AppleFood {
    /** 11 200 ticks = 56 items smelted, less than a coal block, more than a coal. */
    public static final int BURN_TIME = 11_200;
    /** Burn time of a coal shake: like a lava bucket (20 000 ticks = 100 items). */
    public static final int SHAKE_BURN_TIME = 20_000;
    /**
     * Longest burn time a furnace can handle. Furnaces save the remaining time as a short
     * (max 32 767); a higher value would turn negative when the world is saved.
     */
    public static final int MAX_BURN_TIME = 32_000;

    public CoalAppleItem() {
        super("coal_apple", 2, 0.0f, true, 64,
            () -> new PotionEffect(MobEffects.HUNGER, 20 * 30, 2),
            () -> new PotionEffect(MobEffects.NAUSEA, 20 * 10, 0),
            () -> new PotionEffect(MobEffects.SLOWNESS, 20 * 15, 1),
            () -> new PotionEffect(MobEffects.BLINDNESS, 20 * 5, 0));
    }

    @Override
    public int getItemBurnTime(ItemStack stack) {
        return BURN_TIME;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void addInformation(ItemStack stack, @Nullable World world, List<String> tooltip, ITooltipFlag flag) {
        tooltip.add(UamItem.tr(null, "tooltip.ultimate_apple_mod.coal_apple.line1"));
        tooltip.add(UamItem.tr(null, "tooltip.ultimate_apple_mod.coal_apple.line2"));
    }
}
