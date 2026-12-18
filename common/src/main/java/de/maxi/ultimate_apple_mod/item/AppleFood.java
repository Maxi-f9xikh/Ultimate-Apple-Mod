package de.maxi.ultimate_apple_mod.item;

import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.component.Consumable;
import net.minecraft.world.item.consume_effects.ApplyStatusEffectsConsumeEffect;
import net.minecraft.world.item.consume_effects.ConsumeEffect;

import java.util.ArrayList;
import java.util.List;

/**
 * Food values plus the effects of eating it. Since 1.21.2 the game keeps the two in
 * separate components (food and consumable), here they stay together.
 */
public class AppleFood {

    private final FoodProperties.Builder food = new FoodProperties.Builder();
    private final List<ConsumeEffect> effects = new ArrayList<>();

    public AppleFood nutrition(int nutrition) {
        food.nutrition(nutrition);
        return this;
    }

    public AppleFood saturationModifier(float modifier) {
        food.saturationModifier(modifier);
        return this;
    }

    public AppleFood alwaysEdible() {
        food.alwaysEdible();
        return this;
    }

    public AppleFood effect(MobEffectInstance effect, float probability) {
        effects.add(new ApplyStatusEffectsConsumeEffect(effect, probability));
        return this;
    }

    FoodProperties food() {
        return food.build();
    }

    /** @param base how it is consumed: eaten or drunk */
    Consumable consumable(Consumable.Builder base) {
        effects.forEach(base::onConsume);
        return base.build();
    }
}
