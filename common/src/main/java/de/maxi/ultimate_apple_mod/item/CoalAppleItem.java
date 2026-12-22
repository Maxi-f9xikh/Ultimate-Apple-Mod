package de.maxi.ultimate_apple_mod.item;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.component.CookingFuel;
import net.minecraft.world.level.storage.loot.providers.number.floats.ResolvableFloat;
import net.minecraft.world.level.storage.loot.providers.number.ints.ResolvableInt;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.function.Consumer;

/**
 * Coal Apple — can be eaten (bad effects via FoodProperties), used as furnace
 * fuel (burns for 11 200 ticks = 56 items), and mixed
 * in the Mixer for special combo behaviour.
 */
public class CoalAppleItem extends Item {

    /**
     * Burn time in ticks when used directly as furnace fuel.
     * 11 200 t = 56 items smelted — less than a coal block (80 items / 16 000 t)
     * but significantly more than a single coal (8 items / 1 600 t).
     */
    public static final int BURN_TIME = 11_200;

    /**
     * Burn time of a coal-infused shake in ticks.
     * Equal to a lava bucket (20 000 t = exactly 100 items smelted).
     * When mixed with a Longevity Apple the Mixer doubles this, up to
     * {@link #MAX_BURN_TIME}.
     */
    public static final int SHAKE_BURN_TIME = 20_000;

    /**
     * Longest burn time a furnace can handle: 32 000 t = 160 items.
     * Furnaces save the remaining time as a short (max. 32 767). A higher value
     * turns negative when the world is saved, and the rest of the fuel is lost.
     */
    public static final int MAX_BURN_TIME = 32_000;

    /** Furnace fuel component with a fixed burn time and normal speed. */
    public static CookingFuel fuel(int burnTime) {
        return new CookingFuel(new ResolvableInt.Constant(burnTime), new ResolvableFloat.Constant(1.0f));
    }

    public CoalAppleItem(Properties properties) {
        // 26.3: furnace fuel is the item component cooking_fuel (no more getBurnTime hook / FuelValues)
        super(properties.component(DataComponents.COOKING_FUEL, fuel(BURN_TIME)));
    }

    // ── Furnace fuel ─────────────────────────────────────────────────────────
    // Note: Forge calls this hook via its own extension; the @Override annotation is omitted
    // because vanilla Item does not declare this method.


    // ── Tooltip ──────────────────────────────────────────────────────────────

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, TooltipDisplay display,
                                Consumer<Component> components, TooltipFlag flag) {
        components.accept(Component.translatable("tooltip.ultimate_apple_mod.coal_apple.line1"));
        components.accept(Component.translatable("tooltip.ultimate_apple_mod.coal_apple.line2"));
    }
}
